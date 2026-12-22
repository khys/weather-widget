package io.github.khys.weatherwidget;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * レポート送信の状態管理（最終送信結果・再送待ち・未送信クラッシュ）。
 *
 * 送信自体は ReportSender（Firestore REST）。ここでは統一仕様の
 * 「失敗したら同じ本文を再送」「クラッシュ記録は次回起動時に自動送信し、
 * 失敗したら再送待ちとして残す」「状態行に最終送信時刻と結果」を担う。
 * 本文の生成とクラッシュ記録ファイルの消去は ReportLog 側の責務で、
 * 送信成功時は呼び出し側が ReportLog.clearCrash を呼ぶ
 * （本文にクラッシュ記録が含まれるため）。
 */
public final class ReportDispatch {
    private static final String PREFS = "report_state";
    private static final String PENDING_FILE = "pending_report.txt";

    public interface Done {
        void onDone(boolean ok, String message);
    }

    private static boolean inFlight;
    private static Done uiListener;

    private ReportDispatch() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** 画面表示中に送信が終わったら状態行を更新するための通知先。 */
    public static synchronized void setUiListener(Done listener) {
        uiListener = listener;
    }

    public static synchronized void clearUiListener(Done listener) {
        if (uiListener == listener) uiListener = null;
    }

    /**
     * 本文を送信する。既に送信中なら false を返し、何もしない
     * （状態も変えない）。Done はバックグラウンドスレッドで呼ばれる。
     */
    public static boolean send(Context ctx, String kind, String body, Done done) {
        synchronized (ReportDispatch.class) {
            if (inFlight) return false;
            inFlight = true;
        }
        Context app = ctx.getApplicationContext();
        new Thread(() -> ReportSender.send(app, kind, body, (ok, message) -> {
            recordResult(app, kind, ok, message);
            if (ok) {
                clearPending(app);
            } else {
                savePending(app, kind, body);
            }
            Done listener;
            synchronized (ReportDispatch.class) {
                inFlight = false;
                listener = uiListener;
            }
            if (done != null) done.onDone(ok, message);
            if (listener != null && listener != done) {
                listener.onDone(ok, message);
            }
        })).start();
        return true;
    }

    /** 再送待ちの本文をそのまま送り直す。再送待ちがなければ false。 */
    public static boolean resendPending(Context ctx, Done done) {
        String kind = prefs(ctx).getString("pending_kind", null);
        String body = readPending(ctx);
        if (kind == null || body == null || body.isEmpty()) return false;
        return send(ctx, kind, body, done);
    }

    public static boolean hasPending(Context ctx) {
        String body = readPending(ctx);
        return body != null && !body.isEmpty()
                && prefs(ctx).getString("pending_kind", null) != null;
    }

    // ---- 未送信クラッシュ ----

    /** クラッシュ記録時に呼ぶ。プロセスが死ぬ前に確定させるため commit。 */
    public static void markCrashPending(Context ctx) {
        prefs(ctx).edit().putBoolean("crash_pending", true).commit();
    }

    public static void clearCrashPending(Context ctx) {
        prefs(ctx).edit().putBoolean("crash_pending", false).commit();
    }

    /**
     * 未送信のクラッシュ記録があるか。crashRecordPresent は
     * ReportLog.hasCrash の結果。フラグ未設定（旧版からの移行）で
     * 記録が残っていれば未送信とみなす。
     */
    public static boolean hasUnsentCrash(Context ctx, boolean crashRecordPresent) {
        if (!crashRecordPresent) return false;
        SharedPreferences p = prefs(ctx);
        return !p.contains("crash_pending") || p.getBoolean("crash_pending", false);
    }

    // ---- 状態行 ----

    public static String statusLine(Context ctx, boolean crashRecordPresent) {
        SharedPreferences p = prefs(ctx);
        return formatStatus(
                p.getLong("last_at", 0),
                p.getBoolean("last_ok", false),
                p.getString("last_kind", null),
                p.getString("last_message", null),
                hasUnsentCrash(ctx, crashRecordPresent),
                hasPending(ctx));
    }

    /** 状態行の文面（純ロジック、テスト対象）。 */
    public static String formatStatus(long lastAt, boolean lastOk, String lastKind,
                               String lastMessage, boolean unsentCrash,
                               boolean hasPending) {
        StringBuilder sb = new StringBuilder();
        if (lastAt == 0) {
            sb.append("最終送信：まだありません");
        } else {
            String when = new SimpleDateFormat("M/d HH:mm", Locale.JAPAN)
                    .format(new Date(lastAt));
            sb.append("最終送信：").append(when).append(' ');
            if (lastOk) {
                sb.append("成功");
            } else {
                sb.append("失敗");
                if (lastMessage != null && !lastMessage.isEmpty()) {
                    sb.append("：").append(lastMessage);
                }
            }
            if ("crash".equals(lastKind)) {
                sb.append("（クラッシュ記録の自動送信）");
            }
        }
        sb.append("\n未送信のクラッシュ記録：")
          .append(unsentCrash ? "あります" : "ありません");
        if (hasPending) {
            sb.append("\n再送待ちのレポート：あります");
        }
        return sb.toString();
    }

    // ---- 永続化 ----

    private static void recordResult(Context ctx, String kind,
                                     boolean ok, String message) {
        prefs(ctx).edit()
                .putLong("last_at", System.currentTimeMillis())
                .putBoolean("last_ok", ok)
                .putString("last_kind", kind)
                .putString("last_message", message)
                .commit();
    }

    private static void savePending(Context ctx, String kind, String body) {
        try (FileOutputStream out = new FileOutputStream(
                new File(ctx.getFilesDir(), PENDING_FILE))) {
            out.write(body.getBytes(StandardCharsets.UTF_8));
            prefs(ctx).edit().putString("pending_kind", kind).commit();
        } catch (Exception ignored) {
            // 保存できなくても次回の手動送信で送れる。
        }
    }

    private static String readPending(Context ctx) {
        File f = new File(ctx.getFilesDir(), PENDING_FILE);
        if (!f.exists()) return null;
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[(int) Math.min(
                    f.length(), ReportSender.BODY_MAX_CHARS * 3L)];
            int total = 0;
            int n;
            while (total < buf.length
                    && (n = in.read(buf, total, buf.length - total)) > 0) {
                total += n;
            }
            return total == 0 ? null
                    : new String(buf, 0, total, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    private static void clearPending(Context ctx) {
        new File(ctx.getFilesDir(), PENDING_FILE).delete();
        prefs(ctx).edit().remove("pending_kind").commit();
    }
}
