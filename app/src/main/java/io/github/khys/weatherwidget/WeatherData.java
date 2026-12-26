package io.github.khys.weatherwidget;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Open-Meteo fetch + cache + user settings.
 * Defaults: depart 08:00, return 19:00-21:00, central Tokyo;
 * every one of these is changeable in the app settings. */
public final class WeatherData {
    static final String PREFS = "weather";

    public static final double DEFAULT_LAT = 35.6812;
    public static final double DEFAULT_LON = 139.7671;
    public static final String DEFAULT_PLACE = "東京都心付近";

    private WeatherData() {}

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---------- settings ----------

    public static int departHour(Context ctx) {
        return prefs(ctx).getInt("depart_hour", WeatherLogic.DEPART_HOUR);
    }

    public static int returnFrom(Context ctx) {
        return prefs(ctx).getInt("return_from", WeatherLogic.RETURN_FROM);
    }

    public static int returnTo(Context ctx) {
        return prefs(ctx).getInt("return_to", WeatherLogic.RETURN_TO);
    }

    public static double latitude(Context ctx) {
        return Double.parseDouble(prefs(ctx).getString("lat", "" + DEFAULT_LAT));
    }

    public static double longitude(Context ctx) {
        return Double.parseDouble(prefs(ctx).getString("lon", "" + DEFAULT_LON));
    }

    public static String placeName(Context ctx) {
        return prefs(ctx).getString("place_name", DEFAULT_PLACE);
    }

    public static void savePlace(Context ctx, String name, double lat, double lon) {
        prefs(ctx).edit()
                .putString("place_name", name)
                .putString("lat", "" + lat)
                .putString("lon", "" + lon)
                .remove("json") // old place's forecast must not linger
                .remove("fetched_at")
                .apply();
    }

    public static WeatherLogic.Decision decide(Context ctx,
                                               List<WeatherLogic.Hour> hours,
                                               String date) {
        return WeatherLogic.decide(hours, date,
                departHour(ctx), returnFrom(ctx), returnTo(ctx));
    }

    // ---------- fetch ----------

    private static String forecastUrl(Context ctx) {
        return "https://api.open-meteo.com/v1/forecast?latitude=" + latitude(ctx)
                + "&longitude=" + longitude(ctx)
                + "&current=apparent_temperature,precipitation,weather_code"
                + "&hourly=apparent_temperature,precipitation,precipitation_probability,wind_gusts_10m"
                + "&timezone=Asia%2FTokyo&forecast_days=3";
    }

    private static String httpGet(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        c.setRequestProperty("User-Agent", "WeatherWidget/0.6.3");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        } finally {
            c.disconnect();
        }
        return sb.toString();
    }

    /** Fetch fresh JSON and cache it. Blocking; call off the main thread. */
    public static String fetchAndCache(Context ctx) throws Exception {
        try {
            String json = httpGet(forecastUrl(ctx));
            parse(json); // validate before caching
            prefs(ctx).edit()
                    .putString("json", json)
                    .putLong("fetched_at", System.currentTimeMillis())
                    .apply();
            ReportLog.log(ctx, "fetch ok");
            return json;
        } catch (Exception e) {
            // Exception class only: URLs carry coordinates, keep them out.
            ReportLog.log(ctx, "fetch failed: " + e.getClass().getSimpleName());
            throw e;
        }
    }

    public static String cachedJson(Context ctx) {
        return prefs(ctx).getString("json", null);
    }

    public static long fetchedAt(Context ctx) {
        return prefs(ctx).getLong("fetched_at", 0);
    }

    public static List<WeatherLogic.Hour> parse(String json) throws Exception {
        JSONObject hourly = new JSONObject(json).getJSONObject("hourly");
        JSONArray time = hourly.getJSONArray("time");
        JSONArray app = hourly.getJSONArray("apparent_temperature");
        JSONArray precip = hourly.getJSONArray("precipitation");
        JSONArray prob = hourly.optJSONArray("precipitation_probability");
        JSONArray gust = hourly.getJSONArray("wind_gusts_10m");
        List<WeatherLogic.Hour> out = new ArrayList<>();
        for (int i = 0; i < time.length(); i++) {
            String t = time.getString(i); // 2026-12-14T08:00
            out.add(new WeatherLogic.Hour(
                    t.substring(0, 10),
                    Integer.parseInt(t.substring(11, 13)),
                    app.optDouble(i, Double.NaN),
                    precip.optDouble(i, 0),
                    prob == null ? 0 : prob.optDouble(i, 0),
                    gust.optDouble(i, 0)));
        }
        return out;
    }

    // ---------- current conditions ----------

    public static final class Current {
        public final String time; // HH:mm
        public final double apparent;
        public final double precip; // mm in the current interval
        public final int weatherCode;
        public final int intervalSec;

        Current(String time, double apparent, double precip, int weatherCode,
                int intervalSec) {
            this.time = time;
            this.apparent = apparent;
            this.precip = precip;
            this.weatherCode = weatherCode;
            this.intervalSec = intervalSec;
        }

        public double precipPerHour() {
            return intervalSec > 0 ? precip * 3600.0 / intervalSec : precip;
        }

        /** WMO weather codes for rain/drizzle/showers/thunder. */
        public boolean raining() {
            return (weatherCode >= 51 && weatherCode <= 67)
                    || (weatherCode >= 80 && weatherCode <= 82)
                    || weatherCode >= 95;
        }

        public boolean snowing() {
            return (weatherCode >= 71 && weatherCode <= 77)
                    || weatherCode == 85 || weatherCode == 86;
        }

        /** e.g. 今 16:15 雨・体感7℃ コート */
        public String label() {
            String sky = raining() ? "雨" : snowing() ? "雪" : "雨なし";
            return "今 " + time + " " + sky + "・体感" + Math.round(apparent)
                    + "℃ " + WeatherLogic.CLOTHING_NAMES[
                            WeatherLogic.clothingStage(apparent)];
        }
    }

    /** Null when the cached JSON predates current-conditions support. */
    public static Current parseCurrent(String json) {
        try {
            JSONObject cur = new JSONObject(json).optJSONObject("current");
            if (cur == null) return null;
            String t = cur.optString("time", "");
            return new Current(t.length() >= 16 ? t.substring(11, 16) : "",
                    cur.optDouble("apparent_temperature", Double.NaN),
                    cur.optDouble("precipitation", 0),
                    cur.optInt("weather_code", 0),
                    cur.optInt("interval", 900));
        } catch (Exception e) {
            return null;
        }
    }

    /** Current time as fractional hour in Tokyo, or -1 if the graph
     * date is not today (no "now" line on tomorrow's graph). */
    public static float nowHourFor(String date) {
        Calendar cal = tokyoNow();
        if (!dateStr(cal).equals(date)) return -1;
        return cal.get(Calendar.HOUR_OF_DAY)
                + cal.get(Calendar.MINUTE) / 60f;
    }

    // ---------- place search (Open-Meteo geocoding, no account) ----------

    public static final class Place {
        public final String name;
        public final String detail; // prefecture / municipality
        public final double lat, lon;

        Place(String name, String detail, double lat, double lon) {
            this.name = name;
            this.detail = detail;
            this.lat = lat;
            this.lon = lon;
        }

        public String label() {
            return detail.isEmpty() ? name : name + "（" + detail + "）";
        }
    }

    /** Blocking; call off the main thread. */
    public static List<Place> searchPlaces(String query) throws Exception {
        String url = "https://geocoding-api.open-meteo.com/v1/search?name="
                + URLEncoder.encode(query, "UTF-8")
                + "&count=8&language=ja&format=json";
        JSONObject root = new JSONObject(httpGet(url));
        List<Place> out = new ArrayList<>();
        JSONArray results = root.optJSONArray("results");
        if (results == null) return out;
        for (int i = 0; i < results.length(); i++) {
            JSONObject r = results.getJSONObject(i);
            String detail = r.optString("admin1", "");
            String admin2 = r.optString("admin2", "");
            if (!admin2.isEmpty() && !admin2.equals(detail)) {
                detail = detail.isEmpty() ? admin2 : detail + " " + admin2;
            }
            out.add(new Place(r.optString("name", query), detail,
                    r.getDouble("latitude"), r.getDouble("longitude")));
        }
        return out;
    }

    // ---------- dates ----------

    public static Calendar tokyoNow() {
        return Calendar.getInstance(TimeZone.getTimeZone("Asia/Tokyo"));
    }

    public static String dateStr(Calendar cal) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.JAPAN);
        f.setTimeZone(TimeZone.getTimeZone("Asia/Tokyo"));
        return f.format(cal.getTime());
    }

    /** Date the widget/app should headline: once the return window is
     * over, show tomorrow so the next morning can be prepared. */
    public static boolean targetIsTomorrow(Context ctx) {
        return tokyoNow().get(Calendar.HOUR_OF_DAY) >= returnTo(ctx);
    }

    public static String targetDate(Context ctx) {
        Calendar cal = tokyoNow();
        if (targetIsTomorrow(ctx)) cal.add(Calendar.DAY_OF_YEAR, 1);
        return dateStr(cal);
    }
}
