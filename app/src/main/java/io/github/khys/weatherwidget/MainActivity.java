package io.github.khys.weatherwidget;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.location.Location;
import android.location.LocationManager;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private LinearLayout root;
    private TextView statusText;
    private List<WeatherLogic.Hour> hours;
    private WeatherData.Current current;
    private WeatherLogic.Decision decision;
    private String date;

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Scheduler.schedule(this);
        buildUi();
        loadCached();
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildSettings(); // permission states may have changed
        buildDiagCard();
        // クラッシュ自動送信が画面表示中に終わったら状態行を更新する
        ReportDispatch.setUiListener(diagListener);
    }

    @Override
    protected void onPause() {
        ReportDispatch.clearUiListener(diagListener);
        super.onPause();
    }

    private final ReportDispatch.Done diagListener =
            (ok, message) -> runOnUiThread(this::buildDiagCard);

    // ---------- UI construction ----------

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return t;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFFFFFF);
        bg.setCornerRadius(dp(11));
        bg.setStroke(dp(1), 0xFFDCE0E4);
        l.setBackground(bg);
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(14), dp(7), dp(14), dp(7));
        l.setLayoutParams(lp);
        return l;
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(9));
        if (primary) {
            bg.setColor(Draw.NAVY);
            b.setTextColor(0xFFFFFFFF);
        } else {
            bg.setColor(0xFFF2F4F6);
            bg.setStroke(dp(1), 0xFFDCE0E4);
            b.setTextColor(Draw.NAVY);
        }
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        lp.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(lp);
        return b;
    }

    private LinearLayout settingsCard;
    private LinearLayout judgeCard;
    private LinearLayout diagCard;
    private TextView footerText;

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFFF7F8FA);
        // targetSdk 35+ edge-to-edge: keep content clear of system bars.
        scroll.setClipToPadding(false);
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(), 0,
                    insets.getSystemWindowInsetBottom());
            return insets;
        });
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, dp(10), 0, dp(20));
        scroll.addView(root);

        TextView title = text("傘と服装", 24, Draw.NAVY, true);
        title.setPadding(dp(16), dp(6), dp(16), 0);
        root.addView(title);
        statusText = text("", 13, Draw.GREY, false);
        statusText.setPadding(dp(16), dp(2), dp(16), dp(4));
        root.addView(statusText);

        // Conclusion + graph drawn as one canvas view
        LinearLayout main = card();
        View canvasView = new View(this) {
            @Override
            protected void onMeasure(int wSpec, int hSpec) {
                int w = MeasureSpec.getSize(wSpec);
                setMeasuredDimension(w, Math.round(w * 0.86f));
            }

            @Override
            protected void onDraw(Canvas c) {
                if (decision == null) {
                    android.graphics.Paint p = new android.graphics.Paint(
                            android.graphics.Paint.ANTI_ALIAS_FLAG);
                    p.setColor(Draw.GREY);
                    p.setTextSize(dp(15));
                    p.setTextAlign(android.graphics.Paint.Align.CENTER);
                    c.drawText("天気を取得中…", getWidth() / 2f, getHeight() / 2f, p);
                    return;
                }
                android.graphics.Bitmap bmp = Draw.renderWidget(
                        decision, hours, date, WeatherWidgetProvider.dateLabel(MainActivity.this),
                        getWidth(), getHeight(),
                        WeatherData.departHour(MainActivity.this),
                        WeatherData.returnFrom(MainActivity.this),
                        WeatherData.returnTo(MainActivity.this),
                        current, WeatherData.nowHourFor(date));
                c.drawBitmap(bmp, 0, 0, null);
            }
        };
        main.addView(canvasView);
        main.setTag(canvasView);
        root.addView(main);
        this.canvasView = canvasView;

        LinearLayout detail = card();
        detailText = text("", 15, Draw.NAVY, false);
        detailText.setLineSpacing(0, 1.35f);
        detail.addView(detailText);
        root.addView(detail);

        Button refreshBtn = button("今すぐ更新", true);
        refreshBtn.setOnClickListener(v -> refresh());
        LinearLayout refreshWrap = new LinearLayout(this);
        refreshWrap.setPadding(dp(14), 0, dp(14), 0);
        refreshWrap.addView(refreshBtn);
        root.addView(refreshWrap);

        judgeCard = card();
        root.addView(judgeCard);
        buildJudgeSettings();

        settingsCard = card();
        root.addView(settingsCard);
        buildSettings();

        diagCard = card();
        root.addView(diagCard);
        buildDiagCard();

        footerText = text("", 12, Draw.GREY, false);
        TextView footer = footerText;
        updateFooter();
        footer.setPadding(dp(16), dp(10), dp(16), 0);
        footer.setLineSpacing(0, 1.4f);
        root.addView(footer);

        setContentView(scroll);
    }

    private View canvasView;
    private TextView detailText;

    private void buildSettings() {
        if (settingsCard == null) return;
        settingsCard.removeAllViews();
        settingsCard.addView(text("朝の通知", 17, Draw.NAVY, true));
        settingsCard.addView(text(
                "傘が必要な日だけ通知します。傘なしの日は静かです。",
                13, Draw.GREY, false));

        Switch sw = new Switch(this);
        sw.setText("通知する");
        sw.setTextSize(16);
        sw.setTextColor(Draw.NAVY);
        sw.setChecked(Scheduler.enabled(this));
        sw.setPadding(0, dp(10), 0, dp(4));
        sw.setOnCheckedChangeListener((v, checked) -> {
            WeatherData.prefs(this).edit()
                    .putBoolean("notify_enabled", checked).apply();
            Scheduler.schedule(this);
        });
        settingsCard.addView(sw);

        Button timeBtn = button(String.format(Locale.JAPAN,
                "通知時刻　%02d:%02d（タップで変更）",
                Scheduler.hour(this), Scheduler.minute(this)), false);
        timeBtn.setOnClickListener(v -> new TimePickerDialog(this,
                (view, h, m) -> {
                    Scheduler.saveTime(this, h, m);
                    buildSettings();
                    Toast.makeText(this, String.format(Locale.JAPAN,
                            "通知時刻を %02d:%02d にしました", h, m),
                            Toast.LENGTH_SHORT).show();
                },
                Scheduler.hour(this), Scheduler.minute(this), true).show());
        settingsCard.addView(timeBtn);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            Button permBtn = button("通知の許可をする", true);
            permBtn.setOnClickListener(v -> requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1));
            settingsCard.addView(permBtn);
        }
        if (!Scheduler.canExact(this)) {
            settingsCard.addView(text(
                    "今は通知が設定時刻から最大15分遅れることがあります。"
                    + "ぴったりの時刻にしたい場合は許可してください。",
                    13, Draw.GREY, false));
            Button exactBtn = button("正確な時刻の通知を許可する", false);
            exactBtn.setOnClickListener(v -> {
                Intent i = new Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
            });
            settingsCard.addView(exactBtn);
        }

        Button widgetBtn = button("ホーム画面にウィジェットを追加", false);
        widgetBtn.setOnClickListener(v -> requestPinWidget());
        settingsCard.addView(widgetBtn);
        settingsCard.addView(text(
                "追加できない場合は、ホーム画面の長押し→ウィジェット→「傘と服装」から追加してください。",
                12, Draw.GREY, false));

    }

    // ---------- 診断カード（レポート送信） ----------

    private void buildDiagCard() {
        if (diagCard == null) return;
        diagCard.removeAllViews();
        diagCard.addView(text("診断", 17, Draw.NAVY, true));
        diagCard.addView(text(
                "不具合の連絡用に、アプリの状態とログを送信します。"
                + "正確な位置情報や地名は含みません。",
                12, Draw.GREY, false));
        TextView status = text(
                ReportDispatch.statusLine(this, ReportLog.hasCrash(this)),
                13, Draw.NAVY, false);
        status.setPadding(0, dp(8), 0, dp(2));
        status.setLineSpacing(0, 1.35f);
        diagCard.addView(status);

        Button reportBtn = button("レポートを送信", false);
        reportBtn.setOnClickListener(v ->
                startSend("manual", ReportLog.buildReport(this)));
        diagCard.addView(reportBtn);

        boolean unsentCrash =
                ReportDispatch.hasUnsentCrash(this, ReportLog.hasCrash(this));
        if (ReportDispatch.hasPending(this) || unsentCrash) {
            Button resendBtn = button("再送", false);
            resendBtn.setOnClickListener(v -> {
                if (ReportDispatch.hasPending(this)) {
                    boolean started = ReportDispatch.resendPending(
                            this, sendDone("resend"));
                    if (started) {
                        Toast.makeText(this, "送信中…", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "送信中です", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    // 再送待ち本文が無い未送信クラッシュは今の本文で送る
                    startSend("crash", ReportLog.buildReport(this));
                }
            });
            diagCard.addView(resendBtn);
        }
    }

    private void startSend(String kind, String body) {
        boolean started = ReportDispatch.send(this, kind, body, sendDone(kind));
        Toast.makeText(this, started ? "送信中…" : "送信中です",
                Toast.LENGTH_SHORT).show();
    }

    private ReportDispatch.Done sendDone(String kind) {
        android.content.Context app = getApplicationContext();
        return (ok, message) -> {
            if (ok) ReportLog.clearCrash(app);
            ReportLog.log(app, "report send kind=" + kind + " "
                    + (ok ? "ok" : "failed: " + message));
            runOnUiThread(() -> {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                buildDiagCard();
            });
        };
    }

    private void requestPinWidget() {
        AppWidgetManager mgr = AppWidgetManager.getInstance(this);
        if (Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported()) {
            boolean ok = mgr.requestPinAppWidget(
                    new ComponentName(this, WeatherWidgetProvider.class), null, null);
            if (!ok) toastWidgetHelp();
        } else {
            toastWidgetHelp();
        }
    }

    private void toastWidgetHelp() {
        new AlertDialog.Builder(this)
                .setTitle("ウィジェットの追加")
                .setMessage("ホーム画面を長押し→「ウィジェット」→「傘と服装」を選んで配置してください。")
                .setPositiveButton("OK", null)
                .show();
    }


    // ---------- judgment settings (place / hours) ----------

    private void updateFooter() {
        if (footerText == null) return;
        footerText.setText(
                "判定地点：" + WeatherData.placeName(this) + "\n"
                + "外出" + WeatherData.departHour(this) + "時・帰宅"
                + WeatherData.returnFrom(this) + "〜" + WeatherData.returnTo(this)
                + "時の体感温度で服装を判定します。\n"
                + "傘は雨量と突風で判定し、降水確率だけでは決めません。\n"
                + "データ：Open-Meteo（無料・アカウント不要）／ v0.6.1");
    }

    private EditText input(String hint, boolean numeric) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextSize(16);
        e.setTextColor(Draw.NAVY);
        if (numeric) {
            e.setInputType(InputType.TYPE_CLASS_NUMBER
                    | InputType.TYPE_NUMBER_FLAG_DECIMAL
                    | InputType.TYPE_NUMBER_FLAG_SIGNED);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        lp.setMargins(0, dp(6), 0, dp(6));
        e.setLayoutParams(lp);
        return e;
    }

    private void onSettingsChanged(String message) {
        buildJudgeSettings();
        updateFooter();
        refresh();
        WeatherWidgetProvider.updateAll(this);
        if (message != null) Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void pickHour(String title, int current, java.util.function.IntConsumer onPick) {
        String[] labels = new String[24];
        for (int i = 0; i < 24; i++) labels[i] = i + "時";
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(labels, current, (dialog, which) -> {
                    dialog.dismiss();
                    onPick.accept(which);
                })
                .show();
    }

    private void buildJudgeSettings() {
        if (judgeCard == null) return;
        judgeCard.removeAllViews();
        judgeCard.addView(text("判定の設定", 17, Draw.NAVY, true));
        judgeCard.addView(text(
                "この端末だけの設定です。外出・帰宅の時刻と場所に"
                + "合わせて設定できます（他の端末とは同期しません）。",
                13, Draw.GREY, false));
        judgeCard.addView(text(
                "判定地点：" + WeatherData.placeName(this)
                        + String.format(Locale.JAPAN, "（%.4f, %.4f）",
                                WeatherData.latitude(this), WeatherData.longitude(this)),
                14, Draw.NAVY, false));

        EditText search = input("地名で検索（例：新宿区、大阪市）", false);
        judgeCard.addView(search);
        Button searchBtn = button("地名を検索して選ぶ", false);
        searchBtn.setOnClickListener(v -> {
            String q = search.getText().toString().trim();
            if (q.isEmpty()) {
                Toast.makeText(this, "地名を入れてください", Toast.LENGTH_SHORT).show();
                return;
            }
            searchPlaces(q);
        });
        judgeCard.addView(searchBtn);

        Button hereBtn = button("現在地を使う", false);
        hereBtn.setOnClickListener(v -> useCurrentLocation());
        judgeCard.addView(hereBtn);

        LinearLayout latLon = new LinearLayout(this);
        latLon.setOrientation(LinearLayout.HORIZONTAL);
        EditText latIn = input("緯度", true);
        EditText lonIn = input("経度", true);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(
                0, dp(52), 1f);
        half.setMargins(0, dp(6), dp(6), dp(6));
        latIn.setLayoutParams(half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(
                0, dp(52), 1f);
        half2.setMargins(dp(6), dp(6), 0, dp(6));
        lonIn.setLayoutParams(half2);
        latLon.addView(latIn);
        latLon.addView(lonIn);
        judgeCard.addView(latLon);
        Button latLonBtn = button("緯度・経度で設定", false);
        latLonBtn.setOnClickListener(v -> {
            try {
                double lat = Double.parseDouble(latIn.getText().toString().trim());
                double lon = Double.parseDouble(lonIn.getText().toString().trim());
                if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
                    throw new NumberFormatException();
                }
                WeatherData.savePlace(this, "指定地点", lat, lon);
                onSettingsChanged("判定地点を変更しました");
            } catch (NumberFormatException e) {
                Toast.makeText(this, "緯度・経度を正しく入れてください",
                        Toast.LENGTH_SHORT).show();
            }
        });
        judgeCard.addView(latLonBtn);

        Button resetBtn = button("判定地点を初期値（東京都心付近）に戻す", false);
        resetBtn.setOnClickListener(v -> {
            WeatherData.savePlace(this, WeatherData.DEFAULT_PLACE,
                    WeatherData.DEFAULT_LAT, WeatherData.DEFAULT_LON);
            onSettingsChanged("判定地点を初期値に戻しました");
        });
        judgeCard.addView(resetBtn);

        Button departBtn = button("外出時刻　" + WeatherData.departHour(this)
                + "時（タップで変更）", false);
        departBtn.setOnClickListener(v -> pickHour("外出時刻", WeatherData.departHour(this),
                h -> {
                    if (h > WeatherData.returnTo(this)) {
                        Toast.makeText(this, "外出時刻は帰宅時間帯より前にしてください",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    WeatherData.prefs(this).edit().putInt("depart_hour", h).apply();
                    onSettingsChanged("外出時刻を" + h + "時にしました");
                }));
        judgeCard.addView(departBtn);

        Button returnFromBtn = button("帰宅時間帯の開始　" + WeatherData.returnFrom(this)
                + "時（タップで変更）", false);
        returnFromBtn.setOnClickListener(v -> pickHour("帰宅時間帯の開始",
                WeatherData.returnFrom(this), h -> {
                    if (h > WeatherData.returnTo(this)) {
                        Toast.makeText(this, "開始は終了より前にしてください",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    WeatherData.prefs(this).edit().putInt("return_from", h).apply();
                    onSettingsChanged("帰宅時間帯を" + h + "〜"
                            + WeatherData.returnTo(this) + "時にしました");
                }));
        judgeCard.addView(returnFromBtn);

        Button returnToBtn = button("帰宅時間帯の終了　" + WeatherData.returnTo(this)
                + "時（タップで変更）", false);
        returnToBtn.setOnClickListener(v -> pickHour("帰宅時間帯の終了",
                WeatherData.returnTo(this), h -> {
                    if (h < WeatherData.returnFrom(this)
                            || h < WeatherData.departHour(this)) {
                        Toast.makeText(this, "終了は開始・外出時刻より後にしてください",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    WeatherData.prefs(this).edit().putInt("return_to", h).apply();
                    onSettingsChanged("帰宅時間帯を" + WeatherData.returnFrom(this)
                            + "〜" + h + "時にしました");
                }));
        judgeCard.addView(returnToBtn);

        judgeCard.addView(text(
                "予報は1時間単位のため、時刻は「時」で判定します。"
                + "帰宅時間帯が終わると、表示は翌日の結論に切り替わります。",
                12, Draw.GREY, false));
    }

    private void searchPlaces(String query) {
        Toast.makeText(this, "検索中…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                java.util.List<WeatherData.Place> places =
                        WeatherData.searchPlaces(query);
                runOnUiThread(() -> {
                    if (places.isEmpty()) {
                        Toast.makeText(this, "見つかりませんでした。"
                                + "市区町村名で試してください", Toast.LENGTH_LONG).show();
                        return;
                    }
                    String[] labels = new String[places.size()];
                    for (int i = 0; i < places.size(); i++) {
                        labels[i] = places.get(i).label();
                    }
                    new AlertDialog.Builder(this)
                            .setTitle("判定地点を選ぶ")
                            .setItems(labels, (dialog, which) -> {
                                WeatherData.Place p = places.get(which);
                                WeatherData.savePlace(this, p.name, p.lat, p.lon);
                                onSettingsChanged("判定地点を" + p.label() + "にしました");
                            })
                            .show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "検索できませんでした（通信を確認してください）",
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void useCurrentLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, 2);
            return;
        }
        LocationManager lm =
                (LocationManager) getSystemService(LOCATION_SERVICE);
        Location best = null;
        if (lm != null) {
            for (String provider : lm.getProviders(true)) {
                try {
                    Location loc = lm.getLastKnownLocation(provider);
                    if (loc != null && (best == null
                            || loc.getTime() > best.getTime())) {
                        best = loc;
                    }
                } catch (SecurityException ignored) {
                }
            }
        }
        if (best == null) {
            Toast.makeText(this, "現在地を取得できませんでした。"
                    + "地図アプリで一度現在地を表示してから試してください",
                    Toast.LENGTH_LONG).show();
            return;
        }
        double lat = Math.round(best.getLatitude() * 10000) / 10000.0;
        double lon = Math.round(best.getLongitude() * 10000) / 10000.0;
        WeatherData.savePlace(this, "現在地付近", lat, lon);
        onSettingsChanged("判定地点を現在地付近にしました");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 2 && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            useCurrentLocation();
        }
        buildSettings();
    }

    // ---------- data ----------

    private void loadCached() {
        String json = WeatherData.cachedJson(this);
        if (json != null) apply(json, false);
    }

    private void refresh() {
        statusText.setText("更新中…");
        new Thread(() -> {
            try {
                String json = WeatherData.fetchAndCache(this);
                runOnUiThread(() -> {
                    apply(json, true);
                    WeatherWidgetProvider.updateAll(this);
                });
            } catch (Exception e) {
                runOnUiThread(() -> statusText.setText(
                        decision == null
                                ? "天気を取得できませんでした（通信を確認してください）"
                                : "更新できませんでした。前回の予報を表示しています"));
            }
        }).start();
    }

    private void apply(String json, boolean fresh) {
        try {
            hours = WeatherData.parse(json);
            current = WeatherData.parseCurrent(json);
            date = WeatherData.targetDate(this);
            decision = WeatherData.decide(this, hours, date);
        } catch (Exception e) {
            decision = null;
        }
        if (decision == null) {
            statusText.setText("予報データがありません");
            detailText.setText("");
        } else {
            long at = WeatherData.fetchedAt(this);
            String when = at == 0 ? "" : new SimpleDateFormat(
                    "M/d HH:mm", Locale.JAPAN).format(new Date(at));
            statusText.setText(WeatherWidgetProvider.dateLabel(this)
                    + (when.isEmpty() ? "" : "　・　" + when + " 時点の予報"));
            StringBuilder sb = new StringBuilder();
            if (current != null && !Double.isNaN(current.apparent)) {
                sb.append(current.label()).append("（今だけならこの服装）\n");
            }
            sb.append("結論：").append(WeatherLogic.summary(decision)).append("\n");
            sb.append("外出").append(WeatherData.departHour(this))
              .append("時の体感 ").append(Draw.fmt1(decision.morningApparent))
              .append("℃／帰宅（").append(WeatherData.returnFrom(this))
              .append("〜").append(WeatherData.returnTo(this))
              .append("時で一番寒い時）")
              .append(Draw.fmt1(decision.eveningApparent)).append("℃\n");
            if (decision.rainStartHour >= 0) {
                sb.append("外出・帰宅の前後の雨は ").append(decision.rainStartHour).append("時〜")
                  .append(decision.rainEndHour).append("時ごろ、最大 ")
                  .append(Draw.fmt1(decision.maxPrecip)).append("mm/h");
                if (decision.maxGustWhenRain >= 20) {
                    sb.append("、突風 最大 ")
                      .append(Math.round(decision.maxGustWhenRain)).append("km/h");
                }
                sb.append("\n");
            } else if (decision.dayRainStartHour >= 0) {
                sb.append("外出・帰宅の前後は雨の予報なし（昼間 ")
                  .append(decision.dayRainStartHour).append("時〜")
                  .append(decision.dayRainEndHour).append("時ごろ、最大 ")
                  .append(Draw.fmt1(decision.dayMaxPrecip))
                  .append("mm/h の雨）\n");
            } else {
                sb.append("外出・帰宅の前後に雨の予報はありません"
                        + "（降水確率 最大 ").append(Math.round(decision.maxProb))
                  .append("%）\n");
            }
            sb.append("グラフ：青い棒＝雨量、オレンジの線＝体感温度");
            detailText.setText(sb.toString());
        }
        if (canvasView != null) canvasView.invalidate();
    }
}
