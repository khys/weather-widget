package io.github.khys.weatherwidget;

/** Preview-only stand-in carrying just the Current value class Draw
 * uses, so the preview harness does not need the real WeatherData
 * (Context/SharedPreferences/JSON). Keep in sync with the real
 * WeatherData.Current if its fields or code ranges change. */
public final class WeatherData {
    private WeatherData() {}

    public static final class Current {
        public final String time;
        public final double apparent;
        public final double precip;
        public final int weatherCode;
        public final int intervalSec;

        public Current(String time, double apparent, double precip,
                       int weatherCode, int intervalSec) {
            this.time = time;
            this.apparent = apparent;
            this.precip = precip;
            this.weatherCode = weatherCode;
            this.intervalSec = intervalSec;
        }

        public double precipPerHour() {
            return intervalSec > 0 ? precip * 3600.0 / intervalSec : precip;
        }

        public boolean raining() {
            return (weatherCode >= 51 && weatherCode <= 67)
                    || (weatherCode >= 80 && weatherCode <= 82)
                    || weatherCode >= 95;
        }

        public boolean snowing() {
            return (weatherCode >= 71 && weatherCode <= 77)
                    || weatherCode == 85 || weatherCode == 86;
        }
    }
}
