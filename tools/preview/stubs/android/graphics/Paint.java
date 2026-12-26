package android.graphics;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;

/** Minimal desktop stand-in for android.graphics.Paint, backed by Java2D.
 * Only the subset Draw.java uses. Preview tooling only; never shipped. */
public class Paint {
    public static final int ANTI_ALIAS_FLAG = 1;

    public enum Style { FILL, STROKE, FILL_AND_STROKE }
    public enum Align { LEFT, CENTER, RIGHT }
    public enum Cap { BUTT, ROUND, SQUARE }
    public enum Join { MITER, ROUND, BEVEL }

    int color = 0xFF000000;
    Style style = Style.FILL;
    float strokeWidth = 1f;
    Cap cap = Cap.BUTT;
    Join join = Join.MITER;
    float textSize = 12f;
    boolean fakeBold;
    Align align = Align.LEFT;
    DashPathEffect pathEffect;

    public Paint() {}
    public Paint(int flags) {}

    public void setColor(int c) { color = c; }
    public void setStyle(Style s) { style = s; }
    public void setStrokeWidth(float w) { strokeWidth = w; }
    public void setStrokeCap(Cap c) { cap = c; }
    public void setStrokeJoin(Join j) { join = j; }
    public void setTextSize(float s) { textSize = s; }
    public float getTextSize() { return textSize; }
    public void setFakeBoldText(boolean b) { fakeBold = b; }
    public void setTextAlign(Align a) { align = a; }
    public void setPathEffect(DashPathEffect e) { pathEffect = e; }

    Color awtColor() { return new Color(color, true); }

    Font font() {
        // Logical SansSerif resolves to Noto Sans CJK on Linux, close to
        // the device font for width/overlap purposes.
        return new Font(Font.SANS_SERIF, fakeBold ? Font.BOLD : Font.PLAIN, 12)
                .deriveFont(textSize);
    }

    Stroke stroke() {
        int c = cap == Cap.ROUND ? BasicStroke.CAP_ROUND
                : cap == Cap.SQUARE ? BasicStroke.CAP_SQUARE
                : BasicStroke.CAP_BUTT;
        int j = join == Join.ROUND ? BasicStroke.JOIN_ROUND
                : join == Join.BEVEL ? BasicStroke.JOIN_BEVEL
                : BasicStroke.JOIN_MITER;
        if (pathEffect != null) {
            return new BasicStroke(strokeWidth, c, j, 10f,
                    pathEffect.intervals, pathEffect.phase);
        }
        return new BasicStroke(strokeWidth, c, j);
    }

    public float measureText(String s) {
        Graphics2D g = Bitmap.scratch();
        FontMetrics fm = g.getFontMetrics(font());
        return fm.stringWidth(s);
    }

    void drawText(Graphics2D g, String s, float x, float y) {
        float w = measureText(s);
        float tx = align == Align.CENTER ? x - w / 2f
                : align == Align.RIGHT ? x - w : x;
        g.setColor(awtColor());
        if (style == Style.STROKE) {
            // Halo text: stroke the glyph outlines.
            TextLayout tl = new TextLayout(s, font(), g.getFontRenderContext());
            java.awt.Shape outline = tl.getOutline(
                    AffineTransform.getTranslateInstance(tx, y));
            g.setStroke(new BasicStroke(strokeWidth,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(outline);
        } else {
            g.setFont(font());
            g.drawString(s, tx, y);
        }
    }
}
