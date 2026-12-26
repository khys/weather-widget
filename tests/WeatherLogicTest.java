import io.github.khys.weatherwidget.WeatherLogic;
import io.github.khys.weatherwidget.WeatherLogic.Decision;
import io.github.khys.weatherwidget.WeatherLogic.Hour;

import java.util.ArrayList;
import java.util.List;

public class WeatherLogicTest {
    static int passed = 0, failed = 0;

    static void check(String name, boolean ok) {
        if (ok) { passed++; } else { failed++; System.out.println("FAIL: " + name); }
    }

    /** Build a full day; precip/prob/gust apply to rainHour only. */
    static List<Hour> day(double morningApp, double eveningApp,
                          int rainHour, double precip, double prob, double gust) {
        List<Hour> hs = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            double app = (h >= 19) ? eveningApp : morningApp;
            boolean rain = h == rainHour;
            hs.add(new Hour("2026-12-14", h, app,
                    rain ? precip : 0, rain ? prob : 0, rain ? gust : 5));
        }
        return hs;
    }

    public static void main(String[] args) {
        // Clothing stages at boundaries
        check("4.9 down", WeatherLogic.clothingStage(4.9) == 0);
        check("5 coat", WeatherLogic.clothingStage(5) == 1);
        check("10 jacket", WeatherLogic.clothingStage(10) == 2);
        check("15 sweater", WeatherLogic.clothingStage(15) == 3);
        check("20 long sleeve", WeatherLogic.clothingStage(20) == 4);
        check("25 short sleeve", WeatherLogic.clothingStage(25) == 5);

        // Umbrella: heavy rain at departure -> long
        Decision d = WeatherLogic.decide(day(8, 6, 8, 2.5, 90, 10), "2026-12-14");
        check("heavy at depart -> long", d.umbrella == WeatherLogic.UMBRELLA_LONG);
        check("rain hour recorded", d.rainStartHour == 8 && d.rainEndHour == 8);

        // Heavy rain only at midday -> none (indoors then)
        d = WeatherLogic.decide(day(8, 6, 12, 3.6, 90, 10), "2026-12-14");
        check("midday heavy ignored", d.umbrella == WeatherLogic.UMBRELLA_NONE);
        check("midday rain kept as info",
                d.dayRainStartHour == 12 && d.dayMaxPrecip == 3.6);

        // Light rain at departure -> folding
        d = WeatherLogic.decide(day(8, 6, 8, 0.3, 60, 10), "2026-12-14");
        check("light -> folding", d.umbrella == WeatherLogic.UMBRELLA_FOLDING);

        // Light rain + strong gust at return -> long
        d = WeatherLogic.decide(day(8, 6, 20, 0.3, 60, 35), "2026-12-14");
        check("light+gust -> long", d.umbrella == WeatherLogic.UMBRELLA_LONG);

        // Dry, low probability -> none
        d = WeatherLogic.decide(day(8, 6, 9, 0, 20, 10), "2026-12-14");
        check("dry -> none", d.umbrella == WeatherLogic.UMBRELLA_NONE);

        // Probability 100% but 0.0mm: not long; folding as insurance
        d = WeatherLogic.decide(day(8, 6, 8, 0, 100, 10), "2026-12-14");
        check("prob100/0mm -> folding not long",
                d.umbrella == WeatherLogic.UMBRELLA_FOLDING);

        // Rain only outside the window (03:00) -> none
        d = WeatherLogic.decide(day(8, 6, 3, 5.0, 100, 10), "2026-12-14");
        check("night rain ignored", d.umbrella == WeatherLogic.UMBRELLA_NONE);

        // Rain one hour after departure counts (timing margin)
        d = WeatherLogic.decide(day(8, 6, 9, 0.5, 96, 10), "2026-12-14");
        check("depart+1 rain -> folding",
                d.umbrella == WeatherLogic.UMBRELLA_FOLDING);
        // Rain one hour before return window counts
        d = WeatherLogic.decide(day(8, 6, 18, 1.5, 90, 10), "2026-12-14");
        check("return-1 heavy -> long",
                d.umbrella == WeatherLogic.UMBRELLA_LONG);
        // Rain two hours after departure does not count
        d = WeatherLogic.decide(day(8, 6, 10, 2.0, 90, 10), "2026-12-14");
        check("depart+2 ignored", d.umbrella == WeatherLogic.UMBRELLA_NONE);

        // Rain at return time counts
        d = WeatherLogic.decide(day(8, 6, 20, 1.2, 80, 10), "2026-12-14");
        check("return rain -> long", d.umbrella == WeatherLogic.UMBRELLA_LONG);

        // Clothing: morning vs evening differ
        d = WeatherLogic.decide(day(16, 7, 9, 0, 0, 5), "2026-12-14");
        check("morning sweater", d.morningClothing == 3);
        check("evening coat", d.eveningClothing == 1);
        check("clothing differs", d.clothingDiffers());

        // Same stage morning/evening
        d = WeatherLogic.decide(day(8, 9, 9, 0, 0, 5), "2026-12-14");
        check("same clothing", !d.clothingDiffers());

        // Missing date -> null
        check("missing date null",
                WeatherLogic.decide(day(8, 6, 9, 0, 0, 5), "2026-12-15") == null);

        // Custom window: depart 10, return 17-18. Rain at 08 ignored,
        // rain at 17 counts; clothing from 10:00 / 17-18:00.
        List<Hour> custom = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            double app = h == 10 ? 22 : (h >= 17 && h <= 18) ? 12 : 8;
            double precip = h == 8 ? 5.0 : h == 17 ? 0.4 : 0;
            custom.add(new Hour("2026-12-14", h, app, precip, 90, 5));
        }
        d = WeatherLogic.decide(custom, "2026-12-14", 10, 17, 18);
        check("custom window umbrella folding",
                d.umbrella == WeatherLogic.UMBRELLA_FOLDING);
        check("custom morning long sleeve", d.morningClothing == 4);
        check("custom evening jacket", d.eveningClothing == 2);

        // Now umbrella: current rain + next hours.
        List<Hour> dry = new ArrayList<>();
        dry.add(new Hour("2026-12-13", 16, 7, 0, 10, 5));
        dry.add(new Hour("2026-12-13", 17, 7, 0, 10, 5));
        check("now dry none",
                WeatherLogic.nowUmbrella(false, 0, dry)
                        == WeatherLogic.UMBRELLA_NONE);
        check("now drizzle folding",
                WeatherLogic.nowUmbrella(true, 0.2, dry)
                        == WeatherLogic.UMBRELLA_FOLDING);
        List<Hour> heavySoon = new ArrayList<>();
        heavySoon.add(new Hour("2026-12-13", 17, 7, 2.0, 90, 5));
        check("now heavy soon long",
                WeatherLogic.nowUmbrella(false, 0, heavySoon)
                        == WeatherLogic.UMBRELLA_LONG);
        check("now heavy current long",
                WeatherLogic.nowUmbrella(true, 1.5, dry)
                        == WeatherLogic.UMBRELLA_LONG);

        // Graph scales: rainfall axis fixed at 5mm/h, bars clip.
        check("precipTop fixed 5", WeatherLogic.precipTop() == 5.0);
        check("bar 1mm = 20%",
                WeatherLogic.precipBarFraction(1.0) == 0.2);
        check("bar 2.5mm = 50%",
                WeatherLogic.precipBarFraction(2.5) == 0.5);
        check("bar over axis clips",
                WeatherLogic.precipBarFraction(12.0) == 1.0);
        check("bar negative clamps",
                WeatherLogic.precipBarFraction(-1.0) == 0.0);

        // Temperature window: 20°C wide, 5-aligned, contains range.
        double[] win = WeatherLogic.tempWindow(3, 12);
        check("window winter 20 wide",
                win[1] - win[0] == 20 && win[0] <= 3 && win[1] >= 12
                        && win[0] % 5 == 0);
        win = WeatherLogic.tempWindow(-3, 8);
        check("window below zero", win[0] == -5 && win[1] == 15);
        win = WeatherLogic.tempWindow(16, 33);
        check("window summer", win[0] == 15 && win[1] == 35);
        win = WeatherLogic.tempWindow(5, 15);
        check("window exact fit", win[0] == 0 && win[1] == 20);
        win = WeatherLogic.tempWindow(15, 15);
        check("window flat day centred", win[0] == 5 && win[1] == 25);
        // Range over 20°C widens by 5°C steps.
        win = WeatherLogic.tempWindow(2, 24);
        check("window widened 25",
                win[1] - win[0] == 25 && win[0] <= 2 && win[1] >= 24);
        win = WeatherLogic.tempWindow(-8, 24);
        check("window widened 35",
                win[1] - win[0] == 35 && win[0] <= -8 && win[1] >= 24);
        // Exactly 20°C but not 5-aligned cannot fit a 20 window.
        win = WeatherLogic.tempWindow(14, 34);
        check("window unaligned 20 widens",
                win[1] - win[0] == 25 && win[0] <= 14 && win[1] >= 34);

        // Label placement: overlap area and candidate choice.
        check("overlap none", WeatherLogic.boxOverlap(
                new double[]{0, 0, 10, 10}, new double[]{10, 0, 20, 10}) == 0);
        check("overlap partial", WeatherLogic.boxOverlap(
                new double[]{0, 0, 10, 10}, new double[]{5, 5, 15, 15}) == 25);
        // Preferred spot blocked by the axis label -> next row wins.
        double[][] cand = {{0, 0, 20, 10}, {0, 12, 20, 22}, {30, 0, 50, 10}};
        double[][] obs = {{0, 0, 15, 10}};
        check("choose avoids obstacle", WeatherLogic.chooseLabel(cand, obs,
                new double[]{0, 4, 1.3}) == 2);
        // Worst case: now == departure, both marker labels and the
        // axis label crowd the top-left; sequential placement must
        // end with no overlaps.
        java.util.List<double[]> placed = new java.util.ArrayList<>();
        placed.add(new double[]{0, 0, 18, 10}); // axis 15℃
        for (int label = 0; label < 3; label++) {
            double[][] cs = new double[6][];
            double[] pen = new double[6];
            int k = 0;
            for (int row = 0; row < 3; row++) {
                for (int off = 0; off < 2; off++) {
                    cs[k] = new double[]{10 + off * 22, row * 12,
                            30 + off * 22, row * 12 + 10};
                    pen[k] = row * 4 + off * 1.3;
                    k++;
                }
            }
            int best = WeatherLogic.chooseLabel(cs,
                    placed.toArray(new double[0][]), pen);
            for (double[] o : placed) {
                check("crowded labels no overlap",
                        WeatherLogic.boxOverlap(cs[best], o) == 0);
            }
            placed.add(cs[best]);
        }
        // Temperature value at the return marker: above collides with
        // the 帰宅 label, shifted candidate is chosen.
        double[][] vcand = {{80, 0, 100, 10}, {102, 0, 122, 10},
                {80, 30, 100, 40}};
        check("value shifts off marker", WeatherLogic.chooseLabel(vcand,
                new double[][]{{78, 0, 102, 10}},
                new double[]{0, 1, 2}) == 1);

        // Tomorrow rain-hours text: discrete hours, ranges, none.
        List<Hour> rh = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            double p = (h == 8 || h == 20) ? 0.3 : 0;
            rh.add(new Hour("2026-12-24", h, 5, p, 0, 5));
        }
        check("rain hours discrete",
                WeatherLogic.rainHoursText(rh, "2026-12-24", 8, 21)
                        .equals("8時、20時ごろ"));
        List<Hour> rh2 = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            double p = (h >= 17 && h <= 21) ? 1.0 : 0;
            rh2.add(new Hour("2026-12-24", h, 5, p, 0, 5));
        }
        check("rain hours range",
                WeatherLogic.rainHoursText(rh2, "2026-12-24", 8, 21)
                        .equals("17時〜21時ごろ"));
        check("rain hours none",
                WeatherLogic.rainHoursText(day(8, 6, -1, 0, 0, 5),
                        "2026-12-14", 8, 21).isEmpty());
        check("rain hours outside window ignored",
                WeatherLogic.rainHoursText(rh, "2026-12-24", 9, 19)
                        .isEmpty());

        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
