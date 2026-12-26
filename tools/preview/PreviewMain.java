import io.github.khys.weatherwidget.Draw;
import io.github.khys.weatherwidget.WeatherData;
import io.github.khys.weatherwidget.WeatherLogic;

import android.graphics.Bitmap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/** Renders worst-case widget previews to PNG with the real Draw code
 * on desktop stubs (tools/preview/stubs). Run via tools/make-previews.sh.
 * Patterns target the label collisions seen on device: axis-end labels
 * vs now/departure markers, return marker vs temperature values, and
 * the three-column icon labels. */
public class PreviewMain {
    static final int W = 1080;
    static final int H = 720;
    static final String DATE = "2026-12-23";

    /** apparent[24], precip[24], prob[24] by hour. */
    static List<WeatherLogic.Hour> hours(double[] apparent, double[] precip,
                                         double[] prob) {
        List<WeatherLogic.Hour> out = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            out.add(new WeatherLogic.Hour(DATE, h, apparent[h], precip[h],
                    prob[h], 10));
        }
        return out;
    }

    static double[] curve(double... pts) {
        // pts: hour,value pairs, linearly interpolated, clamped at ends.
        double[] out = new double[24];
        for (int h = 0; h < 24; h++) {
            double v = pts[pts.length - 1];
            if (h <= pts[0]) {
                v = pts[1];
            } else {
                for (int i = 0; i + 3 < pts.length; i += 2) {
                    if (h >= pts[i] && h <= pts[i + 2]) {
                        double t = (h - pts[i]) / (pts[i + 2] - pts[i]);
                        v = pts[i + 1] + t * (pts[i + 3] - pts[i + 1]);
                        break;
                    }
                }
            }
            out[h] = v;
        }
        return out;
    }

    static void render(String name, List<WeatherLogic.Hour> hours,
                       String dateLabel, WeatherData.Current current,
                       float nowHour, File dir) throws Exception {
        WeatherLogic.Decision d = WeatherLogic.decide(hours, DATE,
                WeatherLogic.DEPART_HOUR, WeatherLogic.RETURN_FROM,
                WeatherLogic.RETURN_TO);
        Bitmap bmp = Draw.renderWidget(d, hours, DATE, dateLabel, W, H,
                WeatherLogic.DEPART_HOUR, WeatherLogic.RETURN_FROM,
                WeatherLogic.RETURN_TO, current, nowHour, true);
        BufferedImage img = new BufferedImage(W, H,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x19, 0x1C, 0x22));
        g.fillRect(0, 0, W, H);
        g.drawImage(bmp.toBufferedImage(), 0, 0, null);
        g.dispose();
        File out = new File(dir, name);
        ImageIO.write(img, "png", out);
        System.out.println(out.getPath() + " umbrella=" + d.umbrella
                + " morning=" + d.morningClothing
                + " evening=" + d.eveningClothing);
    }

    public static void main(String[] args) throws Exception {
        File dir = new File(args.length > 0 ? args[0] : "preview");
        dir.mkdirs();
        double[] zero = new double[24];

        // 1. Now == departure, two clothing stages, folding umbrella
        //    (probability-driven, no rain bars), winter window -5..15.
        double[] prob1 = new double[24];
        for (int h = 6; h <= 10; h++) prob1[h] = 90;
        render("widget-1-departure.png",
                hours(curve(6, 0, 8, 1, 12, 6, 15, 10, 18, 8, 21, 7),
                        zero, prob1),
                "今日 12/23(水)・東京都心付近",
                new WeatherData.Current("08:00", 1, 0, 0, 900),
                8.0f, dir);

        // 2. Now == return time, long umbrella, rain bars crossing the
        //    1mm/h label band around the return marker.
        double[] precip2 = new double[24];
        precip2[7] = 0.4; precip2[8] = 1.4; precip2[9] = 0.8;
        precip2[17] = 0.6; precip2[18] = 1.2; precip2[19] = 2.5;
        precip2[20] = 1.8; precip2[21] = 0.9;
        render("widget-2-return-rain.png",
                hours(curve(6, 2, 8, 3, 12, 7, 15, 9, 18, 8, 21, 7),
                        precip2, zero),
                "今日 12/23(水)・東京都心付近",
                new WeatherData.Current("19:00", 8, 0.6, 61, 900),
                19.0f, dir);

        // 3. Summer: 15..35 window, short sleeves, rain over the
        //    5mm/h axis top (clipped bar).
        double[] precip3 = new double[24];
        precip3[8] = 2.0; precip3[11] = 4.0; precip3[12] = 7.5;
        precip3[13] = 3.0; precip3[19] = 0.5;
        render("widget-3-summer.png",
                hours(curve(6, 20, 8, 22, 12, 30, 15, 32, 18, 29, 21, 27),
                        precip3, zero),
                "今日 8/1(土)・東京都心付近",
                new WeatherData.Current("12:30", 31, 1.9, 61, 900),
                12.5f, dir);

        // 4. Tomorrow display: no now line, no now group.
        double[] precip4 = new double[24];
        precip4[8] = 0.3; precip4[20] = 0.2;
        render("widget-4-tomorrow.png",
                hours(curve(6, 4, 8, 5, 12, 11, 15, 13, 18, 10, 21, 9),
                        precip4, zero),
                "明日 12/24(木)・東京都心付近",
                null, -1f, dir);
    }
}
