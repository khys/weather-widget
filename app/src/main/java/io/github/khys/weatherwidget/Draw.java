package io.github.khys.weatherwidget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import java.util.ArrayList;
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
    /** Home-screen widget background (widget_bg.xml uses the same). */
    public static final int WIDGET_BG = 0xF2191C22;

    /** Colour palette only: geometry, labels and tap behaviour are
     * shared between the light in-app card and the dark widget. */
    private static final class Palette {
        final int text, muted, blue, orange, red, shaft, iconDetail;
        final int thresh, grid, markerLabel, markerLine, divider;
        final int baseline, halo, pill, coatBelt;
        final int[] clothing;

        Palette(int text, int muted, int blue, int orange, int red,
                int shaft, int thresh, int grid, int markerLabel,
                int markerLine, int divider, int baseline, int halo,
                int pill, int coatBelt, int[] clothing) {
            this.text = text; this.muted = muted; this.blue = blue;
            this.orange = orange; this.red = red; this.shaft = shaft;
            this.iconDetail = 0xFFFFFFFF; this.thresh = thresh;
            this.grid = grid; this.markerLabel = markerLabel;
            this.markerLine = markerLine; this.divider = divider;
            this.baseline = baseline; this.halo = halo; this.pill = pill;
            this.coatBelt = coatBelt; this.clothing = clothing;
        }
    }

    private static final Palette LIGHT_PALETTE = new Palette(
            NAVY, GREY, BLUE, ORANGE, 0xFFB3261E, NAVY,
            0xFF9FC3E0, 0xFFE8DCCB, 0xFFC46A1B, 0xFFF0B27A,
            0xFFE2E6EC, LIGHT, 0xFFFFFFFF, 0xE6FFFFFF, 0xFF10161F,
            new int[]{NAVY, NAVY, 0xFF3E6B8C, 0xFF3E6B8C,
                    0xFF5B8C5A, ORANGE});

    private static final Palette DARK_PALETTE = new Palette(
            0xFFF8FAFC, 0xFFA8B0BC, 0xFF5EA9E6, 0xFFFB923C,
            0xFFF87171, 0xFFE2E8F0,
            0xFF7FB3D9, 0x40E8DCCB, 0xFFFDBA74, 0x99FB923C,
            0x2EFFFFFF, 0x40FFFFFF, 0xFF191C22, 0xF02A303A,
            0xFF111827,
            new int[]{0xFF52657A, 0xFF52657A, 0xFF5B84A8, 0xFF5B84A8,
                    0xFF6FA86B, 0xFFFB923C});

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
        umbrella(c, x, y, w, h, type, LIGHT_PALETTE);
    }

    private static void umbrella(Canvas c, float x, float y, float w, float h,
                                 int type, Palette p) {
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
            c.drawPath(canopy, fill(p.blue));
            // ribs
            Paint rib = paint(p.iconDetail, 2.2f * u);
            c.drawLine(cx, top + 14 * u, cx - 22 * u, top + 40 * u, rib);
            c.drawLine(cx, top + 14 * u, cx + 22 * u, top + 40 * u, rib);
            // tip + long shaft + J handle
            Paint shaft = paint(p.shaft, 4.5f * u);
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
            c.drawPath(bundle, fill(p.blue));
            // fold lines
            Paint fold = paint(p.iconDetail, 2.2f * u);
            c.drawLine(cx - 5 * u, top + 16 * u, cx - 4 * u, top + 68 * u, fold);
            c.drawLine(cx + 5 * u, top + 16 * u, cx + 4 * u, top + 68 * u, fold);
            // belt
            c.drawRect(cx - 12 * u, top + 50 * u, cx + 12 * u, top + 58 * u,
                    fill(p.orange));
            // short shaft + small hook
            Paint shaft = paint(p.shaft, 4.5f * u);
            Path handle = new Path();
            handle.moveTo(cx, top + 74 * u);
            handle.lineTo(cx, top + 90 * u);
            handle.arcTo(new RectF(cx - 10 * u, top + 80 * u, cx, top + 97 * u),
                    0, 180, false);
            c.drawPath(handle, shaft);
        } else {
            // No umbrella: sun
            Paint sun = paint(p.orange, 5f * u);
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
        clothing(c, x, y, w, h, stage, LIGHT_PALETTE);
    }

    private static void clothing(Canvas c, float x, float y, float w, float h,
                                 int stage, Palette p) {
        float u = Math.min(w, h) / 100f * 1.06f;
        float cx = x + w / 2f;
        float top = y + h / 2f - 50 * u;
        int color = p.clothing[Math.max(0, Math.min(5, stage))];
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

        Paint detail = paint(p.iconDetail, 2.4f * u);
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
                    fill(p.coatBelt));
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

    /** Label box {left, top, right, bottom} for centred text, padded
     * a little so chosen spots keep a visible gap. */
    private static double[] labelBox(float cx, float baseline, float width,
                                     float size) {
        float pad = size * 0.18f;
        return new double[]{cx - width / 2f - pad, baseline - size - pad,
                cx + width / 2f + pad, baseline + size * 0.28f + pad};
    }

    /** Pick the best candidate centre {cx, baseline} avoiding the
     * obstacle boxes (WeatherLogic.chooseLabel), then register the
     * chosen box as an obstacle for later labels. Candidates are
     * {cx, baseline, penalty}; cx is clamped inside [minCx, maxCx]. */
    private static float[] placeLabel(float[][] candidates, float width,
                                      float size, float minCx, float maxCx,
                                      List<double[]> obstacles) {
        double[][] boxes = new double[candidates.length][];
        double[] penalties = new double[candidates.length];
        for (int i = 0; i < candidates.length; i++) {
            float cx = Math.max(minCx, Math.min(maxCx, candidates[i][0]));
            boxes[i] = labelBox(cx, candidates[i][1], width, size);
            penalties[i] = candidates[i][2];
        }
        int best = WeatherLogic.chooseLabel(boxes,
                obstacles.toArray(new double[0][]), penalties);
        obstacles.add(boxes[best]);
        float cx = Math.max(minCx, Math.min(maxCx, candidates[best][0]));
        return new float[]{cx, candidates[best][1]};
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
        graph(c, x, y, w, h, hours, date, departHour, returnFrom,
                returnTo, nowHour, LIGHT_PALETTE);
    }

    private static void graph(Canvas c, float x, float y, float w, float h,
                              List<WeatherLogic.Hour> hours, String date,
                              int departHour, int returnFrom, int returnTo,
                              float nowHour, Palette p) {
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
        Paint legend = fill(p.muted);
        legend.setTextSize(textSize);
        legend.setFakeBoldText(true);
        float ly = y + legendH * 0.78f;
        float lx = x;
        Paint sample = paint(p.orange, Math.max(3f, h * 0.022f));
        c.drawLine(lx, ly - textSize * 0.35f, lx + textSize * 1.4f,
                ly - textSize * 0.35f, sample);
        lx += textSize * 1.7f;
        c.drawText("体感温度", lx, ly, legend);
        lx += legend.measureText("体感温度") + textSize * 0.9f;
        c.drawRect(lx, ly - textSize * 0.85f, lx + textSize * 0.9f, ly, fill(p.blue));
        lx += textSize * 1.2f;
        c.drawText("雨量", lx, ly, legend);
        lx += legend.measureText("雨量") + textSize * 0.9f;
        Paint rainInfo = fill(p.blue);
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
        Paint thresh = paint(p.thresh, Math.max(1.5f, h * 0.010f));
        thresh.setPathEffect(new android.graphics.DashPathEffect(
                new float[]{h * 0.035f, h * 0.025f}, 0));
        c.drawLine(x, threshY, x + w, threshY, thresh);

        // --- clothing-stage boundary grid (5/10/15/20/25°C inside the
        // window): faint dotted, no labels, thinner than the 1mm/h line
        Paint grid = paint(p.grid, Math.max(1f, h * 0.006f));
        grid.setPathEffect(new android.graphics.DashPathEffect(
                new float[]{h * 0.012f, h * 0.018f}, 0));
        for (double b = 5; b <= 25; b += 5) {
            if (b <= tempLo || b >= tempHi) continue;
            float gy = plotBottom
                    - (float) ((b - tempLo) / (tempHi - tempLo)) * plotH;
            c.drawLine(x, gy, x + w, gy, grid);
        }

        // --- label placement, decided before drawing so nothing
        // overlaps: axis-end labels are fixed at the left edge and
        // everything else avoids them; then 外出/帰宅, then 現在,
        // then the temperature values avoid all of those.
        float[] pxs = new float[n];
        float[] pys = new float[n];
        for (int i = 0; i < n; i++) {
            if (hs[i] == null) continue;
            pxs[i] = x + slot * (i + 0.5f);
            pys[i] = plotBottom - (float) ((hs[i].apparent - tempLo)
                    / (tempHi - tempLo)) * plotH;
        }
        float departX = x + slot * (departHour - from + 0.5f);
        float returnX = x + slot * (returnFrom - from + 0.5f);
        boolean hasNow = nowHour >= from && nowHour <= to + 1;
        float nowX = x + slot * (nowHour - from + 0.5f);

        Paint axis = fill(p.muted);
        axis.setTextSize(textSize * 0.72f);
        axis.setFakeBoldText(true);
        String hiText = Math.round(tempHi) + "℃";
        String loText = Math.round(tempLo) + "℃";
        float hiBase = plotTop + textSize * 0.72f;
        float loBase = plotBottom - textSize * 0.18f;
        List<double[]> obstacles = new ArrayList<>();
        obstacles.add(labelBox(x + axis.measureText(hiText) / 2f, hiBase,
                axis.measureText(hiText), textSize * 0.72f));
        obstacles.add(labelBox(x + axis.measureText(loText) / 2f, loBase,
                axis.measureText(loText), textSize * 0.72f));

        // Marker labels: rows under the top edge, shifted sideways
        // when the direct spot collides (axis labels, each other).
        Paint markerLabel = fill(p.markerLabel);
        markerLabel.setTextSize(textSize * 0.85f);
        markerLabel.setFakeBoldText(true);
        markerLabel.setTextAlign(Paint.Align.CENTER);
        float markerW = markerLabel.measureText("外出");
        float[] rowBase = {plotTop + textSize * 0.9f,
                plotTop + textSize * 2.05f, plotTop + textSize * 3.2f};
        float[] xOff = {0, 1.3f, -1.3f, 2.6f, -2.6f};
        float[][] departCand = new float[rowBase.length * xOff.length][];
        float[][] returnCand = new float[rowBase.length * xOff.length][];
        float[][] nowCand = new float[rowBase.length * xOff.length][];
        for (int r = 0; r < rowBase.length; r++) {
            for (int o = 0; o < xOff.length; o++) {
                float pen = r * 4f + Math.abs(xOff[o]);
                int k = r * xOff.length + o;
                departCand[k] = new float[]{departX + xOff[o] * textSize,
                        rowBase[r], pen};
                returnCand[k] = new float[]{returnX + xOff[o] * textSize,
                        rowBase[r], pen};
                nowCand[k] = new float[]{nowX + xOff[o] * textSize,
                        rowBase[r], pen};
            }
        }
        float minCx = x + markerW / 2f;
        float maxCx = x + w - markerW / 2f;
        float[] departPos = placeLabel(departCand, markerW,
                textSize * 0.85f, minCx, maxCx, obstacles);
        float[] returnPos = placeLabel(returnCand, markerW,
                textSize * 0.85f, minCx, maxCx, obstacles);
        float[] nowPos = hasNow ? placeLabel(nowCand, markerW,
                textSize * 0.85f, minCx, maxCx, obstacles) : null;

        // Temperature values every 3h: above the point by default,
        // below or shifted sideways when that collides with a marker
        // label, the axis labels, or a neighbouring value.
        Paint value = fill(p.orange);
        value.setTextSize(textSize * 0.95f);
        value.setFakeBoldText(true);
        value.setTextAlign(Paint.Align.CENTER);
        List<float[]> valuePos = new ArrayList<>();
        List<String> valueText = new ArrayList<>();
        List<Integer> valueIdx = new ArrayList<>();
        for (int hr = from; hr <= to; hr += 3) {
            int i = hr - from;
            if (hs[i] == null) continue;
            String t = Math.round(hs[i].apparent) + "℃";
            float vw = value.measureText(t);
            float above = Math.max(plotTop + textSize * 0.95f,
                    pys[i] - textSize * 0.35f);
            float below = Math.min(plotBottom - textSize * 0.15f,
                    pys[i] + textSize * 1.25f);
            float[][] cand = {
                    {pxs[i], above, 0},
                    {pxs[i] + slot * 0.85f, above, 1},
                    {pxs[i] - slot * 0.85f, above, 1},
                    {pxs[i], below, 2},
                    {pxs[i] + slot * 0.85f, below, 3},
                    {pxs[i] - slot * 0.85f, below, 3},
                    {pxs[i] + slot * 1.7f, above, 4},
                    {pxs[i] - slot * 1.7f, above, 4},
                    {pxs[i] + slot * 1.7f, below, 5},
                    {pxs[i] - slot * 1.7f, below, 5},
            };
            valuePos.add(placeLabel(cand, vw, textSize * 0.95f,
                    x + vw / 2f, x + w - vw / 2f, obstacles));
            valueText.add(t);
            valueIdx.add(i);
        }

        // --- rainfall bars ---
        for (int i = 0; i < n; i++) {
            if (hs[i] == null || hs[i].precip <= 0) continue;
            float bh = (float) WeatherLogic.precipBarFraction(hs[i].precip)
                    * plotH;
            float bx = x + slot * i + slot * 0.16f;
            c.drawRect(bx, plotBottom - bh, bx + slot * 0.68f, plotBottom, fill(p.blue));
        }

        // --- departure / return / now lines ---
        Paint marker = paint(p.markerLine, Math.max(1.5f, h * 0.010f));
        marker.setPathEffect(new android.graphics.DashPathEffect(
                new float[]{h * 0.03f, h * 0.02f}, 0));
        c.drawLine(departX, plotTop, departX, plotBottom, marker);
        c.drawLine(returnX, plotTop, returnX, plotBottom, marker);
        if (hasNow) {
            Paint now = paint(p.red, Math.max(2.5f, h * 0.018f));
            c.drawLine(nowX, plotTop, nowX, plotBottom, now);
        }

        // --- apparent temperature line ---
        Paint line = paint(p.orange, Math.max(3f, h * 0.022f));
        Path path = new Path();
        boolean started = false;
        for (int i = 0; i < n; i++) {
            if (hs[i] == null) continue;
            if (!started) { path.moveTo(pxs[i], pys[i]); started = true; }
            else path.lineTo(pxs[i], pys[i]);
        }
        c.drawPath(path, line);
        for (int i : valueIdx) {
            c.drawCircle(pxs[i], pys[i], Math.max(2.5f, h * 0.016f),
                    fill(p.orange));
        }

        // --- labels last, with white halos ---
        Paint axisHalo = paint(p.halo, textSize * 0.24f);
        axisHalo.setTextSize(textSize * 0.72f);
        axisHalo.setFakeBoldText(true);
        axisHalo.setStyle(Paint.Style.STROKE);
        c.drawText(hiText, x, hiBase, axisHalo);
        c.drawText(hiText, x, hiBase, axis);
        c.drawText(loText, x, loBase, axisHalo);
        c.drawText(loText, x, loBase, axis);

        Paint mHalo = paint(p.halo, textSize * 0.30f);
        mHalo.setTextSize(textSize * 0.85f);
        mHalo.setFakeBoldText(true);
        mHalo.setTextAlign(Paint.Align.CENTER);
        mHalo.setStyle(Paint.Style.STROKE);
        c.drawText("外出", departPos[0], departPos[1], mHalo);
        c.drawText("外出", departPos[0], departPos[1], markerLabel);
        c.drawText("帰宅", returnPos[0], returnPos[1], mHalo);
        c.drawText("帰宅", returnPos[0], returnPos[1], markerLabel);
        if (hasNow) {
            Paint nowLabel = fill(p.red);
            nowLabel.setTextSize(textSize * 0.85f);
            nowLabel.setFakeBoldText(true);
            nowLabel.setTextAlign(Paint.Align.CENTER);
            c.drawText("現在", nowPos[0], nowPos[1], mHalo);
            c.drawText("現在", nowPos[0], nowPos[1], nowLabel);
        }

        Paint vHalo = paint(p.halo, textSize * 0.30f);
        vHalo.setTextSize(textSize * 0.95f);
        vHalo.setFakeBoldText(true);
        vHalo.setTextAlign(Paint.Align.CENTER);
        vHalo.setStyle(Paint.Style.STROKE);
        for (int k = 0; k < valuePos.size(); k++) {
            c.drawText(valueText.get(k), valuePos.get(k)[0],
                    valuePos.get(k)[1], vHalo);
            c.drawText(valueText.get(k), valuePos.get(k)[0],
                    valuePos.get(k)[1], value);
        }

        // --- threshold label, last so nothing paints over it ---
        // Position chosen to avoid both rain bars and the temperature
        // line/labels: try every window, above and below the line.
        {
            String tText = "1mm/h＝長傘の目安";
            Paint threshLabel = fill(p.blue);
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
                        // placed labels (axis/markers/values) in the band
                        double[] band = {x + slot * s0, bandTop,
                                x + slot * (s0 + span), bandBottom};
                        for (double[] o : obstacles) {
                            if (WeatherLogic.boxOverlap(band, o) > 0) {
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
            Paint pill = fill(p.pill);
            float padX = textSize * 0.35f;
            float padY = textSize * 0.22f;
            c.drawRoundRect(cx - tw / 2f - padX, ty - textSize * 0.82f - padY,
                    cx + tw / 2f + padX, ty + padY,
                    textSize * 0.4f, textSize * 0.4f, pill);
            c.drawText(tText, cx, ty, threshLabel);
        }

        // --- baseline + hour labels ---
        Paint base = paint(p.baseline, Math.max(1.5f, h * 0.010f));
        c.drawLine(x, plotBottom, x + w, plotBottom, base);
        Paint text = fill(p.muted);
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
     * the neighbouring label. Scales exactly to maxWidth when needed
     * (no size floor: a floor left long labels like 折りたたみ傘＋
     * 朝ダウン1℃ wider than their column, touching each other). */
    private static void labelFit(Canvas c, String s, float cx, float baseline,
                                 float size, float maxWidth, int color,
                                 boolean bold) {
        Paint p = fill(color);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(bold);
        float measured = p.measureText(s);
        if (measured > maxWidth) {
            p.setTextSize(size * maxWidth / measured);
        }
        c.drawText(s, cx, baseline, p);
    }

    /** Common label size for a row of icon labels: the largest size
     * at which every label fits its column with a gap, so the row
     * reads at one size instead of each label shrinking alone. */
    private static float rowLabelSize(String[] texts, float size,
                                      float maxWidth) {
        Paint p = fill(NAVY);
        p.setTextSize(size);
        p.setFakeBoldText(true);
        float fitted = size;
        for (String s : texts) {
            float measured = p.measureText(s);
            if (measured > maxWidth) {
                fitted = Math.min(fitted, size * maxWidth / measured);
            }
        }
        return fitted;
    }

    /** Whole-widget bitmap: conclusion icons on top, graph below. */
    public static Bitmap renderWidget(WeatherLogic.Decision d,
                                      List<WeatherLogic.Hour> hours, String date,
                                      String dateLabel, int w, int h,
                                      int departHour, int returnFrom, int returnTo,
                                      WeatherData.Current current, float nowHour) {
        return renderWidget(d, hours, date, dateLabel, w, h, departHour,
                returnFrom, returnTo, current, nowHour, false);
    }

    /** darkWidget=true is the home-screen widget (dark charcoal);
     * false keeps the in-app card exactly as before. */
    public static Bitmap renderWidget(WeatherLogic.Decision d,
                                      List<WeatherLogic.Hour> hours, String date,
                                      String dateLabel, int w, int h,
                                      int departHour, int returnFrom, int returnTo,
                                      WeatherData.Current current, float nowHour,
                                      boolean darkWidget) {
        Palette p = darkWidget ? DARK_PALETTE : LIGHT_PALETTE;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float pad = Math.min(w, h) * 0.055f;
        float headH = h * 0.075f;
        Paint head = fill(p.muted);
        head.setTextSize(headH * 0.62f);
        head.setFakeBoldText(true);
        c.drawText(dateLabel, pad, pad + headH * 0.75f, head);
        // Two icon groups: 通勤 (commute judgment) and 今・近所 (right now).
        float groupTitleH = h * 0.062f;
        float iconTop = pad + headH + groupTitleH;
        float iconH = h * 0.240f;
        boolean two = d.clothingDiffers();
        // Tomorrow display (nowHour < 0) has no "now" group: the
        // right side shows tomorrow's rain instead, at the same
        // split as the normal two-group layout so the commute icons
        // keep their usual size instead of stretching full width.
        boolean hasNow = current != null && !Double.isNaN(current.apparent)
                && nowHour >= 0;
        float availW = w - pad * 2;
        float commuteW = availW * (two ? 0.58f : 0.52f);
        float groupInset = w * 0.018f;
        float nowW = availW - commuteW;

        // group titles
        Paint gt = fill(p.muted);
        gt.setTextSize(groupTitleH * 0.78f);
        gt.setFakeBoldText(true);
        gt.setTextAlign(Paint.Align.CENTER);
        c.drawText("通勤", pad + commuteW / 2f, pad + headH + groupTitleH * 0.85f, gt);
        if (hasNow) {
            Paint gtNow = fill(current.raining() || current.snowing() ? p.blue : p.muted);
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
        } else {
            c.drawText(nowHour < 0 ? "明日の雨" : "雨の見通し",
                    pad + commuteW + nowW / 2f,
                    pad + headH + groupTitleH * 0.85f, gt);
        }
        // divider (same position in both layouts)
        Paint div = paint(p.divider, Math.max(1.5f, h * 0.006f));
        c.drawLine(pad + commuteW, pad + headH + groupTitleH * 0.2f,
                pad + commuteW, iconTop + iconH + h * 0.075f, div);

        float labelY = iconTop + iconH + h * 0.062f;
        float labelSize = h * 0.062f;
        // commute group: umbrella + clothing (morning/evening when different)
        int commuteCols = two ? 3 : 2;
        float colW = (commuteW - groupInset * 2) / commuteCols;
        float cx0 = pad + groupInset;
        String[] commuteLabels = two
                ? new String[]{WeatherLogic.UMBRELLA_NAMES[d.umbrella],
                        "朝" + WeatherLogic.CLOTHING_NAMES[d.morningClothing]
                                + Math.round(d.morningApparent) + "℃",
                        "夜" + WeatherLogic.CLOTHING_NAMES[d.eveningClothing]
                                + Math.round(d.eveningApparent) + "℃"}
                : new String[]{WeatherLogic.UMBRELLA_NAMES[d.umbrella],
                        WeatherLogic.CLOTHING_NAMES[d.morningClothing]
                                + Math.round(d.morningApparent) + "℃"};
        float commuteLabelSize = rowLabelSize(commuteLabels, labelSize,
                colW * 0.92f);
        umbrella(c, cx0, iconTop, colW, iconH, d.umbrella, p);
        labelFit(c, commuteLabels[0], cx0 + colW / 2f,
                labelY, commuteLabelSize, colW * 0.92f, p.text, true);
        clothing(c, cx0 + colW, iconTop, colW, iconH, d.morningClothing, p);
        labelFit(c, commuteLabels[1],
                cx0 + colW * 1.5f, labelY, commuteLabelSize, colW * 0.92f,
                p.text, true);
        if (two) {
            clothing(c, cx0 + colW * 2, iconTop, colW, iconH, d.eveningClothing, p);
            labelFit(c, commuteLabels[2],
                    cx0 + colW * 2.5f, labelY, commuteLabelSize, colW * 0.92f,
                    p.text, true);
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
            String[] nowLabels = {WeatherLogic.UMBRELLA_NAMES[nowUmb],
                    WeatherLogic.CLOTHING_NAMES[nowCloth]
                            + Math.round(current.apparent) + "℃"};
            float nowLabelSize = rowLabelSize(nowLabels, labelSize,
                    nColW * 0.92f);
            umbrella(c, nx, iconTop, nColW, iconH, nowUmb, p);
            labelFit(c, nowLabels[0], nx + nColW / 2f,
                    labelY, nowLabelSize, nColW * 0.92f, p.text, true);
            clothing(c, nx + nColW, iconTop, nColW, iconH, nowCloth, p);
            labelFit(c, nowLabels[1],
                    nx + nColW * 1.5f, labelY, nowLabelSize, nColW * 0.92f,
                    p.text, true);
        } else {
            // Tomorrow (or current conditions unavailable): rain
            // outlook for the target day in the right group area,
            // from the existing decision/hourly data only.
            float rcx = pad + commuteW + nowW / 2f;
            float rMaxW = nowW * 0.92f;
            float lineY = iconTop + iconH * 0.30f;
            float step = iconH * 0.245f;
            boolean dayRain = d.dayRainStartHour >= 0;
            labelFit(c, dayRain
                            ? "雨は最大 " + fmt1(d.dayMaxPrecip) + "mm/h"
                            : "雨の予報なし",
                    rcx, lineY, h * 0.066f, rMaxW,
                    dayRain ? p.blue : p.text, true);
            String rainHours = WeatherLogic.rainHoursText(
                    hours, date, departHour, returnTo);
            if (!rainHours.isEmpty()) {
                labelFit(c, rainHours, rcx, lineY + step,
                        h * 0.058f, rMaxW, p.text, true);
            }
            labelFit(c, d.rainStartHour >= 0
                            ? "外出・帰宅の前後に雨"
                            : dayRain ? "外出・帰宅の前後は雨なし"
                            : "傘なしで大丈夫",
                    rcx, lineY + step * 2, h * 0.052f, rMaxW, p.muted, true);
            double lo = Double.POSITIVE_INFINITY;
            double hi = Double.NEGATIVE_INFINITY;
            for (WeatherLogic.Hour hr : hours) {
                if (hr.date.equals(date) && hr.hour >= departHour
                        && hr.hour <= returnTo) {
                    lo = Math.min(lo, hr.apparent);
                    hi = Math.max(hi, hr.apparent);
                }
            }
            if (lo != Double.POSITIVE_INFINITY) {
                labelFit(c, "体感 " + Math.round(lo) + "〜"
                                + Math.round(hi) + "℃",
                        rcx, lineY + step * 3, h * 0.052f, rMaxW,
                        p.orange, true);
            }
        }
        float graphY = iconTop + iconH + h * 0.095f;
        graph(c, pad, graphY, w - pad * 2, h - graphY - pad * 0.6f, hours, date,
                departHour, returnFrom, returnTo, nowHour, p);
        return bmp;
    }

    public static String fmt1(double v) {
        return String.format(Locale.JAPAN, "%.1f", v);
    }
}
