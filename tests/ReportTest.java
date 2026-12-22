import io.github.khys.weatherwidget.ReportDispatch;
import io.github.khys.weatherwidget.ReportSender;

/** ReportSender / ReportDispatch pure-logic tests: bash tests/run-tests.sh */
public class ReportTest {
    static int passed = 0, failed = 0;

    static void check(String name, boolean ok) {
        if (ok) { passed++; } else { failed++; System.out.println("FAIL: " + name); }
    }

    public static void main(String[] args) {
        // Firestore payload (manual)
        String payload = ReportSender.buildPayload(
                "io.github.khys.weatherwidget", "傘と服装", "0.6.0", 17,
                "manual", "uid123", "line1\n\"quoted\"", 0L);
        check("payload app", payload.contains(
                "\"app\":{\"stringValue\":\"io.github.khys.weatherwidget\"}"));
        check("payload appName", payload.contains(
                "\"appName\":{\"stringValue\":\"傘と服装\"}"));
        check("payload versionName", payload.contains(
                "\"versionName\":{\"stringValue\":\"0.6.0\"}"));
        check("payload versionCode", payload.contains(
                "\"versionCode\":{\"integerValue\":\"17\"}"));
        check("payload kind manual", payload.contains(
                "\"kind\":{\"stringValue\":\"manual\"}"));
        check("payload uid", payload.contains(
                "\"uid\":{\"stringValue\":\"uid123\"}"));
        check("payload createdAt server time", payload.contains(
                "\"fieldPath\":\"createdAt\",\"setToServerValue\":\"REQUEST_TIME\""));
        check("payload expireAt +30d", payload.contains(
                "\"expireAt\":{\"timestampValue\":\"1970-01-31T00:00:00.000Z\"}"));
        check("payload body escaped", payload.contains(
                "line1\\n\\\"quoted\\\""));
        check("payload doc path", payload.contains(
                "/documents/reports/0-uid123-"));

        // Firestore payload (crash kind)
        String crashPayload = ReportSender.buildPayload(
                "io.github.khys.weatherwidget", "傘と服装", "0.6.0", 17,
                "crash", "uid123", "boom", 0L);
        check("payload kind crash", crashPayload.contains(
                "\"kind\":{\"stringValue\":\"crash\"}"));

        check("jsonString", "abc".equals(ReportSender.jsonString(
                "{\"idToken\":\"abc\",\"localId\":\"u1\"}", "idToken")));
        check("jsonString missing",
                ReportSender.jsonString("{\"a\":\"b\"}", "idToken") == null);
        check("jsonEscape control",
                "\\u0001\\t\\\\".equals(ReportSender.jsonEscape("\u0001\t\\")));
        check("trimBody short", "abc".equals(ReportSender.trimBody("abc")));
        check("trimBody null", "".equals(ReportSender.trimBody(null)));
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < 70000; i++) big.append("0123456789\n");
        String trimmed = ReportSender.trimBody(big.toString());
        check("trimBody cap", trimmed.length() <= 600000);
        check("trimBody keeps tail", big.toString().endsWith(trimmed));
        check("trimBody line boundary", !trimmed.startsWith("123456789"));
        check("configured", ReportSender.configured());

        // Status line
        String never = ReportDispatch.formatStatus(0, false, null, null, false, false);
        check("status never", never.contains("最終送信：まだありません"));
        check("status no crash", never.contains("未送信のクラッシュ記録：ありません"));
        check("status no pending line", !never.contains("再送待ち"));

        String okStatus = ReportDispatch.formatStatus(
                1766246400000L, true, "manual", "レポートを送信しました", false, false);
        check("status success", okStatus.contains("最終送信：")
                && okStatus.contains(" 成功"));
        check("status manual no suffix", !okStatus.contains("自動送信"));

        String failStatus = ReportDispatch.formatStatus(
                1766246400000L, false, "manual",
                "送信に失敗しました (HTTP 403)", true, true);
        check("status failure reason", failStatus.contains("失敗：")
                && failStatus.contains("HTTP 403"));
        check("status unsent crash", failStatus.contains("未送信のクラッシュ記録：あります"));
        check("status pending line", failStatus.contains("再送待ちのレポート：あります"));

        String crashStatus = ReportDispatch.formatStatus(
                1766246400000L, true, "crash", "レポートを送信しました", false, false);
        check("status crash suffix", crashStatus.contains("クラッシュ記録の自動送信"));

        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
