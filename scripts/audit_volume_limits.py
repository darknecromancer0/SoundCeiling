#!/usr/bin/env python3
"""Summarize one ordinary SoundCeiling 0.11.9 session locally. No audio or network access."""
import argparse
from collections import Counter
import json
from pathlib import Path
import re
import sys

VERSION = "0.11.9"
CODE = 49
FIELDS = re.compile(r"(?:^|\s)([a-zA-Z]\w*)=([^\s]+)")
OBSERVED = {"user_volume_target", "user_volume_limit", "user_volume_intent",
            "volume_change", "media_auto_write", "user_volume_unmute", "service_stop",
            "hybrid_control_write"}
TIMINGS = ("captureToReadMs", "readCallMs", "readToApplyMs", "applyCallMs",
           "latencyMs", "captureToWriteMs")


def integer(values, key):
    value = values[key]
    if isinstance(value, str) and value.isascii() and value.isdecimal():
        return int(value)
    if type(value) is int and value >= 0:
        return value
    raise ValueError(f"Некорректное поле {key}")


def pair(values, maximum="maximum"):
    desired, limit = integer(values, "desiredPercent"), integer(values, maximum)
    if max(desired, limit) > 100:
        raise ValueError("Проценты за пределами 0…100")
    return desired, limit


def events(files):
    headers, unique = set(), {}
    sessions = set()
    duplicates = 0
    for path in files:
        with path.open(encoding="utf-8-sig") as lines:
            for raw in lines:
                line = raw.strip()
                if line.startswith("HEADER "):
                    headers.add(line)
                if line.startswith("LOG_PART "):
                    sessions.add(dict(FIELDS.findall(line))["session"])
                if not line.startswith("EVENT "):
                    continue
                data = dict(FIELDS.findall(line))
                if data.get("code") not in OBSERVED:
                    continue
                if line in unique:
                    duplicates += 1
                else:
                    unique[line] = data
    if len(headers) != 1:
        raise ValueError("Укажите части одного сеанса с общим HEADER")
    header = dict(FIELDS.findall(headers.pop()))
    if header.get("version") != VERSION:
        raise ValueError(f"Для этой проверки нужен лог версии {VERSION}")
    if "versionCode" in header and integer(header, "versionCode") != CODE:
        raise ValueError(f"Для этой проверки нужна сборка {CODE}")
    if sessions and sessions != {header.get("logSession")}:
        raise ValueError("Части журнала относятся к разным сеансам")
    ordered = sorted(unique.values(), key=lambda row: integer(row, "t"))
    return header, ordered, duplicates


def timing_summary(rows):
    """Pair a PCM decision with its own successful write, never just an observed delta."""
    buckets = {"up": [], "down": []}
    ack = None
    unmatched = 0
    for row in rows:
        code = row["code"]
        if code in ("service_stop", "user_volume_unmute"):
            ack = None
        elif code == "media_auto_write":
            ack = row if row.get("acknowledged") == "true" else None
        elif code == "hybrid_control_write":
            previous, ack = ack, None
            start, end = integer(row, "current"), integer(row, "applied")
            if (not previous or start == end
                    or integer(row, "t") - integer(previous, "t") > 500
                    or integer(previous, "from") != start
                    or integer(previous, "requested") != end
                    or integer(previous, "readback") != end
                    or integer(row, "requested") != end):
                unmatched += 1
                continue
            buckets["down" if start > end else "up"].append(row)

    def stats(group, field):
        values = sorted(integer(row, field) for row in group if row.get(field, "-1") != "-1")
        n = len(values)
        if not n:
            return {"valid": 0}
        # Nearest-rank percentiles. Keep the denominator for invalid/missing timestamps.
        return dict(valid=n, p50=values[(50*n-1)//100], p95=values[(95*n-1)//100], max=values[-1])

    result = {"unmatched": unmatched}
    for direction, group in buckets.items():
        result[direction] = dict(matched=len(group), **{field: stats(group, field) for field in TIMINGS})
    return result


def audit(files, settings=None, expect=None):
    header, rows, duplicates = events(files)
    low, high = integer(header, "min"), integer(header, "max")
    if high <= low:
        raise ValueError("В HEADER нет корректной шкалы Media")
    counts = Counter()
    profiles = set()
    samples = Counter()
    issues = Counter()
    first = {}
    wanted = limit = None

    def flag(name, row):
        issues[name] += 1
        first.setdefault(name, integer(row, "t"))

    def ceiling(percent):
        return low + (high - low) * percent // 100

    for row in rows:
        code = row["code"]
        counts[code] += 1
        if code == "user_volume_intent":
            wanted, limit = integer(row, "to"), integer(row, "maximum")
        elif code == "user_volume_limit":
            after, limit = pair(row, "to")
            if wanted is not None and after != wanted:
                flag("target_changed_on_limit", row)
            wanted = after
        elif code == "user_volume_target":
            desired, maximum = pair(row)
            if wanted is not None and desired != wanted:
                flag("target_changed_without_intent", row)
            if "streamMin" in row and (integer(row, "streamMin"), integer(row, "streamMax")) != (low, high):
                raise ValueError("Шкала изменилась. Проверьте маршрут отдельно")
            bound = ceiling(maximum)
            if integer(row, "physicalHardMaximum") != bound:
                flag("wrong_floor", row)
            if integer(row, "physical") > bound:
                flag("observed_above_limit", row)
            samples[f"{desired}/{maximum}"] += 1
            profiles.add((desired, maximum, row["dynamics"]))
            wanted, limit = desired, maximum
        elif code == "volume_change":
            # HARD_CAP.requested is the pre-clamp index. guarded is the decision,
            # applied is the readback. A vetoed decision need not have reached Android.
            hard = integer(row, "hardMax")
            if integer(row, "guarded") > hard:
                flag("guarded_above_write_limit", row)
            if integer(row, "applied") > hard:
                flag("readback_above_write_limit", row)
            if limit is not None and hard > ceiling(limit):
                flag("write_limit_above_last_setting", row)
        elif code in ("media_auto_write", "user_volume_unmute"):
            start, end = integer(row, "from"), integer(row, "requested")
            if limit is not None and end > ceiling(limit):
                flag("request_above_last_setting", row)
            if end > start + 1:
                flag("multi_step_raise", row)
            if code == "user_volume_unmute" and (start, end) != (low, low + 1):
                flag("unexpected_unmute", row)
            if integer(row, "readback") != end or row.get("acknowledged") == "false":
                flag("unconfirmed_write", row)
        if limit is not None and (wanted > 100 or limit > 100):
            raise ValueError("Некорректная цель или максимум в журнале")
    if not samples:
        raise ValueError("Нет снимков обычного режима user_volume_target")
    if expect and expect not in samples:
        raise ValueError(f"В журнале нет пары {expect}")
    if settings:
        snapshot = json.loads(settings.read_text(encoding="utf-8-sig"))
        if (snapshot["schemaVersion"], snapshot["appVersion"], snapshot["versionCode"]) != (1, VERSION, CODE):
            raise ValueError("Схема или версия JSON не соответствует сборке")
        desired, maximum = pair(snapshot, "maximumPercent")
        if integer(snapshot, "streamMaximumIndex") != high:
            raise ValueError("Шкала Media в JSON и журнале различается")
        if expect and expect != f"{desired}/{maximum}":
            raise ValueError("В JSON сохранена другая пара")
        if (desired, maximum, snapshot["encodedDynamics"]) not in profiles:
            raise ValueError("Не найден снимок с той же парой и динамикой, что в JSON")
        if integer(snapshot, "physicalHardMaximumIndex") != ceiling(maximum):
            issues["wrong_exported_floor"] += 1
        if integer(snapshot, "physicalIndex") > ceiling(maximum):
            issues["export_observed_above_limit"] += 1
    return dict(version=VERSION, stream=[low, high], samples=dict(samples),
                events=dict(counts), duplicates=duplicates, settings_checked=bool(settings),
                review=dict(issues), first_elapsed_ms=first, timing_ms=timing_summary(rows))


def main():
    parser = argparse.ArgumentParser(description="Аудит одного сеанса обычного режима 0.11.9")
    parser.add_argument("logs", type=Path, nargs="+", help="Лог или его части")
    parser.add_argument("--settings", type=Path, help="Экспорт JSON из той же сессии")
    parser.add_argument("--expect", help="Проверяемая пара, например 70/40")
    args = parser.parse_args()
    try:
        result = audit(args.logs, args.settings, args.expect)
    except (ValueError, TypeError, KeyError, OSError) as exc:
        print(f"Недостаточно совместимых данных — {exc}", file=sys.stderr)
        return 2
    print(json.dumps(result, ensure_ascii=False, indent=2, sort_keys=True))
    return int(bool(result["review"]))


if __name__ == "__main__":
    sys.exit(main())
