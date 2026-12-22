package io.github.khys.weatherwidget;

import android.app.Application;

/** Installs crash recording. A recorded crash is sent automatically
 * on the next launch (kind=crash); if that fails it stays pending
 * for resend from the 診断 card. Manual reports are only sent when
 * the user taps the report button. */
public class WeatherApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler previous =
                Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            ReportLog.recordCrash(this, thread, error);
            if (previous != null) previous.uncaughtException(thread, error);
        });
        ReportLog.log(this, "app start");
        if (ReportDispatch.hasUnsentCrash(this, ReportLog.hasCrash(this))) {
            String body = ReportLog.buildReport(this);
            ReportDispatch.send(this, "crash", body, (ok, message) -> {
                if (ok) ReportLog.clearCrash(this);
                ReportLog.log(this, "crash report send "
                        + (ok ? "ok" : "failed: " + message));
            });
        }
    }
}
