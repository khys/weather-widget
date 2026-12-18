package io.github.khys.weatherwidget;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.List;

/** Morning check: notify only on days an umbrella is needed. */
public class NotifyReceiver extends BroadcastReceiver {
    static final String CHANNEL = "umbrella";

    @Override
    public void onReceive(Context ctx, Intent intent) {
        Scheduler.schedule(ctx); // tomorrow's alarm first, whatever happens
        final PendingResult pending = goAsync();
        new Thread(() -> {
            try {
                String json;
                try {
                    json = WeatherData.fetchAndCache(ctx);
                } catch (Exception e) {
                    json = WeatherData.cachedJson(ctx);
                }
                if (json == null) return;
                List<WeatherLogic.Hour> hours = WeatherData.parse(json);
                String today = WeatherData.dateStr(WeatherData.tokyoNow());
                WeatherLogic.Decision d = WeatherData.decide(ctx, hours, today);
                if (d == null || d.umbrella == WeatherLogic.UMBRELLA_NONE) {
                    ReportLog.log(ctx, "morning check: no umbrella, silent");
                    return;
                }
                notify(ctx, d);
                ReportLog.log(ctx, "morning check: notified umbrella=" + d.umbrella);
                WeatherWidgetProvider.updateAll(ctx);
            } catch (Exception ignored) {
                // No notification on failure: a wrong umbrella call is
                // worse than silence; the widget shows the stale state.
            } finally {
                pending.finish();
            }
        }).start();
    }

    private void notify(Context ctx, WeatherLogic.Decision d) {
        NotificationManager nm =
                (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL, "傘のお知らせ", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("傘が必要な日の朝だけ通知します");
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String title = d.umbrella == WeatherLogic.UMBRELLA_LONG
                ? "今日は長傘を持っていって" : "今日は折りたたみ傘を";
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CHANNEL)
                : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_stat_umbrella)
                .setContentTitle(title)
                .setContentText(WeatherLogic.summary(d))
                .setStyle(new Notification.BigTextStyle()
                        .bigText(WeatherLogic.summary(d)))
                .setContentIntent(pi)
                .setAutoCancel(true);
        nm.notify(1, b.build());
    }
}
