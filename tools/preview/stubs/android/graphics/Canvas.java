package android.graphics;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** Minimal desktop stand-in for android.graphics.Canvas. Preview only. */
public class Canvas {
    final Graphics2D g;

    public Canvas(Bitmap bmp) {
        g = bmp.image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    private void shape(java.awt.Shape s, Paint p) {
        g.setColor(p.awtColor());
        if (p.style == Paint.Style.STROKE) {
            g.setStroke(p.stroke());
            g.draw(s);
        } else {
            g.fill(s);
            if (p.style == Paint.Style.FILL_AND_STROKE) {
                g.setStroke(p.stroke());
                g.draw(s);
            }
        }
    }

    public void drawRect(float l, float t, float r, float b, Paint p) {
        shape(new Rectangle2D.Float(l, t, r - l, b - t), p);
    }

    public void drawRoundRect(float l, float t, float r, float b,
                              float rx, float ry, Paint p) {
        shape(new RoundRectangle2D.Float(l, t, r - l, b - t, rx * 2, ry * 2), p);
    }

    public void drawCircle(float cx, float cy, float radius, Paint p) {
        shape(new Ellipse2D.Float(cx - radius, cy - radius,
                radius * 2, radius * 2), p);
    }

    public void drawLine(float x1, float y1, float x2, float y2, Paint p) {
        g.setColor(p.awtColor());
        g.setStroke(p.stroke());
        g.draw(new Line2D.Float(x1, y1, x2, y2));
    }

    public void drawPath(Path path, Paint p) {
        shape(path.path, p);
    }

    public void drawText(String s, float x, float y, Paint p) {
        p.drawText(g, s, x, y);
    }
}
