package io.github.khys.weatherwidget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

/** Daily morning umbrella-notification alarm (default 07:00, configurable).
 * Uses an exact alarm when the user has granted it, otherwise a
 * 15-minute window starting at the configured time. */
public final class Scheduler {
    private Scheduler() {}

    public static boolean enabled(Context ctx) {
        return WeatherData.prefs(ctx).getBoolean("notify_enabled", true);
    }

    public static int hour(Context ctx) {
        return WeatherData.prefs(ctx).getInt("notify_hour", 7);
    }

    public static int minute(Context ctx) {
        return WeatherData.prefs(ctx).getInt("notify_minute", 0);
    }

    public static boolean canExact(Context ctx) {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        return am != null && am.canScheduleExactAlarms();
    }

    private static PendingIntent pending(Context ctx) {
        Intent i = new Intent(ctx, NotifyReceiver.class);
        return PendingIntent.getBroadcast(ctx, 1, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = pending(ctx);
        am.cancel(pi);
        if (!enabled(ctx)) return;

        Calendar cal = WeatherData.tokyoNow();
        cal.set(Calendar.HOUR_OF_DAY, hour(ctx));
        cal.set(Calendar.MINUTE, minute(ctx));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        long at = cal.getTimeInMillis();
        if (canExact(ctx)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } else {
            am.setWindow(AlarmManager.RTC_WAKEUP, at, 15 * 60 * 1000L, pi);
        }
    }

    public static void saveTime(Context ctx, int hour, int minute) {
        SharedPreferences.Editor e = WeatherData.prefs(ctx).edit();
        e.putInt("notify_hour", hour).putInt("notify_minute", minute).apply();
        schedule(ctx);
    }
}
