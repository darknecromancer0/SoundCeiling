"""Synthetic events only. No field logs or settings files belong in Git."""
import json
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from audit_volume_limits import audit

HEADER = "HEADER version=0.11.9 model=fixture min=0 max=15 current=6"
TARGET = ("EVENT t=10 code=user_volume_target desiredPercent=70 maximum=40 "
          "physicalHardMaximum=6 physical=6 streamMin=0 streamMax=15 dynamics=example")
LIMIT = "EVENT t=20 code=user_volume_limit from=40 to=39 desiredPercent=70"
GUARD = ("EVENT t=30 code=volume_change origin=HARD_CAP current=6 "
         "requested=6 guarded=5 applied=5 hardMax=5")
SETTINGS = dict(schemaVersion=1, appVersion="0.11.9", versionCode=49, desiredPercent=70,
                maximumPercent=40, physicalIndex=6, physicalHardMaximumIndex=6,
                streamMaximumIndex=15, encodedDynamics="example")


class VolumeAuditTest(unittest.TestCase):
    def setUp(self):
        work = tempfile.TemporaryDirectory()
        self.addCleanup(work.cleanup)
        self.folder = Path(work.name)

    def log(self, *rows, header=HEADER, name="log"):
        file = self.folder / name
        file.write_text("\n".join([header, *rows]), encoding="utf-8-sig")
        return file

    def export(self, **changes):
        file = self.folder / "settings.json"
        file.write_text(json.dumps(dict(SETTINGS, **changes)), encoding="utf-8")
        return file

    def test_duplicates_and_preclamp_requests_are_not_violations(self):
        first = self.log(TARGET, LIMIT)
        second = self.log(LIMIT, GUARD, name="part2")
        result = audit([second, first], self.export(), "70/40")
        self.assertEqual({"70/40": 1}, result["samples"])
        self.assertEqual(1, result["duplicates"])
        self.assertEqual({}, result["review"])

    def test_observation_is_separate_from_command(self):
        sample = TARGET.replace("physical=6", "physical=12")
        self.assertEqual({"observed_above_limit": 1},
                         audit([self.log(sample, sample, LIMIT, GUARD)])["review"])

    def test_bad_rounding_and_unexpected_intent(self):
        bad = TARGET.replace("maximum=40", "maximum=39").replace("physical=6", "physical=5")
        changed = LIMIT.replace("desiredPercent=70", "desiredPercent=39")
        issues = audit([self.log(bad, changed)])["review"]
        self.assertEqual({"wrong_floor": 1, "target_changed_on_limit": 1}, issues)

    def test_wrong_guard_and_readback(self):
        bad = GUARD.replace("guarded=5 applied=5", "guarded=6 applied=6")
        result = audit([self.log(TARGET, LIMIT, bad)])
        self.assertEqual({"guarded_above_write_limit": 1, "readback_above_write_limit": 1},
                         result["review"])
        self.assertEqual(30, result["first_elapsed_ms"]["guarded_above_write_limit"])

    def test_unmute_cannot_be_a_jump(self):
        log = self.log(TARGET, "EVENT t=25 code=user_volume_unmute from=0 requested=2 readback=2")
        self.assertEqual({"unexpected_unmute": 1, "multi_step_raise": 1}, audit([log])["review"])

    def test_only_confirmed_ordinary_writes_contribute_to_timing(self):
        ack = ("EVENT t=20 code=media_auto_write origin=NORMALIZER_DOWN "
               "from=6 requested=3 readback=3 acknowledged=true")
        action = ("EVENT t=21 code=hybrid_control_write reason=user_volume_fast_down "
                  "current=6 requested=3 applied=3 latencyMs=9 captureToWriteMs=30 "
                  "readCallMs=6 captureToReadMs=21 readToApplyMs=6 applyCallMs=2")
        log = self.log(TARGET, ack, action, action, action.replace("t=21", "t=22"),
                       ack.replace("t=20", "t=25"),
                       action.replace("t=21", "t=26").replace("Ms=30", "Ms=-1").replace("Ms=21", "Ms=-1"),
                       ack.replace("t=20", "t=30").replace("true", "false"),
                       action.replace("t=21", "t=31"))
        result = audit([log])
        timing = result["timing_ms"]
        self.assertEqual(2, timing["down"]["matched"])
        self.assertEqual(2, timing["unmatched"])
        self.assertEqual(1, result["duplicates"])
        self.assertEqual({"valid": 1, "p50": 30, "p95": 30, "max": 30},
                         timing["down"]["captureToWriteMs"])
        self.assertEqual(2, timing["down"]["latencyMs"]["valid"])
        self.assertEqual(6, timing["down"]["readCallMs"]["max"])
        self.assertEqual(0, timing["up"]["matched"])
        self.assertEqual(1, result["review"]["unconfirmed_write"])

    def test_foreign_rotated_part_and_build_number_are_rejected(self):
        first = self.log(TARGET, header=HEADER + " logSession=A")
        part = self.folder / "part"
        part.write_text("LOG_PART session=B part=2\n", encoding="utf-8")
        with self.assertRaises(ValueError):
            audit([first, part])
        with self.assertRaises(ValueError):
            audit([self.log(TARGET, header=HEADER + " versionCode=48")])

    def test_timing_is_directional_and_uses_nearest_rank(self):
        rows = []
        for i in range(1, 21):
            rows.extend([f"EVENT t={i+10} code=media_auto_write origin=NORMALIZER_UP "
                         "from=3 requested=4 readback=4 acknowledged=true",
                         f"EVENT t={i+10} code=hybrid_control_write current=3 requested=4 "
                         f"applied=4 latencyMs={i} captureToWriteMs=-1"])
        rows += ["EVENT t=50 code=media_auto_write from=3 requested=4 readback=4 acknowledged=true",
                 "EVENT t=580 code=hybrid_control_write current=3 requested=4 applied=4 latencyMs=999"]
        timing = audit([self.log(TARGET, *rows)])["timing_ms"]
        self.assertEqual({"valid": 20, "p50": 10, "p95": 19, "max": 20}, timing["up"]["latencyMs"])
        self.assertEqual({"valid": 0}, timing["up"]["captureToWriteMs"])
        self.assertEqual(1, timing["unmatched"])
        self.assertEqual(0, timing["down"]["matched"])

    def test_json_version_profile_and_target_must_match(self):
        log = self.log(TARGET)
        for changes in (dict(versionCode=48), dict(encodedDynamics="different"),
                        dict(desiredPercent=40), dict(streamMaximumIndex=12)):
            with self.subTest(changes=changes), self.assertRaises(ValueError):
                audit([log], self.export(**changes))
        self.assertEqual({"wrong_exported_floor": 1},
                         audit([log], self.export(physicalHardMaximumIndex=7))["review"])

    def test_missing_or_incompatible_data_has_no_success_status(self):
        with self.assertRaises(ValueError):
            audit([self.log(LIMIT)])
        with self.assertRaises(ValueError):
            audit([self.log(TARGET, header=HEADER.replace("0.11.9", "0.11.7"))])
        with self.assertRaises(ValueError):
            audit([self.log(TARGET)], expect="90/40")
        with self.assertRaises(ValueError):
            audit([self.log(TARGET), self.log(TARGET, name="other", header=HEADER + " other=1")])


if __name__ == "__main__":
    unittest.main()
