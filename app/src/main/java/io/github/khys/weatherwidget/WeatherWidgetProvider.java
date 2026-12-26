package io.github.khys.weatherwidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class WeatherWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        final PendingResult pending = goAsync();
        new Thread(() -> {
            try {
                try {
                    WeatherData.fetchAndCache(ctx);
                } catch (Exception ignored) {
                    // fall back to cache
                }
                for (int id : ids) render(ctx, mgr, id);
            } finally {
                pending.finish();
            }
        }).start();
    }

    @Override
    public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr,
                                          int id, Bundle newOptions) {
        render(ctx, mgr, id); // from cache; next periodic update refetches
    }

    @Override
    public void onEnabled(Context ctx) {
        Scheduler.schedule(ctx);
    }

    public static void updateAll(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(
                new ComponentName(ctx, WeatherWidgetProvider.class));
        for (int id : ids) render(ctx, mgr, id);
    }

    static void render(Context ctx, AppWidgetManager mgr, int id) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget);
        Intent open = new Intent(ctx, MainActivity.class);
        rv.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(
                ctx, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        Bundle opts = mgr.getAppWidgetOptions(id);
        // Portrait size is MIN_WIDTH x MAX_HEIGHT; MIN_HEIGHT is the
        // landscape height. Using min x min squashes the bitmap.
        int wDp = Math.max(180, opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250));
        int hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        if (hDp <= 0) {
            hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180);
        }
        hDp = Math.max(110, hDp);
        int w = Math.min(1200, wDp * 3);
        int h = Math.min(900, hDp * 3);

        String json = WeatherData.cachedJson(ctx);
        Bitmap bmp = null;
        if (json != null) {
            try {
                List<WeatherLogic.Hour> hours = WeatherData.parse(json);
                String date = WeatherData.targetDate(ctx);
                WeatherLogic.Decision d = WeatherData.decide(ctx, hours, date);
                if (d != null) {
                    bmp = Draw.renderWidget(d, hours, date, dateLabel(ctx), w, h,
                            WeatherData.departHour(ctx), WeatherData.returnFrom(ctx),
                            WeatherData.returnTo(ctx),
                            WeatherData.parseCurrent(json),
                            WeatherData.nowHourFor(date), true);
                }
            } catch (Exception ignored) {
            }
        }
        if (bmp != null) {
            rv.setImageViewBitmap(R.id.widget_image, bmp);
            rv.setViewVisibility(R.id.widget_message, android.view.View.GONE);
            rv.setViewVisibility(R.id.widget_image, android.view.View.VISIBLE);
        } else {
            rv.setViewVisibility(R.id.widget_image, android.view.View.GONE);
            rv.setViewVisibility(R.id.widget_message, android.view.View.VISIBLE);
            rv.setTextViewText(R.id.widget_message,
                    "天気を取得できませんでした\nタップして開く");
        }
        mgr.updateAppWidget(id, rv);
    }

    static String dateLabel(Context ctx) {
        Calendar cal = WeatherData.tokyoNow();
        boolean tomorrow = WeatherData.targetIsTomorrow(ctx);
        if (tomorrow) cal.add(Calendar.DAY_OF_YEAR, 1);
        SimpleDateFormat f = new SimpleDateFormat("M/d(E)", Locale.JAPAN);
        f.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Tokyo"));
        return (tomorrow ? "明日 " : "今日 ") + f.format(cal.getTime())
                + "・" + WeatherData.placeName(ctx);
    }
}
