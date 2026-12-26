package io.github.khys.weatherwidget;

import java.util.List;

/** Pure decision logic (no Android deps, JVM-testable).
 *
 * Umbrella: judged on rainfall amount and gusts within one hour of
 * departure time and of the return window — midday rain does not
 * count, since the user is usually indoors then. Not on
 * precipitation probability alone (it can be 100% with 0.0mm/h).
 * Clothing: judged on apparent temperature at departure (08:00) and
 * the coldest of the return window (19:00-21:00), never on the day's
 * high/low.
 */
public final class WeatherLogic {
    public static final int UMBRELLA_NONE = 0;
    public static final int UMBRELLA_FOLDING = 1;
    public static final int UMBRELLA_LONG = 2;

    public static final String[] UMBRELLA_NAMES = {"傘なし", "折りたたみ傘", "長傘"};
    public static final String[] CLOTHING_NAMES =
            {"ダウン", "コート", "ジャケット", "セーター", "長袖", "半袖"};

    public static final int DEPART_HOUR = 8;
    public static final int RETURN_FROM = 19;
    public static final int RETURN_TO = 21;

    private WeatherLogic() {}

    public static final class Hour {
        public final String date; // yyyy-MM-dd (Asia/Tokyo)
        public final int hour;
        public final double apparent; // 体感温度 °C
        public final double precip;   // mm/h
        public final double prob;     // %
        public final double gust;     // km/h

        public Hour(String date, int hour, double apparent, double precip,
                    double prob, double gust) {
            this.date = date;
            this.hour = hour;
            this.apparent = apparent;
            this.precip = precip;
            this.prob = prob;
            this.gust = gust;
        }
    }

    /** Umbrella for a short outing right now: current rain plus the
     * next couple of hours. Same thresholds as the commute judgment. */
    public static int nowUmbrella(boolean rainingNow, double precipPerHourNow,
                                  List<Hour> nextHours) {
        double maxPrecip = precipPerHourNow;
        double maxGustWhenRain = 0;
        double maxProb = 0;
        for (Hour hr : nextHours) {
            maxPrecip = Math.max(maxPrecip, hr.precip);
            maxProb = Math.max(maxProb, hr.prob);
            if (hr.precip >= 0.1) {
                maxGustWhenRain = Math.max(maxGustWhenRain, hr.gust);
            }
        }
        if (maxPrecip >= 1.0 || (maxPrecip >= 0.1 && maxGustWhenRain >= 30)) {
            return UMBRELLA_LONG;
        }
        if (rainingNow || maxPrecip >= 0.1 || maxProb >= 80) {
            return UMBRELLA_FOLDING;
        }
        return UMBRELLA_NONE;
    }

    public static final class Decision {
        public int umbrella = UMBRELLA_NONE;
        public double maxPrecip;
        public double maxProb;
        public double maxGustWhenRain;
        public int rainStartHour = -1; // first judged hour with precip >= 0.1
        public int rainEndHour = -1;   // last such hour
        // Whole outing window, for information only (not judged):
        public double dayMaxPrecip;
        public int dayRainStartHour = -1;
        public int dayRainEndHour = -1;
        public double morningApparent = Double.NaN;
        public double eveningApparent = Double.NaN;
        public int morningClothing;
        public int eveningClothing;

        public boolean clothingDiffers() {
            return morningClothing != eveningClothing;
        }
    }

    // --- Graph scales (fixed so bar/line heights are comparable
    // across days at a glance) ---

    /** Rainfall axis top, fixed at 5mm/h. Heavier rain clips at the
     * top of the plot; the numeric max label still shows the value. */
    public static double precipTop() {
        return 5.0;
    }

    /** Bar height as a fraction of the plot, clipped to the axis. */
    public static double precipBarFraction(double precip) {
        return Math.max(0, Math.min(precip, precipTop())) / precipTop();
    }

    /** Apparent-temperature axis window {lo, hi}: 20°C wide, aligned
     * to 5°C steps, containing [min, max] and roughly centred on it.
     * Widens by 5°C steps only when the range cannot fit (range over
     * 20°C, or exactly 20°C but not 5-aligned). */
    public static double[] tempWindow(double min, double max) {
        if (max < min) { double t = min; min = max; max = t; }
        for (double width = 20; ; width += 5) {
            double loMin = Math.ceil((max - width) / 5) * 5;
            double loMax = Math.floor(min / 5) * 5;
            if (loMin <= loMax) {
                double ideal = (min + max - width) / 2;
                double lo = Math.round(ideal / 5) * 5;
                lo = Math.max(loMin, Math.min(loMax, lo));
                return new double[]{lo, lo + width};
            }
        }
    }

    // --- Graph label placement (collision avoidance) ---
    // Boxes are {left, top, right, bottom} in plot coordinates.

    /** Overlap area of two boxes, 0 when they do not overlap. */
    public static double boxOverlap(double[] a, double[] b) {
        double w = Math.min(a[2], b[2]) - Math.max(a[0], b[0]);
        double h = Math.min(a[3], b[3]) - Math.max(a[1], b[1]);
        return (w > 0 && h > 0) ? w * h : 0;
    }

    /** Index of the candidate box with the least total overlap against
     * the obstacle boxes; ties (and near-ties) break toward the lower
     * preference penalty, so callers list candidates best-first with
     * small penalties for less-preferred spots. Overlap dominates:
     * any real overlap outweighs any sane penalty. */
    public static int chooseLabel(double[][] candidates,
                                  double[][] obstacles,
                                  double[] penalties) {
        int best = 0;
        double bestScore = Double.MAX_VALUE;
        for (int i = 0; i < candidates.length; i++) {
            double score = penalties[i];
            for (double[] o : obstacles) {
                score += boxOverlap(candidates[i], o) * 1000;
            }
            if (score < bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    /** Clothing stage 0..5 from apparent temperature. */
    public static int clothingStage(double apparent) {
        if (apparent < 5) return 0;   // ダウン
        if (apparent < 10) return 1;  // コート
        if (apparent < 15) return 2;  // ジャケット
        if (apparent < 20) return 3;  // セーター
        if (apparent < 25) return 4;  // 長袖
        return 5;                     // 半袖
    }

    public static Decision decide(List<Hour> hours, String date) {
        return decide(hours, date, DEPART_HOUR, RETURN_FROM, RETURN_TO);
    }

    /** Decide for one date with a configurable departure hour and return
     * window. Returns null if that date has no data. */
    public static Decision decide(List<Hour> hours, String date,
                                  int departHour, int returnFrom, int returnTo) {
        Decision d = new Decision();
        boolean any = false;
        double eveningMin = Double.POSITIVE_INFINITY;
        for (Hour h : hours) {
            if (!h.date.equals(date)) continue;
            any = true;
            if (h.hour == departHour) d.morningApparent = h.apparent;
            if (h.hour >= returnFrom && h.hour <= returnTo) {
                eveningMin = Math.min(eveningMin, h.apparent);
            }
            // Information: rain anywhere between departure and return.
            if (h.hour >= departHour && h.hour <= returnTo) {
                d.dayMaxPrecip = Math.max(d.dayMaxPrecip, h.precip);
                if (h.precip >= 0.1) {
                    if (d.dayRainStartHour < 0) d.dayRainStartHour = h.hour;
                    d.dayRainEndHour = h.hour;
                }
            }
            // Umbrella judgment: within one hour of departure and of
            // the return window (forecast timing can shift a little).
            if ((h.hour >= departHour - 1 && h.hour <= departHour + 1)
                    || (h.hour >= returnFrom - 1 && h.hour <= returnTo + 1)) {
                d.maxPrecip = Math.max(d.maxPrecip, h.precip);
                d.maxProb = Math.max(d.maxProb, h.prob);
                if (h.precip >= 0.1) {
                    if (d.rainStartHour < 0) d.rainStartHour = h.hour;
                    d.rainEndHour = h.hour;
                    d.maxGustWhenRain = Math.max(d.maxGustWhenRain, h.gust);
                }
            }
        }
        if (!any || Double.isNaN(d.morningApparent)
                || eveningMin == Double.POSITIVE_INFINITY) {
            return null;
        }
        d.eveningApparent = eveningMin;
        d.morningClothing = clothingStage(d.morningApparent);
        d.eveningClothing = clothingStage(d.eveningApparent);

        if (d.maxPrecip >= 1.0
                || (d.maxPrecip >= 0.1 && d.maxGustWhenRain >= 30)) {
            d.umbrella = UMBRELLA_LONG;
        } else if (d.maxPrecip >= 0.1
                || (d.maxPrecip > 0 && d.maxProb >= 60)
                || d.maxProb >= 80) {
            // Probability alone only nudges to a folding umbrella when it
            // is very high; amount stays the primary signal.
            d.umbrella = UMBRELLA_FOLDING;
        } else {
            d.umbrella = UMBRELLA_NONE;
        }
        return d;
    }

    /** Rainy hours (precip >= 0.1mm/h) in [fromHour, toHour] as
     * compact ranges, e.g. "8時、20時ごろ" or "17〜21時ごろ".
     * Empty string when no rain in the window. Display only; the
     * umbrella judgment itself stays in decide(). */
    public static String rainHoursText(List<Hour> hours, String date,
                                       int fromHour, int toHour) {
        StringBuilder sb = new StringBuilder();
        int start = -1, prev = -1, ranges = 0;
        for (int hr = fromHour; hr <= toHour + 1; hr++) {
            boolean rainy = false;
            if (hr <= toHour) {
                for (Hour h : hours) {
                    if (h.date.equals(date) && h.hour == hr) {
                        rainy = h.precip >= 0.1;
                        break;
                    }
                }
            }
            if (rainy && start < 0) {
                start = hr;
            } else if (!rainy && start >= 0) {
                if (ranges == 3) {
                    sb.append("など");
                    return sb.toString();
                }
                if (ranges > 0) sb.append("、");
                sb.append(start).append("時");
                if (prev > start) sb.append("〜").append(prev).append("時");
                ranges++;
                start = -1;
            }
            if (rainy) prev = hr;
        }
        if (ranges == 0) return "";
        return sb.append("ごろ").toString();
    }

    /** One-line human summary, e.g. for the morning notification. */
    public static String summary(Decision d) {
        StringBuilder sb = new StringBuilder();
        sb.append(UMBRELLA_NAMES[d.umbrella]);
        if (d.rainStartHour >= 0) {
            sb.append("（雨 ").append(d.rainStartHour).append("時");
            if (d.rainEndHour > d.rainStartHour) {
                sb.append("〜").append(d.rainEndHour).append("時");
            }
            sb.append("ごろ、最大 ").append(String.format("%.1f", d.maxPrecip))
              .append("mm/h）");
        } else if (d.dayRainStartHour >= 0) {
            sb.append("（外出・帰宅の前後は雨なし、昼間は雨）");
        }
        sb.append("・服装は").append(CLOTHING_NAMES[d.morningClothing]);
        if (d.clothingDiffers()) {
            sb.append("、夜は").append(CLOTHING_NAMES[d.eveningClothing]);
        }
        return sb.toString();
    }
}
