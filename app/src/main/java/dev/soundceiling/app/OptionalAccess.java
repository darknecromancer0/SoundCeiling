package dev.soundceiling.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.widget.Toast;

/** Show only on an explicit action. Actual grants are checked by the runtime after returning. */
final class OptionalAccess {
    static void player(View anchor) {
        explain(anchor, "Определять активный плеер",
                "Чтобы узнать, какой плеер играет, SoundCeiling использует активные медиасеансы. "
                + "Для этого Android предлагает широкий доступ к уведомлениям других приложений.\n\n"
                + "Без подтверждённого источника автогромкость не повышает Media.",
                "В разделе «Доступ к уведомлениям» выберите «"
                + anchor.getContext().getString(R.string.player_detection_label)
                + "». Там же доступ можно отключить.\n\n"
                + "Android разрешает службе получать и обычные уведомления. "
                + "SoundCeiling не обрабатывает их текст. В локальный журнал попадают сведения о плеере. "
                + "Показ собственного уведомления настраивается отдельно.",
                "Не сейчас", Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
    }

    static void buttons(View anchor) {
        explain(anchor, "Ползунки и кнопки громкости",
                "Чтобы менять цель боковыми кнопками и видеть ползунки поверх приложений, "
                + "включите службу «" + anchor.getContext().getString(R.string.volume_accessibility_label)
                + "» в специальных возможностях.\n\n"
                + "Можно оставить кнопки системными и настраивать оба ползунка в приложении.",
                "Android может разрешить службе видеть элементы на экране и отслеживать кнопки. "
                + "SoundCeiling использует кнопки громкости и расположение системной панели. "
                + "После остановки автогромкости перехват отключается.\n\n"
                + "В отдельном тесте Relay служба также даёт доступ к аудиовыходу. "
                + "Отключить её можно в том же разделе специальных возможностей.",
                "Управлять в приложении", Settings.ACTION_ACCESSIBILITY_SETTINGS);
    }

    private static void explain(View anchor, String title, String message, String details,
                                String decline, String action) {
        Context context = anchor.getContext();
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(title)
                .setMessage(message)
                .setNeutralButton("Подробнее", null)
                .setNegativeButton(decline, null)
                .setPositiveButton("Открыть настройки", (d, which) -> {
                    try {
                        context.startActivity(new Intent(action));
                    } catch (RuntimeException unavailable) {
                        Toast.makeText(context, "Не удалось открыть системные настройки. "
                                + "Управление доступно в приложении.", Toast.LENGTH_LONG).show();
                    }
                }).create();
        View.OnAttachStateChangeListener lifetime = new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) {}
            @Override public void onViewDetachedFromWindow(View view) { dialog.dismiss(); }
        };
        anchor.addOnAttachStateChangeListener(lifetime);
        dialog.setOnDismissListener(d -> anchor.removeOnAttachStateChangeListener(lifetime));
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            dialog.setMessage(message + "\n\n" + details);
            v.setVisibility(View.GONE);
        });
    }

    private OptionalAccess() {}
}
