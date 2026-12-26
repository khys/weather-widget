package android.graphics;

/** Minimal desktop stand-in for android.graphics.DashPathEffect. */
public class DashPathEffect {
    final float[] intervals;
    final float phase;

    public DashPathEffect(float[] intervals, float phase) {
        this.intervals = intervals;
        this.phase = phase;
    }
}
