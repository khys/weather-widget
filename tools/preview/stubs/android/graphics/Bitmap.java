package android.graphics;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Minimal desktop stand-in for android.graphics.Bitmap. Preview only. */
public class Bitmap {
    public enum Config { ARGB_8888 }

    final BufferedImage image;
    private static BufferedImage scratchImg;

    private Bitmap(int w, int h) {
        image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    public static Bitmap createBitmap(int w, int h, Config config) {
        return new Bitmap(w, h);
    }

    public BufferedImage toBufferedImage() { return image; }

    static Graphics2D scratch() {
        if (scratchImg == null) {
            scratchImg = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        }
        return scratchImg.createGraphics();
    }
}
