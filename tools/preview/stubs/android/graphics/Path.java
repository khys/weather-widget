package android.graphics;

import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;

/** Minimal desktop stand-in for android.graphics.Path. Preview only. */
public class Path {
    final Path2D.Float path = new Path2D.Float();

    public void moveTo(float x, float y) { path.moveTo(x, y); }
    public void lineTo(float x, float y) { path.lineTo(x, y); }
    public void quadTo(float x1, float y1, float x2, float y2) {
        path.quadTo(x1, y1, x2, y2);
    }
    public void close() { path.closePath(); }

    public void arcTo(RectF oval, float startAngle, float sweepAngle,
                      boolean forceMoveTo) {
        // Android: 0deg at 3 o'clock, positive sweep clockwise (y down).
        // Arc2D: 0deg at 3 o'clock, positive extent counter-clockwise in
        // math orientation, which is clockwise on screen with y down
        // only if negated; negate both to match Android's visual sweep.
        Arc2D.Float arc = new Arc2D.Float(oval.left, oval.top,
                oval.right - oval.left, oval.bottom - oval.top,
                -startAngle, -sweepAngle, Arc2D.OPEN);
        path.append(arc, !forceMoveTo);
    }
}
