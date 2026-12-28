package net.rim.device.api.ui.image;

import net.rim.device.api.system.Bitmap;
import net.rim.device.api.ui.Graphics;

public class Image {
    public static final int HCENTER = 4;
    public static final int RIGHT = 5;
    public static final int LEFT = 6;
    public static final int VCENTER = 32;
    public static final int BOTTOM = 40;
    public static final int TOP = 48;

    private final Bitmap bitmap;
    private Bitmap scaled;

    public Image(Bitmap bitmap) {
        this.bitmap = bitmap;
    }

    public Bitmap getBitmap() { return bitmap; }
    public int getWidth() { return bitmap == null ? 0 : bitmap.getWidth(); }
    public int getHeight() { return bitmap == null ? 0 : bitmap.getHeight(); }

    public int getWidth(int width, int height) {
        if (width < 1 || height < 1) throw new IllegalArgumentException("region < 1x1");
        int bw = getWidth(), bh = getHeight();
        if (bw <= 0 || bh <= 0) return 0;
        return Math.max(1, (int) Math.round(bw * scale(bw, bh, width, height)));
    }

    public int getHeight(int width, int height) {
        if (width < 1 || height < 1) throw new IllegalArgumentException("region < 1x1");
        int bw = getWidth(), bh = getHeight();
        if (bw <= 0 || bh <= 0) return 0;
        return Math.max(1, (int) Math.round(bh * scale(bw, bh, width, height)));
    }

    public void paint(Graphics graphics, int x, int y, int width, int height) {
        paint(graphics, x, y, width, height, HCENTER | VCENTER);
    }

    public void paint(Graphics graphics, int x, int y, int width, int height, int style) {
        if (bitmap == null || width < 1 || height < 1) return;
        int bw = bitmap.getWidth(), bh = bitmap.getHeight();
        if (bw <= 0 || bh <= 0) return;
        int sw = getWidth(width, height), sh = getHeight(width, height);
        int dx, dy;
        switch (style & 7) {
            case LEFT: dx = x; break;
            case RIGHT: dx = x + width - sw; break;
            default: dx = x + (width - sw) / 2;
        }
        switch (style & 56) {
            case TOP: dy = y; break;
            case BOTTOM: dy = y + height - sh; break;
            default: dy = y + (height - sh) / 2;
        }
        Bitmap src = (sw == bw && sh == bh) ? bitmap : scaled(sw, sh);
        graphics.drawBitmap(dx, dy, sw, sh, src, 0, 0);
    }

    private static double scale(int bw, int bh, int width, int height) {
        return Math.min((double) width / bw, (double) height / bh);
    }

    private Bitmap scaled(int sw, int sh) {
        Bitmap c = scaled;
        if (c == null || c.getWidth() != sw || c.getHeight() != sh) {
            android.graphics.Bitmap out = android.graphics.Bitmap.createScaledBitmap(
                    bitmap.androidBitmap(), Math.max(1, sw), Math.max(1, sh), true);
            scaled = c = new Bitmap(out);
        }
        return c;
    }
}
