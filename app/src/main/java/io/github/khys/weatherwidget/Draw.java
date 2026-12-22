package io.github.khys.weatherwidget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import java.util.List;
import java.util.Locale;

/** Canvas drawing for the conclusion icons and the 06:00-21:00 graph.
 * Umbrella shapes differ in silhouette, not just label: long umbrella =
 * wide open canopy + long shaft + J handle; folding = narrow closed
 * bundle + belt + short shaft. */
public final class Draw {
    public static final int NAVY = 0xFF232F3E;
    public static final int BLUE = 0xFF2E7FC2;
    public static final int ORANGE = 0xFFE07B24;
    public static final int GREY = 0xFF6B7684;
    public static final int LIGHT = 0xFFDCE0E4;

    private Draw() {}

    private static Paint paint(int color, float width) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        return p;
    }

    /** Draw umbrella icon inside box (x,y,w,h). */
    public static void umbrella(Canvas c, float x, float y, float w, float h, int type) {
        float u = Math.min(w, h) / 100f * 1.06f;
        float cx = x + w / 2f;
        float top = y + h / 2f - 50 * u;
        if (type == WeatherLogic.UMBRELLA_LONG) {
            // Wide open canopy
            Path canopy = new Path();
            canopy.moveTo(cx - 44 * u, top + 42 * u);
            canopy.quadTo(cx, top - 6 * u, cx + 44 * u, top + 42 * u);
            // scalloped lower edge
            canopy.quadTo(cx + 33 * u, top + 34 * u, cx + 22 * u, top + 42 * u);
            canopy.quadTo(cx + 11 * u, top + 34 * u, cx, top + 42 * u);
            canopy.quadTo(cx - 11 * u, top + 34 * u, cx - 22 * u, top + 42 * u);
            canopy.quadTo(cx - 33 * u, top + 34 * u, cx - 44 * u, top + 42 * u);
            canopy.close();
            c.drawPath(canopy, fill(BLUE));
            // ribs
            Paint rib = paint(0xFFFFFFFF, 2.2f * u);
            c.drawLine(cx, top + 14 * u, cx - 22 * u, top + 40 * u, rib);
            c.drawLine(cx, top + 14 * u, cx + 22 * u, top + 40 * u, rib);
            // tip + long shaft + J handle
            Paint shaft = paint(NAVY, 4.5f * u);
            c.drawLine(cx, top + 4 * u, cx, top + 12 * u, shaft);
            Path handle = new Path();
            handle.moveTo(cx, top + 40 * u);
            handle.lineTo(cx, top + 88 * u);
            handle.arcTo(new RectF(cx - 14 * u, top + 74 * u, cx, top + 96 * u),
                    0, 180, false);
            c.drawPath(handle, shaft);
        } else if (type == WeatherLogic.UMBRELLA_FOLDING) {
            // Narrow closed bundle, slightly tapered, with belt
            Path bundle = new Path();
            bundle.moveTo(cx, top + 6 * u);
            bundle.quadTo(cx + 13 * u, top + 22 * u, cx + 11 * u, top + 62 * u);
            bundle.quadTo(cx + 10 * u, top + 72 * u, cx, top + 74 * u);
            bundle.quadTo(cx - 10 * u, top + 72 * u, cx - 11 * u, top + 62 * u);
            bundle.quadTo(cx - 13 * u, top + 22 * u, cx, top + 6 * u);
            bundle.close();
            c.drawPath(bundle, fill(BLUE));
            // fold lines
            Paint fold = paint(0xFFFFFFFF, 2.2f * u);
            c.drawLine(cx - 5 * u, top + 16 * u, cx - 4 * u, top + 68 * u, fold);
            c.drawLine(cx + 5 * u, top + 16 * u, cx + 4 * u, top + 68 * u, fold);
            // belt
            c.drawRect(cx - 12 * u, top + 50 * u, cx + 12 * u, top + 58 * u,
                    fill(ORANGE));
            // short shaft + small hook
            Paint shaft = paint(NAVY, 4.5f * u);
            Path handle = new Path();
            handle.moveTo(cx, top + 74 * u);
            handle.lineTo(cx, top + 90 * u);
            handle.arcTo(new RectF(cx - 10 * u, top + 80 * u, cx, top + 97 * u),
                    0, 180, false);
            c.drawPath(handle, shaft);
        } else {
            // No umbrella: sun
            Paint sun = paint(ORANGE, 5f * u);
            float cy = top + 50 * u;
            c.drawCircle(cx, cy, 20 * u, fill(0xFFF5A623));
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * i / 4;
                c.drawLine(cx + (float) Math.cos(a) * 27 * u,
                        cy + (float) Math.sin(a) * 27 * u,
                        cx + (float) Math.cos(a) * 38 * u,
                        cy + (float) Math.sin(a) * 38 * u, sun);
            }
        }
    }

    /** Draw clothing icon inside box. Stage 0=down .. 5=short sleeve. */
    public static void clothing(Canvas c, float x, float y, float w, float h, int stage) {
        float u = Math.min(w, h) / 100f * 1.06f;
        float cx = x + w / 2f;
        float top = y + h / 2f - 50 * u;
        int color = stage <= 1 ? NAVY : stage <= 3 ? 0xFF3E6B8C
                : stage == 4 ? 0xFF5B8C5A : ORANGE;
        float bodyHalf = stage == 0 ? 24 * u : 20 * u;      // down is puffy
        float bodyBottom = top + (stage == 1 ? 92 : stage == 0 ? 84 : 80) * u; // coat is long
        float shoulderY = top + 22 * u;
        boolean shortSleeve = stage == 5;
        float sleeveEndY = top + (shortSleeve ? 44 : 76) * u;
        float sleeveOut = shortSleeve ? 40 * u : 34 * u;

        Path body = new Path();
        body.moveTo(cx - 10 * u, top + 14 * u);
        body.lineTo(cx - bodyHalf, shoulderY);
        body.lineTo(cx - sleeveOut, sleeveEndY);
        body.lineTo(cx - bodyHalf + 2 * u, sleeveEndY + (shortSleeve ? 8 : 2) * u);
        body.lineTo(cx - bodyHalf, bodyBottom);
        body.lineTo(cx + bodyHalf, bodyBottom);
        body.lineTo(cx + bodyHalf, sleeveEndY + (shortSleeve ? 8 : 2) * u);
        body.lineTo(cx + sleeveOut, sleeveEndY);
        body.lineTo(cx + bodyHalf, shoulderY);
        body.lineTo(cx + 10 * u, top + 14 * u);
        body.quadTo(cx, top + 24 * u, cx - 10 * u, top + 14 * u);
        body.close();
        c.drawPath(body, fill(color));

        Paint detail = paint(0xFFFFFFFF, 2.4f * u);
        if (stage == 0) {
            // down quilting
            for (int i = 0; i < 3; i++) {
                float ly = top + (38 + i * 16) * u;
                c.drawLine(cx - bodyHalf + 3 * u, ly, cx + bodyHalf - 3 * u, ly, detail);
            }
            c.drawLine(cx, top + 24 * u, cx, bodyBottom - 2 * u, detail);
        } else if (stage == 1) {
            // coat buttons + belt
            c.drawLine(cx, top + 24 * u, cx, bodyBottom - 2 * u, detail);
            c.drawRect(cx - bodyHalf, top + 58 * u, cx + bodyHalf, top + 64 * u,
                    fill(0xFF10161F));
        } else if (stage == 2) {
            // jacket lapels
            c.drawLine(cx - 10 * u, top + 16 * u, cx, top + 42 * u, detail);
            c.drawLine(cx + 10 * u, top + 16 * u, cx, top + 42 * u, detail);
            c.drawLine(cx, top + 42 * u, cx, bodyBottom - 2 * u, detail);
        } else if (stage == 3) {
            // sweater ribbing
            for (int i = 0; i < 4; i++) {
                float ly = bodyBottom - (4 + i * 4) * u;
                c.drawLine(cx - bodyHalf + 3 * u, ly, cx + bodyHalf - 3 * u, ly, detail);
            }
        }
    }

    /** Graph with legend and values, so it reads at a glance:
     * orange line = apparent temperature (value labels every 3h),
     * blue bars = rainfall mm/h against a dashed 1mm/h line
     * (the long-umbrella threshold), max rainfall labelled.
     * Window is depart-2h .. return-to (defaults 06:00-21:00). */
    public static void graph(Canvas c, float x, float y, float w, float h,
                             List<WeatherLogic.Hour> hours, String date,
                             int departHour, int returnFrom, int returnTo,
                             float nowHour) {
        int from = Math.max(0, Math.min(departHour - 2, returnTo - 4));
        int to = Math.min(23, Math.max(returnTo, from + 4));
        int n = to - from + 1;
        WeatherLogic.Hour[] hs = new WeatherLogic.Hour[n];
        double maxPrecip = 0, minApp = 99, maxApp = -99;
        int maxPrecipHour = -1;
        for (WeatherLogic.Hour hr : hours) {
            if (!hr.date.equals(date) || hr.hour < from || hr.hour > to) continue;
            hs[hr.hour - from] = hr;
            if (hr.precip > maxPrecip) {
                maxPrecip = hr.precip;
                maxPrecipHour = hr.hour;
            }
            minApp = Math.min(minApp, hr.apparent);
            maxApp = Math.max(maxApp, hr.apparent);
        }
        if (minApp == 99) return;
        // Fixed scales so heights compare across days: rainfall
        // 0-5mm/h (1mm/h line at 20% height), temperature a 20°C
        // window aligned to 5°C steps (see WeatherLogic).
        double precipTop = WeatherLogic.precipTop();
        double[] tempWin = WeatherLogic.tempWindow(minApp, maxApp);
        double tempLo = tempWin[0], tempHi = tempWin[1];

        float legendH = h * 0.16f;
        float labelH = h * 0.18f;
        float plotTop = y + legendH;
        float plotH = h - legendH - labelH;
        float plotBottom = plotTop + plotH;
        float slot = w / (float) n;
        float textSize = legendH * 0.72f;

        // --- legend row ---
        Paint legend = fill(GREY);
        legend.setTextSize(textSize);
        legend.setFakeBoldText(true);
        float ly = y + legendH * 0.78f;
        float lx = x;
        Paint sample = paint(ORANGE, Math.max(3f, h * 0.022f));
        c.drawLine(lx, ly - textSize * 0.35f, lx + textSize * 1.4f,
                ly - textSize * 0.35f, sample);
        lx += textSize * 1.7f;
        c.drawText("体感温度", lx, ly, legend);
        lx += legend.measureText("体感温度") + textSize * 0.9f;
        c.drawRect(lx, ly - textSize * 0.85f, lx + textSize * 0.9f, ly, fill(BLUE));
        lx += textSize * 1.2f;
        c.drawText("雨量", lx, ly, legend);
        lx += legend.measureText("雨量") + textSize * 0.9f;
        Paint rainInfo = fill(BLUE);
        rainInfo.setTextSize(textSize);
        rainInfo.setFakeBoldText(true);
        String rainText = maxPrecip < 0.05
                ? "雨の予報なし"
                : "雨は最大 " + fmt1(maxPrecip) + "mm/h（" + maxPrecipHour + "時）";
        while (lx + rainInfo.measureText(rainText) > x + w
                && rainInfo.getTextSize() > textSize * 0.6f) {
            rainInfo.setTextSize(rainInfo.getTextSize() * 0.92f);
        }
        c.drawText(rainText, lx, ly, rainInfo);

        // --- 1mm/h threshold line ---
        float threshY = plotBottom - (float) (1.0 / precipTop) * plotH;
        Paint thresh = paint(0xFF9FC3E0, Math.max(1.5f, h * 0.010f));
        thresh.setPathEffect(new android.graphics.DashPathEffect(
                new float[]{h * 0.035f, h * 0.025f}, 0));
        c.drawLine(x, threshY, x + w, threshY, thresh);

        // --- clothing-stage boundary grid (5/10/15/20/25°C inside the
        // window): faint dotted, no labels, thinner than the 1mm/h line
        Paint grid = paint(0xFFE8DCCB, Math.max(1f, h * 0.006f));
        grid.setPathEffect(new android.graphics.DashPathEffect(
                new float[]{h * 0.012f, h * 0.018f}, 0));
        for (double b = 5; b <= 25; b += 5) {
            if (b <= tempLo || b >= tempHi) continue;
            float gy = plotBottom
                    - (float) ((b - tempLo) / (tempHi - tempLo)) * plotH;
            c.drawLine(x, gy, x + w, gy, grid);
        }

        // --- temperature axis ends, small grey at the left edge ---
        Paint axis = fill(GREY);
        axis.setTextSize(textSize * 0.72f);
        axis.setFakeBoldText(true);
        Paint axisHalo = paint(0xFFFFFFFF, textSize * 0.24f);
        axisHalo.setTextSize(textSize * 0.72f);
        axisHalo.setFakeBoldText(true);
        axisHalo.setStyle(Paint.Style.STROKE);
        String hiText = Math.round(tempHi) + "℃";
        String loText = Math.round(tempLo) + "℃";
        c.drawText(hiText, x, plotTop + textSize * 0.72f, axisHalo);
        c.drawText(hiText, x, plotTop + textSize * 0.72f, axis);
        c.drawText(loText, x, plotBottom - textSize * 0.18f, axisHalo);
        c.drawText(loText, x, plotBottom - textSize * 0.18f, axis);

        // --- departure / return markers with labels ---
        Paint marker = paint(0xFFF0B27A, Math.max(1.5f, h * 0.010f));
        marker.setPathEffect(new android.graphics.DashPathEffect(
                new float[]{h * 0.03f, h * 0.02f}, 0));
        float departX = x + slot * (departHour - from + 0.5f);
        float returnX = x + slot * (returnFrom - from + 0.5f);
        c.drawLine(departX, plotTop, departX, plotBottom, marker);
        c.drawLine(returnX, plotTop, returnX, plotBottom, marker);
        Paint markerLabel = fill(0xFFC46A1B);
        markerLabel.setTextSize(textSize * 0.85f);
        markerLabel.setFakeBoldText(true);
        markerLabel.setTextAlign(Paint.Align.CENTER);
        Paint mHalo = paint(0xFFFFFFFF, textSize * 0.30f);
        mHalo.setTextSize(textSize * 0.85f);
        mHalo.setFakeBoldText(true);
        mHalo.setTextAlign(Paint.Align.CENTER);
        mHalo.setStyle(Paint.Style.STROKE);
        c.drawText("外出", departX, plotTop + textSize * 0.9f, mHalo);
        c.drawText("外出", departX, plotTop + textSize * 0.9f, markerLabel);
        c.drawText("帰宅", returnX, plotTop + textSize * 0.9f, mHalo);
        c.drawText("帰宅", returnX, plotTop + textSize * 0.9f, markerLabel);

        // --- now line ---
        if (nowHour >= from && nowHour <= to + 1) {
            float nowX = x + slot * (nowHour - from + 0.5f);
            Paint now = paint(0xFFB3261E, Math.max(2.5f, h * 0.018f));
            c.drawLine(nowX, plotTop, nowX, plotBottom, now);
            Paint nowLabel = fill(0xFFB3261E);
            nowLabel.setTextSize(textSize * 0.85f);
            nowLabel.setFakeBoldText(true);
            nowLabel.setTextAlign(Paint.Align.CENTER);
            Paint nHalo = paint(0xFFFFFFFF, textSize * 0.30f);
            nHalo.setTextSize(textSize * 0.85f);
            nHalo.setFakeBoldText(true);
            nHalo.setTextAlign(Paint.Align.CENTER);
            nHalo.setStyle(Paint.Style.STROKE);
            float nx = Math.max(x + textSize, Math.min(x + w - textSize, nowX));
            boolean collide = Math.abs(nowX - departX) < textSize * 2.4f
                    || Math.abs(nowX - returnX) < textSize * 2.4f;
            float ny = plotTop + textSize * (collide ? 2.05f : 0.9f);
            c.drawText("現在", nx, ny, nHalo);
            c.drawText("現在", nx, ny, nowLabel);
        }

        // --- rainfall bars ---
        for (int i = 0; i < n; i++) {
            if (hs[i] == null || hs[i].precip <= 0) continue;
            float bh = (float) WeatherLogic.precipBarFraction(hs[i].precip)
                    * plotH;
            float bx = x + slot * i + slot * 0.16f;
            c.drawRect(bx, plotBottom - bh, bx + slot * 0.68f, plotBottom, fill(BLUE));
        }

        // --- apparent temperature line + value labels every 3h ---
        Paint line = paint(ORANGE, Math.max(3f, h * 0.022f));
        Path path = new Path();
        boolean started = false;
        float[] pxs = new float[n];
        float[] pys = new float[n];
        for (int i = 0; i < n; i++) {
            if (hs[i] == null) continue;
            pxs[i] = x + slot * (i + 0.5f);
            pys[i] = plotBottom - (float) ((hs[i].apparent - tempLo)
                    / (tempHi - tempLo)) * plotH;
            if (!started) { path.moveTo(pxs[i], pys[i]); started = true; }
            else path.lineTo(pxs[i], pys[i]);
        }
        c.drawPath(path, line);
        Paint value = fill(ORANGE);
        value.setTextSize(textSize * 0.95f);
        value.setFakeBoldText(true);
        value.setTextAlign(Paint.Align.CENTER);
        for (int hr = from; hr <= to; hr += 3) {
            int i = hr - from;
            if (hs[i] == null) continue;
            c.drawCircle(pxs[i], pys[i], Math.max(2.5f, h * 0.016f), fill(ORANGE));
            float vy = Math.max(plotTop + textSize * 0.95f, pys[i] - textSize * 0.35f);
            Paint vHalo = paint(0xFFFFFFFF, textSize * 0.30f);
            vHalo.setTextSize(textSize * 0.95f);
            vHalo.setFakeBoldText(true);
            vHalo.setTextAlign(Paint.Align.CENTER);
            vHalo.setStyle(Paint.Style.STROKE);
            c.drawText(Math.round(hs[i].apparent) + "℃", pxs[i], vy, vHalo);
            c.drawText(Math.round(hs[i].apparent) + "℃", pxs[i], vy, value);
        }

        // --- threshold label, last so nothing paints over it ---
        // Position chosen to avoid both rain bars and the temperature
        // line/labels: try every window, above and below the line.
        {
            String tText = "1mm/h＝長傘の目安";
            Paint threshLabel = fill(BLUE);
            threshLabel.setTextSize(textSize * 0.82f);
            threshLabel.setFakeBoldText(true);
            threshLabel.setTextAlign(Paint.Align.CENTER);
            float tw = threshLabel.measureText(tText);
            int span = Math.max(3, (int) Math.ceil(tw / slot));
            float bestScore = Float.MAX_VALUE;
            int bestStart = 0;
            boolean bestBelow = false;
            for (int side = 0; side < 2; side++) {
                boolean below = side == 1;
                float bandTop = below ? threshY + textSize * 0.25f
                        : threshY - textSize * 1.05f;
                float bandBottom = bandTop + textSize * 1.05f;
                if (bandBottom > plotBottom) continue;
                for (int s0 = 0; s0 + span <= n; s0++) {
                    float score = below ? 0.15f : 0f;
                    for (int i = s0; i < s0 + span; i++) {
                        if (hs[i] == null) continue;
                        // rain bar reaching into the band
                        float barTop = plotBottom
                                - (float) WeatherLogic.precipBarFraction(
                                        hs[i].precip) * plotH;
                        if (hs[i].precip > 0 && barTop < bandBottom) {
                            score += 2f + (float) hs[i].precip;
                        }
                        // temperature line passing through the band
                        if (pys[i] > bandTop - textSize * 0.3f
                                && pys[i] < bandBottom + textSize * 0.3f) {
                            score += 1.5f;
                        }
                        // temperature value label (every 3h) in the band
                        int hr = from + i;
                        if (hr % 3 == 0) {
                            float vy = Math.max(plotTop + textSize * 0.95f,
                                    pys[i] - textSize * 0.35f);
                            if (vy > bandTop - textSize * 0.2f
                                    && vy < bandBottom + textSize * 0.9f) {
                                score += 1.5f;
                            }
                        }
                    }
                    if (score < bestScore) {
                        bestScore = score;
                        bestStart = s0;
                        bestBelow = below;
                    }
                }
            }
            float cx = x + slot * (bestStart + span / 2f);
            cx = Math.max(x + tw / 2f + textSize * 0.2f,
                    Math.min(x + w - tw / 2f - textSize * 0.2f, cx));
            float ty = bestBelow ? threshY + textSize * 1.05f
                    : threshY - textSize * 0.22f;
            Paint pill = fill(0xE6FFFFFF);
            float padX = textSize * 0.35f;
            float padY = textSize * 0.22f;
            c.drawRoundRect(cx - tw / 2f - padX, ty - textSize * 0.82f - padY,
                    cx + tw / 2f + padX, ty + padY,
                    textSize * 0.4f, textSize * 0.4f, pill);
            c.drawText(tText, cx, ty, threshLabel);
        }

        // --- baseline + hour labels ---
        Paint base = paint(LIGHT, Math.max(1.5f, h * 0.010f));
        c.drawLine(x, plotBottom, x + w, plotBottom, base);
        Paint text = fill(GREY);
        text.setTextSize(labelH * 0.78f);
        text.setFakeBoldText(true);
        text.setTextAlign(Paint.Align.CENTER);
        for (int hr = from; hr <= to; hr += 3) {
            c.drawText(hr + "時", x + slot * (hr - from + 0.5f),
                    y + h - labelH * 0.14f, text);
        }
    }

    private static void label(Canvas c, String s, float cx, float baseline,
                              float size, int color, boolean bold) {
        labelFit(c, s, cx, baseline, size, Float.MAX_VALUE, color, bold);
    }

    /** Label that shrinks to fit its column instead of overlapping
     * the neighbouring label. */
    private static void labelFit(Canvas c, String s, float cx, float baseline,
                                 float size, float maxWidth, int color,
                                 boolean bold) {
        Paint p = fill(color);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(bold);
        while (p.measureText(s) > maxWidth && p.getTextSize() > size * 0.55f) {
            p.setTextSize(p.getTextSize() * 0.92f);
        }
        c.drawText(s, cx, baseline, p);
    }

    /** Whole-widget bitmap: conclusion icons on top, graph below. */
    public static Bitmap renderWidget(WeatherLogic.Decision d,
                                      List<WeatherLogic.Hour> hours, String date,
                                      String dateLabel, int w, int h,
                                      int departHour, int returnFrom, int returnTo,
                                      WeatherData.Current current, float nowHour) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float pad = Math.min(w, h) * 0.055f;
        float headH = h * 0.075f;
        Paint head = fill(GREY);
        head.setTextSize(headH * 0.62f);
        head.setFakeBoldText(true);
        c.drawText(dateLabel, pad, pad + headH * 0.75f, head);
        // Two icon groups: 通勤 (commute judgment) and 今・近所 (right now).
        float groupTitleH = h * 0.062f;
        float iconTop = pad + headH + groupTitleH;
        float iconH = h * 0.240f;
        boolean two = d.clothingDiffers();
        boolean hasNow = current != null && !Double.isNaN(current.apparent);
        float availW = w - pad * 2;
        float commuteW = hasNow ? availW * (two ? 0.58f : 0.52f) : availW;
        float groupInset = w * 0.018f;
        float nowW = availW - commuteW;

        // group titles
        Paint gt = fill(GREY);
        gt.setTextSize(groupTitleH * 0.78f);
        gt.setFakeBoldText(true);
        gt.setTextAlign(Paint.Align.CENTER);
        c.drawText("通勤", pad + commuteW / 2f, pad + headH + groupTitleH * 0.85f, gt);
        if (hasNow) {
            Paint gtNow = fill(current.raining() || current.snowing() ? BLUE : GREY);
            gtNow.setTextSize(groupTitleH * 0.78f);
            gtNow.setFakeBoldText(true);
            gtNow.setTextAlign(Paint.Align.CENTER);
            String sky = current.raining() ? "雨" : current.snowing() ? "雪" : "雨なし";
            String nowTitle = "今・近所 " + current.time + " " + sky;
            while (gtNow.measureText(nowTitle) > nowW * 0.98f
                    && gtNow.getTextSize() > groupTitleH * 0.45f) {
                gtNow.setTextSize(gtNow.getTextSize() * 0.92f);
            }
            c.drawText(nowTitle,
                    pad + commuteW + nowW / 2f,
                    pad + headH + groupTitleH * 0.85f, gtNow);
            // divider
            Paint div = paint(0xFFE2E6EC, Math.max(1.5f, h * 0.006f));
            c.drawLine(pad + commuteW, pad + headH + groupTitleH * 0.2f,
                    pad + commuteW, iconTop + iconH + h * 0.075f, div);
        }

        float labelY = iconTop + iconH + h * 0.062f;
        float labelSize = h * 0.062f;
        // commute group: umbrella + clothing (morning/evening when different)
        int commuteCols = two ? 3 : 2;
        float colW = (commuteW - groupInset * 2) / commuteCols;
        float cx0 = pad + groupInset;
        umbrella(c, cx0, iconTop, colW, iconH, d.umbrella);
        labelFit(c, WeatherLogic.UMBRELLA_NAMES[d.umbrella], cx0 + colW / 2f,
                labelY, labelSize, colW * 0.98f, NAVY, true);
        clothing(c, cx0 + colW, iconTop, colW, iconH, d.morningClothing);
        labelFit(c, (two ? "朝" : "") + WeatherLogic.CLOTHING_NAMES[d.morningClothing]
                        + Math.round(d.morningApparent) + "℃",
                cx0 + colW * 1.5f, labelY, labelSize, colW * 0.98f, NAVY, true);
        if (two) {
            clothing(c, cx0 + colW * 2, iconTop, colW, iconH, d.eveningClothing);
            labelFit(c, "夜" + WeatherLogic.CLOTHING_NAMES[d.eveningClothing]
                            + Math.round(d.eveningApparent) + "℃",
                    cx0 + colW * 2.5f, labelY, labelSize, colW * 0.98f, NAVY, true);
        }

        // now group: umbrella for a short outing + clothing for right now
        if (hasNow) {
            java.util.List<WeatherLogic.Hour> next = new java.util.ArrayList<>();
            int nowH = (int) Math.floor(nowHour);
            for (WeatherLogic.Hour hr : hours) {
                if (hr.date.equals(date) && hr.hour >= nowH && hr.hour <= nowH + 2) {
                    next.add(hr);
                }
            }
            int nowUmb = WeatherLogic.nowUmbrella(
                    current.raining() || current.snowing(),
                    current.precipPerHour(), next);
            int nowCloth = WeatherLogic.clothingStage(current.apparent);
            float nColW = (nowW - groupInset * 2) / 2f;
            float nx = pad + commuteW + groupInset;
            umbrella(c, nx, iconTop, nColW, iconH, nowUmb);
            labelFit(c, WeatherLogic.UMBRELLA_NAMES[nowUmb], nx + nColW / 2f,
                    labelY, labelSize, nColW * 0.98f, NAVY, true);
            clothing(c, nx + nColW, iconTop, nColW, iconH, nowCloth);
            labelFit(c, WeatherLogic.CLOTHING_NAMES[nowCloth]
                            + Math.round(current.apparent) + "℃",
                    nx + nColW * 1.5f, labelY, labelSize, nColW * 0.98f, NAVY, true);
        }
        float graphY = iconTop + iconH + h * 0.095f;
        graph(c, pad, graphY, w - pad * 2, h - graphY - pad * 0.6f, hours, date,
                departHour, returnFrom, returnTo, nowHour);
        return bmp;
    }

    public static String fmt1(double v) {
        return String.format(Locale.JAPAN, "%.1f", v);
    }
}
