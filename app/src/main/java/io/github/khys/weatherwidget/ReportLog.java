package io.github.khys.weatherwidget;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** On-device event/crash log plus the report text.
 * The report never contains coordinates or place names. It is sent
 * to Firestore when the user taps the report button, and a recorded
 * crash is sent automatically on the next launch (ReportDispatch). */
public final class ReportLog {
    private static final String EVENTS = "events.log";
    private static final String CRASH = "crash.log";
    private static final int MAX_EVENT_LINES = 200;
    private static final int MAX_CRASH_CHARS = 32 * 1024;

    private ReportLog() {}

    private static String stamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.JAPAN)
                .format(new Date());
    }

    public static synchronized void log(Context ctx, String event) {
        try {
            String text = read(ctx, EVENTS) + stamp() + " " + event + "\n";
            String[] lines = text.split("\n");
            if (lines.length > MAX_EVENT_LINES) {
                StringBuilder sb = new StringBuilder();
                for (int i = lines.length - MAX_EVENT_LINES; i < lines.length; i++) {
                    sb.append(lines[i]).append('\n');
                }
                text = sb.toString();
            }
            write(ctx, EVENTS, text);
        } catch (Exception ignored) {
            // Logging must never break the app.
        }
    }

    public static synchronized void recordCrash(Context ctx, Thread thread,
                                                Throwable error) {
        try {
            StringWriter sw = new StringWriter();
            error.printStackTrace(new PrintWriter(sw));
            String text = read(ctx, CRASH)
                    + "---- " + stamp() + " thread=" + thread.getName() + "\n"
                    + sw + "\n";
            if (text.length() > MAX_CRASH_CHARS) {
                text = text.substring(text.length() - MAX_CRASH_CHARS);
            }
            write(ctx, CRASH, text);
            ReportDispatch.markCrashPending(ctx);
        } catch (Exception ignored) {
        }
    }

    public static boolean hasCrash(Context ctx) {
        return !read(ctx, CRASH).isEmpty();
    }

    /** 送信成功後に呼ぶ。本文にクラッシュ記録が含まれていた前提。 */
    public static synchronized void clearCrash(Context ctx) {
        try {
            write(ctx, CRASH, "");
        } catch (Exception ignored) {
        }
        ReportDispatch.clearCrashPending(ctx);
    }

    private static String read(Context ctx, String name) {
        File f = new File(ctx.getFilesDir(), name);
        if (!f.exists()) return "";
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[(int) Math.min(f.length(), 256 * 1024)];
            int n = in.read(buf);
            return n <= 0 ? "" : new String(buf, 0, n, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    private static void write(Context ctx, String name, String text)
            throws Exception {
        try (FileOutputStream out =
                     new FileOutputStream(new File(ctx.getFilesDir(), name))) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static boolean granted(Context ctx, String permission) {
        return ctx.checkSelfPermission(permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static String buildReport(Context ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("傘と服装 レポート\n");
        try {
            PackageInfo pi = ctx.getPackageManager()
                    .getPackageInfo(ctx.getPackageName(), 0);
            long code = Build.VERSION.SDK_INT >= 28
                    ? pi.getLongVersionCode() : pi.versionCode;
            sb.append("version: ").append(pi.versionName)
              .append(" (").append(code).append(")\n");
        } catch (Exception ignored) {
        }
        sb.append("package: ").append(ctx.getPackageName()).append('\n');
        sb.append("device: ").append(Build.MANUFACTURER).append(' ')
          .append(Build.MODEL).append('\n');
        sb.append("android: ").append(Build.VERSION.RELEASE)
          .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("settings: depart=").append(WeatherData.departHour(ctx))
          .append(" return=").append(WeatherData.returnFrom(ctx))
          .append('-').append(WeatherData.returnTo(ctx))
          .append(" notify=").append(Scheduler.enabled(ctx)
                  ? String.format(Locale.JAPAN, "%02d:%02d",
                          Scheduler.hour(ctx), Scheduler.minute(ctx))
                  : "off")
          .append('\n');
        sb.append("permissions: notifications=")
          .append(Build.VERSION.SDK_INT < 33
                  || granted(ctx, Manifest.permission.POST_NOTIFICATIONS))
          .append(" exactAlarm=").append(Scheduler.canExact(ctx))
          .append(" coarseLocation=")
          .append(granted(ctx, Manifest.permission.ACCESS_COARSE_LOCATION))
          .append('\n');
        long at = WeatherData.fetchedAt(ctx);
        sb.append("lastFetch: ").append(at == 0 ? "never"
                : new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.JAPAN)
                        .format(new Date(at))).append('\n');
        try {
            String json = WeatherData.cachedJson(ctx);
            if (json != null) {
                List<WeatherLogic.Hour> hours = WeatherData.parse(json);
                String date = WeatherData.targetDate(ctx);
                WeatherLogic.Decision d = WeatherData.decide(ctx, hours, date);
                if (d != null) {
                    sb.append("decision(").append(date).append("): ")
                      .append(WeatherLogic.summary(d)).append('\n');
                }
            }
        } catch (Exception ignored) {
        }
        String crash = read(ctx, CRASH);
        sb.append("\n[crash]\n").append(crash.isEmpty() ? "(none)\n" : crash);
        String events = read(ctx, EVENTS);
        sb.append("\n[events]\n").append(events.isEmpty() ? "(none)\n" : events);
        return sb.toString();
    }
}
