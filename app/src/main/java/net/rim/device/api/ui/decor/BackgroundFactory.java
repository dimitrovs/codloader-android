package net.rim.device.api.ui.decor;

import net.rim.device.api.system.Bitmap;
import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.XYRect;

public class BackgroundFactory {

    public static Background createBitmapBackground(Bitmap bitmap) {
        return createBitmapBackground(bitmap, Background.POSITION_X_LEFT, Background.POSITION_Y_TOP, Background.REPEAT_BOTH);
    }

    public static Background createBitmapBackground(Bitmap bitmap, int positionX, int positionY, int repeat) {
        if (bitmap == null) throw new IllegalArgumentException("bitmap is null");
        return new BitmapBackground(bitmap, positionX, positionY, repeat);
    }

    public static Background createSolidBackground(int color) {
        return new SolidBackground(color);
    }

    public static Background createSolidTransparentBackground(int color, int alpha) {
        return new SolidTransparentBackground(color, alpha);
    }

    public static Background createLinearGradientBackground(int colorTopLeft, int colorTopRight,
                                                            int colorBottomRight, int colorBottomLeft) {
        return new LinearGradientBackground(colorTopLeft, colorTopRight, colorBottomRight, colorBottomLeft);
    }

    private static final class BitmapBackground extends Background {
        private final Bitmap bitmap;
        private final int positionX, positionY, repeat;
        private Bitmap scaled;

        BitmapBackground(Bitmap bitmap, int positionX, int positionY, int repeat) {
            this.bitmap = bitmap;
            this.positionX = positionX;
            this.positionY = positionY;
            this.repeat = repeat;
        }

        @Override
        public void draw(Graphics graphics, XYRect rect) {
            int bw = bitmap.getWidth(), bh = bitmap.getHeight();
            if (bw <= 0 || bh <= 0 || rect.width <= 0 || rect.height <= 0) return;
            if (repeat == REPEAT_SCALE_TO_FIT) {
                graphics.drawBitmap(rect.x, rect.y, rect.width, rect.height, scaled(rect.width, rect.height), 0, 0);
                return;
            }
            int ax = anchor(positionX, POSITION_X_RIGHT, rect.x, rect.width, bw);
            int ay = anchor(positionY, POSITION_Y_BOTTOM, rect.y, rect.height, bh);
            boolean visible = graphics.pushContext(rect, 0, 0);
            try {
                if (!visible) return;
                boolean tileX = repeat == REPEAT_HORIZONTAL || repeat == REPEAT_BOTH;
                boolean tileY = repeat == REPEAT_VERTICAL || repeat == REPEAT_BOTH;
                int x0 = tileX ? rect.x - mod(ax - rect.x, bw) : ax;
                int y0 = tileY ? rect.y - mod(ay - rect.y, bh) : ay;
                for (int y = y0; y < rect.y + rect.height; y += bh) {
                    for (int x = x0; x < rect.x + rect.width; x += bw) {
                        graphics.drawBitmap(x, y, bw, bh, bitmap, 0, 0);
                        if (!tileX) break;
                    }
                    if (!tileY) break;
                }
            } finally {
                graphics.popContext();
            }
        }

        private static int anchor(int pos, int endValue, int origin, int span, int size) {
            if (pos == endValue) return origin + span - size;
            if (pos == 3) return origin + (span - size) / 2;
            return origin;
        }

        private static int mod(int a, int m) {
            int r = a % m;
            return r < 0 ? r + m : r;
        }

        private Bitmap scaled(int w, int h) {
            Bitmap c = scaled;
            if (c == null || c.getWidth() != w || c.getHeight() != h) {
                android.graphics.Bitmap out = android.graphics.Bitmap.createScaledBitmap(
                        bitmap.androidBitmap(), Math.max(1, w), Math.max(1, h), true);
                scaled = c = new Bitmap(out);
            }
            return c;
        }

        @Override
        public boolean isTransparent() {
            return bitmap.hasAlpha() || (repeat != REPEAT_BOTH && repeat != REPEAT_SCALE_TO_FIT);
        }
    }

    private static final class SolidTransparentBackground extends Background {
        private final int color;
        private final int alpha;

        SolidTransparentBackground(int color, int alpha) {
            this.color = color;
            this.alpha = Math.max(0, Math.min(255, alpha));
        }

        @Override
        public void draw(Graphics graphics, XYRect rect) {
            int oldColor = graphics.getColor();
            int oldAlpha = graphics.getGlobalAlpha();
            graphics.setColor(color);
            graphics.setGlobalAlpha(alpha);
            graphics.fillRect(rect.x, rect.y, rect.width, rect.height);
            graphics.setGlobalAlpha(oldAlpha);
            graphics.setColor(oldColor);
        }

        @Override
        public boolean isTransparent() { return alpha < 255; }
    }

    private static final class SolidBackground extends Background {
        private final int color;

        SolidBackground(int color) { this.color = color; }

        @Override
        public void draw(Graphics graphics, XYRect rect) {
            int old = graphics.getColor();
            graphics.setColor(color);
            graphics.fillRect(rect.x, rect.y, rect.width, rect.height);
            graphics.setColor(old);
        }

        @Override
        public boolean isTransparent() { return false; }
    }

    private static final class LinearGradientBackground extends Background {
        private final int tl, tr, br, bl;
        private int[] cache;
        private int cacheW, cacheH;

        LinearGradientBackground(int tl, int tr, int br, int bl) {
            this.tl = tl & 0xFFFFFF; this.tr = tr & 0xFFFFFF;
            this.br = br & 0xFFFFFF; this.bl = bl & 0xFFFFFF;
        }

        @Override
        public void draw(Graphics graphics, XYRect rect) {
            int w = rect.width, h = rect.height;
            if (w <= 0 || h <= 0) return;
            if (tl == tr && bl == br) {
                graphics.drawGradientFilledRect(rect.x, rect.y, w, h, tl, bl);
                return;
            }
            if (cache == null || cacheW != w || cacheH != h) {
                cache = render(w, h);
                cacheW = w; cacheH = h;
            }
            graphics.drawRGB(cache, 0, w, rect.x, rect.y, w, h);
        }

        private int[] render(int w, int h) {
            int[] buf = new int[w * h];
            for (int y = 0; y < h; y++) {
                int fy = h > 1 ? (y << 8) / (h - 1) : 0;
                int lc = lerp(tl, bl, fy), rc = lerp(tr, br, fy);
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    buf[row + x] = lerp(lc, rc, w > 1 ? (x << 8) / (w - 1) : 0);
                }
            }
            return buf;
        }

        private static int lerp(int c0, int c1, int f) {
            int r = ((c0 >> 16 & 0xFF) * (256 - f) + (c1 >> 16 & 0xFF) * f) >> 8;
            int g = ((c0 >> 8 & 0xFF) * (256 - f) + (c1 >> 8 & 0xFF) * f) >> 8;
            int b = ((c0 & 0xFF) * (256 - f) + (c1 & 0xFF) * f) >> 8;
            return r << 16 | g << 8 | b;
        }

        @Override
        public boolean isTransparent() { return false; }
    }
}
