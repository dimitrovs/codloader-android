package net.rim.device.api.ui;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import dev.codloader.runtime.Device;
import net.rim.device.api.system.Bitmap;
import net.rim.device.api.system.Display;

import java.util.ArrayDeque;

/** RIM 2D drawing API implemented on Android Canvas/Paint. */
public class Graphics implements DrawStyle {
    public static final int BLACK = 0x101010;
    public static final int WHITE = 0xEBEBEB;
    public static final int FULL_BLACK = 0x000000;
    public static final int FULL_WHITE = 0xFFFFFF;

    public static final int ROP_SRC_COPY = -99;
    public static final int ROP_SRCMONOEXPAND_COPY = -98;
    public static final int ROP_SRC_ALPHA = -97;
    public static final int ROP_SRCMONOEXPAND_ALPHA = -96;
    public static final int ROP_CONST_GLOBALALPHA = -95;
    public static final int ROP_SRC_GLOBALALPHA = -94;
    public static final int ROP_SRC_ALPHA_GLOBALALPHA = -93;

    public static final int ROP2_0 = 0;
    public static final int ROP2_DSon = 1;
    public static final int ROP2_DSna = 2;
    public static final int ROP2_Sn = 3;
    public static final int ROP2_SDna = 4;
    public static final int ROP2_Dn = 5;
    public static final int ROP2_DSx = 6;
    public static final int ROP2_DSan = 7;
    public static final int ROP2_DSa = 8;
    public static final int ROP2_DSxn = 9;
    public static final int ROP2_D = 10;
    public static final int ROP2_DSno = 11;
    public static final int ROP2_S = 12;
    public static final int ROP2_SDno = 13;
    public static final int ROP2_DSo = 14;
    public static final int ROP2_1 = 15;

    public static final int DRAWSTYLE_AALINES = 1;
    public static final int DRAWSTYLE_AAPOLYGONS = 2;
    public static final int DRAWSTYLE_ANTIALIASED = 3;
    public static final int DRAWSTYLE_FOCUS = 8;
    public static final int DRAWSTYLE_SELECT = 16;

    public static final byte CURVEDPATH_END_POINT = 0;
    public static final byte CURVEDPATH_QUADRATIC_BEZIER_CONTROL_POINT = 1;
    public static final byte CURVEDPATH_CUBIC_BEZIER_CONTROL_POINT = 2;

    public static final int NO_ROUNDED_RECT_CORNERS = 0;
    public static final int TOP_LEFT_ROUNDED_RECT_CORNER = 1;
    public static final int TOP_RIGHT_ROUNDED_RECT_CORNER = 2;
    public static final int BOTTOM_LEFT_ROUNDED_RECT_CORNER = 4;
    public static final int BOTTOM_RIGHT_ROUNDED_RECT_CORNER = 8;
    public static final int TOP_ROUNDED_RECT_CORNERS = 3;
    public static final int BOTTOM_ROUNDED_RECT_CORNERS = 12;
    public static final int LEFT_ROUNDED_RECT_CORNERS = 5;
    public static final int RIGHT_ROUNDED_RECT_CORNERS = 10;
    public static final int ALL_ROUNDED_RECT_CORNERS = 15;

    public static final boolean SCREEN_HAS_BORDER = true;

    private final android.graphics.Bitmap target;
    private final Canvas canvas;
    private final Paint paint = new Paint();
    private final Rect srcRect = new Rect();
    private final Rect dstRect = new Rect();
    private final RectF ovalRect = new RectF();

    private int color = 0x000000;
    private int backgroundColor = 0xFFFFFF;
    private int globalAlpha = 255;
    private int drawingStyles = 0;
    private int stipple = 0xFFFFFFFF;
    private Font font = Font.getDefault();

    private static final class Ctx {
        int tx, ty;
        int cx, cy, cw, ch;
        int alpha;
        Ctx(int tx, int ty, int cx, int cy, int cw, int ch) {
            this.tx = tx; this.ty = ty; this.cx = cx; this.cy = cy; this.cw = cw; this.ch = ch;
        }
    }

    private final ArrayDeque<Ctx> stack = new ArrayDeque<>();
    private Ctx ctx;

    public Graphics(Bitmap bitmap) {
        this(bitmap.androidBitmap());
    }

    private Graphics(android.graphics.Bitmap img) {
        this.target = img;
        this.canvas = new Canvas(img);
        this.ctx = new Ctx(0, 0, 0, 0, img.getWidth(), img.getHeight());
    }

    public static Graphics create(Bitmap bitmap) {
        return new Graphics(bitmap);
    }

    public static Graphics forDevice() {
        return new Graphics(Device.get().framebuffer);
    }

    private int beginDraw() {
        int save = canvas.save();
        canvas.clipRect(ctx.cx, ctx.cy, ctx.cx + ctx.cw, ctx.cy + ctx.ch);
        canvas.translate(ctx.tx, ctx.ty);
        paint.reset();
        paint.setColor((globalAlpha << 24) | (color & 0xFFFFFF));
        paint.setAntiAlias((drawingStyles & DRAWSTYLE_ANTIALIASED) != 0);
        paint.setStrokeWidth(1f);
        return save;
    }

    // ---- internal helpers for Theme ----

    public void drawAndroidBitmap(android.graphics.Bitmap img, int dx, int dy, int sx, int sy, int w, int h) {
        if (img == null || w <= 0 || h <= 0) return;
        int save = beginDraw();
        paint.setFilterBitmap(false);
        paint.setAlpha(globalAlpha);
        srcRect.set(sx, sy, sx + w, sy + h);
        dstRect.set(dx, dy, dx + w, dy + h);
        canvas.drawBitmap(img, srcRect, dstRect, paint);
        canvas.restoreToCount(save);
    }

    // ---- context stack ----

    public boolean pushContext(XYRect rect, int dx, int dy) {
        return pushContext(rect.x, rect.y, rect.width, rect.height, dx, dy);
    }

    public boolean pushContext(int x, int y, int width, int height, int dx, int dy) {
        ctx.alpha = globalAlpha;
        stack.push(ctx);
        int devX = ctx.tx + x, devY = ctx.ty + y;
        int nx = Math.max(ctx.cx, devX);
        int ny = Math.max(ctx.cy, devY);
        int nx2 = Math.min(ctx.cx + ctx.cw, devX + width);
        int ny2 = Math.min(ctx.cy + ctx.ch, devY + height);
        ctx = new Ctx(ctx.tx + dx, ctx.ty + dy, nx, ny, Math.max(0, nx2 - nx), Math.max(0, ny2 - ny));
        return ctx.cw > 0 && ctx.ch > 0;
    }

    public boolean pushRegion(XYRect rect) {
        return pushContext(rect, rect.x, rect.y);
    }

    public boolean pushRegion(XYRect rect, int dx, int dy) {
        return pushContext(rect, rect.x + dx, rect.y + dy);
    }

    public boolean pushRegion(int x, int y, int width, int height, int dx, int dy) {
        return pushContext(x, y, width, height, x + dx, y + dy);
    }

    public void popContext() {
        if (!stack.isEmpty()) {
            ctx = stack.pop();
            globalAlpha = ctx.alpha;
        }
    }

    public int getContextStackSize() { return stack.size(); }

    public void translate(int dx, int dy) {
        ctx.tx += dx;
        ctx.ty += dy;
    }

    public XYRect getClippingRect() {
        return new XYRect(ctx.cx - ctx.tx, ctx.cy - ctx.ty, ctx.cw, ctx.ch);
    }

    public void getAbsoluteClippingRect(XYRect clip) {
        clip.set(ctx.cx, ctx.cy, ctx.cw, ctx.ch);
    }

    public void getDrawingOffset(XYPoint offset) {
        offset.set(ctx.tx, ctx.ty);
    }

    public int getTranslateX() { return ctx.tx; }
    public int getTranslateY() { return ctx.ty; }

    // ---- state ----
    public void setColor(int rgb) { color = rgb & 0xFFFFFF; }
    public int getColor() { return color; }
    public void setBackgroundColor(int rgb) { backgroundColor = rgb & 0xFFFFFF; }
    public int getBackgroundColor() { return backgroundColor; }
    public void setGlobalAlpha(int alpha) { globalAlpha = Math.max(0, Math.min(255, alpha)); }
    public int getGlobalAlpha() { return globalAlpha; }
    public void setFont(Font f) { if (f != null) font = f; }
    public Font getFont() { return font; }
    public void setDrawingStyle(int style, boolean on) {
        if (on) drawingStyles |= style; else drawingStyles &= ~style;
    }
    public boolean isDrawingStyleSet(int style) { return (drawingStyles & style) == style; }
    public int getNearestColor(int c) { return c & 0xFFFFFF; }

    public static int getNumColors() { return Display.getNumColors(); }
    public static boolean isColor() { return Display.isColor(); }
    public static int getScreenWidth() { return Display.getWidth(); }
    public static int getScreenHeight() { return Display.getHeight(); }
    public static int getScreenHorizontalResolution() { return Display.getHorizontalResolution(); }
    public static int getScreenVerticalResolution() { return Display.getVerticalResolution(); }

    // ---- primitives ----
    public void clear() {
        XYRect c = getClippingRect();
        clear(c.x, c.y, c.width, c.height);
    }

    public void clear(XYRect rect) {
        clear(rect.x, rect.y, rect.width, rect.height);
    }

    public void clear(int x, int y, int width, int height) {
        int save = beginDraw();
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC));
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF000000 | backgroundColor);
        canvas.drawRect(x, y, x + width, y + height, paint);
        canvas.restoreToCount(save);
    }

    public void fillRect(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        int save = beginDraw();
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(x, y, x + width, y + height, paint);
        canvas.restoreToCount(save);
    }

    public void drawRect(int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        int save = beginDraw();
        paint.setStyle(Paint.Style.STROKE);
        canvas.drawRect(x + 0.5f, y + 0.5f, x + width - 0.5f, y + height - 0.5f, paint);
        canvas.restoreToCount(save);
    }

    public void drawLine(int x1, int y1, int x2, int y2) {
        int save = beginDraw();
        paint.setStyle(Paint.Style.STROKE);
        if (x1 == x2 && y1 == y2) {
            canvas.drawPoint(x1, y1, paint);
        } else {
            canvas.drawLine(x1, y1, x2, y2, paint);
        }
        canvas.restoreToCount(save);
    }

    public void drawPoint(int x, int y) {
        drawLine(x, y, x, y);
    }

    public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        if (width <= 0 || height <= 0) return;
        int save = beginDraw();
        paint.setStyle(Paint.Style.STROKE);
        ovalRect.set(x + 0.5f, y + 0.5f, x + width - 0.5f, y + height - 0.5f);
        canvas.drawRoundRect(ovalRect, arcWidth / 2f, arcHeight / 2f, paint);
        canvas.restoreToCount(save);
    }

    public void drawRoundRect(int x, int y, int width, int height, int roundedCorners, int arcWidth, int arcHeight) {
        if (width <= 0 || height <= 0) return;
        int save = beginDraw();
        paint.setStyle(Paint.Style.STROKE);
        canvas.drawPath(roundedRectPath(x, y, width - 1, height - 1, roundedCorners, arcWidth, arcHeight), paint);
        canvas.restoreToCount(save);
    }

    public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        if (width <= 0 || height <= 0) return;
        int save = beginDraw();
        paint.setStyle(Paint.Style.FILL);
        ovalRect.set(x, y, x + width, y + height);
        canvas.drawRoundRect(ovalRect, arcWidth / 2f, arcHeight / 2f, paint);
        canvas.restoreToCount(save);
    }

    public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        if (width < 0 || height < 0) return;
        int save = beginDraw();
        paint.setStyle(Paint.Style.STROKE);
        ovalRect.set(x, y, x + Math.max(1, width - 1), y + Math.max(1, height - 1));
        // RIM/Java2D angles are counter-clockwise; Android Canvas angles are clockwise.
        canvas.drawArc(ovalRect, -startAngle, -arcAngle, false, paint);
        canvas.restoreToCount(save);
    }

    public void fillArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
        if (width < 0 || height < 0) return;
        int save = beginDraw();
        paint.setStyle(Paint.Style.FILL);
        ovalRect.set(x, y, x + width, y + height);
        canvas.drawArc(ovalRect, -startAngle, -arcAngle, true, paint);
        canvas.restoreToCount(save);
    }

    public void drawEllipse(int cx, int cy, int px, int py, int qx, int qy, int startAngle, int endAngle) {
        int save = beginDraw();
        paint.setStyle(Paint.Style.STROKE);
        int rx = Math.abs(px - cx), ry = Math.abs(qy - cy);
        ovalRect.set(cx - rx, cy - ry, cx + rx, cy + ry);
        canvas.drawOval(ovalRect, paint);
        canvas.restoreToCount(save);
    }

    public void fillEllipse(int cx, int cy, int px, int py, int qx, int qy, int startAngle, int arcAngle) {
        int save = beginDraw();
        paint.setStyle(Paint.Style.FILL);
        int rx = Math.abs(px - cx), ry = Math.abs(qy - cy);
        ovalRect.set(cx - rx, cy - ry, cx + rx, cy + ry);
        canvas.drawOval(ovalRect, paint);
        canvas.restoreToCount(save);
    }

    public void invert(XYRect rect) {
        invert(rect.x, rect.y, rect.width, rect.height);
    }

    public void invert(int x, int y, int width, int height) {
        int x1 = Math.max(ctx.cx, ctx.tx + x), y1 = Math.max(ctx.cy, ctx.ty + y);
        int x2 = Math.min(ctx.cx + ctx.cw, ctx.tx + x + width);
        int y2 = Math.min(ctx.cy + ctx.ch, ctx.ty + y + height);
        int w = x2 - x1, h = y2 - y1;
        if (w <= 0 || h <= 0) return;
        int[] px = new int[w * h];
        target.getPixels(px, 0, w, x1, y1, w, h);
        for (int i = 0; i < px.length; i++) px[i] ^= 0x00FFFFFF;
        target.setPixels(px, 0, w, x1, y1, w, h);
    }

    public boolean copyArea(XYRect region, int dx, int dy) {
        return copyArea(region.x, region.y, region.width, region.height, dx, dy);
    }

    public boolean copyArea(int x, int y, int width, int height, int dx, int dy) {
        int sx = ctx.tx + x, sy = ctx.ty + y;
        if (sx < 0) { width += sx; dx -= sx; sx = 0; }
        if (sy < 0) { height += sy; dy -= sy; sy = 0; }
        width = Math.min(width, target.getWidth() - sx);
        height = Math.min(height, target.getHeight() - sy);
        if (width <= 0 || height <= 0) return true;
        android.graphics.Bitmap snap = android.graphics.Bitmap.createBitmap(target, sx, sy, width, height);
        int save = beginDraw();
        paint.setAlpha(255);
        canvas.drawBitmap(snap, x + dx, y + dy, paint);
        canvas.restoreToCount(save);
        snap.recycle();
        return true;
    }

    public void drawBitmap(int x, int y, int width, int height, Bitmap bitmap, int left, int top) {
        android.graphics.Bitmap img = bitmap.androidBitmap();
        if (left < 0) { x -= left; width += left; left = 0; }
        if (top < 0) { y -= top; height += top; top = 0; }
        width = Math.min(width, img.getWidth() - left);
        height = Math.min(height, img.getHeight() - top);
        if (width <= 0 || height <= 0) return;
        int save = beginDraw();
        paint.setFilterBitmap(false);
        paint.setAlpha(globalAlpha);
        srcRect.set(left, top, left + width, top + height);
        dstRect.set(x, y, x + width, y + height);
        canvas.drawBitmap(img, srcRect, dstRect, paint);
        canvas.restoreToCount(save);
    }

    public void drawBitmap(XYRect dest, Bitmap bitmap, int left, int top) {
        drawBitmap(dest.x, dest.y, dest.width, dest.height, bitmap, left, top);
    }

    public void drawARGB(int[] data, int offset, int scanLength, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        android.graphics.Bitmap tmp = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888);
        tmp.setPixels(data, offset, scanLength, 0, 0, width, height);
        int save = beginDraw();
        paint.setAlpha(globalAlpha);
        canvas.drawBitmap(tmp, x, y, paint);
        canvas.restoreToCount(save);
        tmp.recycle();
    }

    public void drawRGB(int[] data, int offset, int scanLength, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        int[] opaque = new int[width * height];
        for (int row = 0; row < height; row++) {
            int srcRow = offset + row * scanLength;
            int dstRow = row * width;
            for (int col = 0; col < width; col++) {
                opaque[dstRow + col] = 0xFF000000 | data[srcRow + col];
            }
        }
        drawARGB(opaque, 0, width, x, y, width, height);
    }

    // ---- raster ops ----

    public boolean isRopSupported(int rop) {
        switch (rop) {
            case ROP_SRC_COPY: case ROP_SRCMONOEXPAND_COPY:
            case ROP_SRC_ALPHA: case ROP_SRCMONOEXPAND_ALPHA:
            case ROP_CONST_GLOBALALPHA: case ROP_SRC_GLOBALALPHA: case ROP_SRC_ALPHA_GLOBALALPHA:
                return true;
            default:
                return rop >= ROP2_0 && rop <= ROP2_1;
        }
    }

    public void rop(int rop, int x, int y, int width, int height, Bitmap source, int left, int top) {
        switch (rop) {
            case ROP2_D: return;
            case ROP2_0: case ROP2_1: {
                int old = color;
                color = (rop == ROP2_0) ? 0x000000 : 0xFFFFFF;
                fillRect(x, y, width, height);
                color = old;
                return;
            }
            case ROP2_Dn:
                invert(x, y, width, height);
                return;
            case ROP_CONST_GLOBALALPHA:
                fillRect(x, y, width, height);
                return;
            case ROP_SRCMONOEXPAND_COPY:
                if (source != null) stampMono(x, y, width, height, source, left, top, false);
                return;
            case ROP_SRCMONOEXPAND_ALPHA:
                if (source != null) stampMono(x, y, width, height, source, left, top, true);
                return;
            default:
                if (source != null) drawBitmap(x, y, width, height, source, left, top);
        }
    }

    public void tileRop(int rop, int x, int y, int width, int height, Bitmap source, int left, int top) {
        if (source == null) {
            rop(rop, x, y, width, height, null, 0, 0);
            return;
        }
        int bw = source.getWidth(), bh = source.getHeight();
        if (bw <= 0 || bh <= 0) return;
        boolean visible = pushContext(x, y, width, height, 0, 0);
        try {
            if (visible) {
                int sx = ((left % bw) + bw) % bw, sy = ((top % bh) + bh) % bh;
                for (int j = y - sy; j < y + height; j += bh) {
                    for (int i = x - sx; i < x + width; i += bw) {
                        rop(rop, i, j, bw, bh, source, 0, 0);
                    }
                }
            }
        } finally {
            popContext();
        }
    }

    private void stampMono(int x, int y, int width, int height, Bitmap source, int left, int top, boolean useAlpha) {
        android.graphics.Bitmap src = source.androidBitmap();
        if (left < 0) { x -= left; width += left; left = 0; }
        if (top < 0) { y -= top; height += top; top = 0; }
        width = Math.min(width, src.getWidth() - left);
        height = Math.min(height, src.getHeight() - top);
        if (width <= 0 || height <= 0) return;
        int[] px = new int[width * height];
        src.getPixels(px, 0, width, left, top, width, height);
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            if (useAlpha) {
                px[i] = (p & 0xFF000000) | color;
            } else {
                int lum = (((p >> 16) & 255) + ((p >> 8) & 255) + (p & 255)) / 3;
                px[i] = 0xFF000000 | (lum < 128 ? color : backgroundColor);
            }
        }
        drawARGB(px, 0, width, x, y, width, height);
    }

    // ---- paths ----

    private Path buildPath(int[] xPts, int[] yPts, byte[] pointTypes, int from, int to, boolean close) {
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        if (from >= to) return p;
        p.moveTo(xPts[from], yPts[from]);
        int i = from + 1;
        while (i < to) {
            byte t = pointTypes == null ? CURVEDPATH_END_POINT : pointTypes[i];
            if (t == CURVEDPATH_QUADRATIC_BEZIER_CONTROL_POINT) {
                int ex = i + 1 < to ? xPts[i + 1] : xPts[from];
                int ey = i + 1 < to ? yPts[i + 1] : yPts[from];
                p.quadTo(xPts[i], yPts[i], ex, ey);
                i += 2;
            } else if (t == CURVEDPATH_CUBIC_BEZIER_CONTROL_POINT && i + 1 < to) {
                int ex = i + 2 < to ? xPts[i + 2] : xPts[from];
                int ey = i + 2 < to ? yPts[i + 2] : yPts[from];
                p.cubicTo(xPts[i], yPts[i], xPts[i + 1], yPts[i + 1], ex, ey);
                i += 3;
            } else {
                p.lineTo(xPts[i], yPts[i]);
                i++;
            }
        }
        if (close) p.close();
        return p;
    }

    private Path buildPaths(int[] xPts, int[] yPts, byte[] pointTypes, int[] offsets, boolean close) {
        Path all = new Path();
        all.setFillType(Path.FillType.EVEN_ODD);
        if (offsets == null) {
            all.addPath(buildPath(xPts, yPts, pointTypes, 0, xPts.length, close));
        } else {
            for (int i = 0; i + 1 < offsets.length; i++) {
                all.addPath(buildPath(xPts, yPts, pointTypes, offsets[i], offsets[i + 1], close));
            }
        }
        return all;
    }

    public void drawFilledPath(int[] xPts, int[] yPts, byte[] pointTypes, int[] offsets) {
        int save = beginDraw();
        paint.setStyle(Paint.Style.FILL);
        canvas.drawPath(buildPaths(xPts, yPts, pointTypes, offsets, true), paint);
        canvas.restoreToCount(save);
    }

    public void drawShadedFilledPath(int[] xPts, int[] yPts, byte[] pointTypes, int[] colors, int[] offsets) {
        int old = color;
        if (colors != null && colors.length > 0) color = colors[0] & 0xFFFFFF;
        drawFilledPath(xPts, yPts, pointTypes, offsets);
        color = old;
    }

    public void drawOutlinedPath(int[] xPts, int[] yPts, byte[] pointTypes, int[] offsets, boolean closed) {
        int save = beginDraw();
        paint.setStyle(Paint.Style.STROKE);
        canvas.drawPath(buildPaths(xPts, yPts, pointTypes, offsets, closed), paint);
        canvas.restoreToCount(save);
    }

    public void drawPathOutline(int[] xPts, int[] yPts, byte[] pointTypes, int[] offsets, boolean closed) {
        drawOutlinedPath(xPts, yPts, pointTypes, offsets, closed);
    }

    // ---- gradient rects ----

    public void drawGradientFilledRect(XYRect rect, int startColor, int endColor) {
        drawGradientFilledRect(rect.x, rect.y, rect.width, rect.height, startColor, endColor, false);
    }

    public void drawGradientFilledRect(XYRect rect, int startColor, int endColor, boolean drawBorder) {
        drawGradientFilledRect(rect.x, rect.y, rect.width, rect.height, startColor, endColor, drawBorder);
    }

    public void drawGradientFilledRect(int x, int y, int width, int height, int startColor, int endColor) {
        drawGradientFilledRect(x, y, width, height, startColor, endColor, false);
    }

    public void drawGradientFilledRect(int x, int y, int width, int height, int startColor, int endColor, boolean drawBorder) {
        if (width <= 0 || height <= 0) throw new IllegalArgumentException();
        int save = beginDraw();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(x, y, x, y + height,
                0xFF000000 | startColor, 0xFF000000 | endColor, Shader.TileMode.CLAMP));
        paint.setAlpha(globalAlpha);
        canvas.drawRect(x, y, x + width, y + height, paint);
        if (drawBorder) {
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor((globalAlpha << 24) | color);
            canvas.drawRect(x + 0.5f, y + 0.5f, x + width - 0.5f, y + height - 0.5f, paint);
        }
        canvas.restoreToCount(save);
    }

    public void drawGradientFilledRoundedRect(XYRect rect, int startColor, int endColor, int arcWidth, int arcHeight) {
        drawGradientFilledRoundedRect(rect.x, rect.y, rect.width, rect.height, startColor, endColor, false, ALL_ROUNDED_RECT_CORNERS, arcWidth, arcHeight);
    }

    public void drawGradientFilledRoundedRect(XYRect rect, int startColor, int endColor, boolean drawBorder, int arcWidth, int arcHeight) {
        drawGradientFilledRoundedRect(rect.x, rect.y, rect.width, rect.height, startColor, endColor, drawBorder, ALL_ROUNDED_RECT_CORNERS, arcWidth, arcHeight);
    }

    public void drawGradientFilledRoundedRect(XYRect rect, int startColor, int endColor, int roundedCorners, int arcWidth, int arcHeight) {
        drawGradientFilledRoundedRect(rect.x, rect.y, rect.width, rect.height, startColor, endColor, false, roundedCorners, arcWidth, arcHeight);
    }

    public void drawGradientFilledRoundedRect(XYRect rect, int startColor, int endColor, boolean drawBorder, int roundedCorners, int arcWidth, int arcHeight) {
        drawGradientFilledRoundedRect(rect.x, rect.y, rect.width, rect.height, startColor, endColor, drawBorder, roundedCorners, arcWidth, arcHeight);
    }

    public void drawGradientFilledRoundedRect(int x, int y, int width, int height, int startColor, int endColor, int arcWidth, int arcHeight) {
        drawGradientFilledRoundedRect(x, y, width, height, startColor, endColor, false, ALL_ROUNDED_RECT_CORNERS, arcWidth, arcHeight);
    }

    public void drawGradientFilledRoundedRect(int x, int y, int width, int height, int startColor, int endColor, boolean drawBorder, int arcWidth, int arcHeight) {
        drawGradientFilledRoundedRect(x, y, width, height, startColor, endColor, drawBorder, ALL_ROUNDED_RECT_CORNERS, arcWidth, arcHeight);
    }

    public void drawGradientFilledRoundedRect(int x, int y, int width, int height, int startColor, int endColor, int roundedCorners, int arcWidth, int arcHeight) {
        drawGradientFilledRoundedRect(x, y, width, height, startColor, endColor, false, roundedCorners, arcWidth, arcHeight);
    }

    public void drawGradientFilledRoundedRect(int x, int y, int width, int height, int startColor, int endColor, boolean drawBorder, int roundedCorners, int arcWidth, int arcHeight) {
        if (width <= 0 || height <= 0) throw new IllegalArgumentException();
        Path path = roundedRectPath(x, y, width - 1, height - 1, roundedCorners, arcWidth, arcHeight);
        int save = beginDraw();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(x, y, x, y + height,
                0xFF000000 | startColor, 0xFF000000 | endColor, Shader.TileMode.CLAMP));
        paint.setAlpha(globalAlpha);
        canvas.drawPath(path, paint);
        if (drawBorder) {
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor((globalAlpha << 24) | color);
            canvas.drawPath(path, paint);
        }
        canvas.restoreToCount(save);
    }

    private static Path roundedRectPath(int x, int y, int w, int h, int corners, int aw, int ah) {
        aw = Math.max(0, Math.min(aw, w)); ah = Math.max(0, Math.min(ah, h));
        Path p = new Path();
        p.moveTo((corners & TOP_LEFT_ROUNDED_RECT_CORNER) != 0 ? x + aw : x, y);
        if ((corners & TOP_RIGHT_ROUNDED_RECT_CORNER) != 0) {
            p.lineTo(x + w - aw, y); p.quadTo(x + w, y, x + w, y + ah);
        } else p.lineTo(x + w, y);
        if ((corners & BOTTOM_RIGHT_ROUNDED_RECT_CORNER) != 0) {
            p.lineTo(x + w, y + h - ah); p.quadTo(x + w, y + h, x + w - aw, y + h);
        } else p.lineTo(x + w, y + h);
        if ((corners & BOTTOM_LEFT_ROUNDED_RECT_CORNER) != 0) {
            p.lineTo(x + aw, y + h); p.quadTo(x, y + h, x, y + h - ah);
        } else p.lineTo(x, y + h);
        if ((corners & TOP_LEFT_ROUNDED_RECT_CORNER) != 0) {
            p.lineTo(x, y + ah); p.quadTo(x, y, x + aw, y);
        } else p.lineTo(x, y);
        p.close();
        return p;
    }

    // ---- text ----
    public int drawText(String text, int x, int y) {
        return drawText(text, x, y, TOP | LEFT, Integer.MAX_VALUE);
    }

    public int drawText(String text, int x, int y, int flags) {
        return drawText(text, x, y, flags, Integer.MAX_VALUE);
    }

    public int drawText(String text, int x, int y, int flags, int width) {
        if (text == null) return 0;
        boolean bounded = width != Integer.MAX_VALUE && width != -1;
        if (bounded && width <= 0) return 0;

        int save = beginDraw();
        paint.setAntiAlias(true);
        paint.setSubpixelText(true);
        paint.setStyle(Paint.Style.FILL);
        final Font f = font;
        f.configurePaint(paint);

        int advance = f.getAdvance(text);
        String drawn = text;
        int drawnAdvance = advance;
        if (bounded && advance > width) {
            if ((flags & ELLIPSIS) != 0) {
                String dots = "...";
                int dotsW = f.getAdvance(dots);
                int n = text.length();
                while (n > 0 && f.getAdvance(text.substring(0, n)) + dotsW > width) n--;
                drawn = text.substring(0, n) + dots;
                drawnAdvance = f.getAdvance(drawn);
                if (drawnAdvance > width) { drawn = ""; drawnAdvance = 0; }
            } else {
                canvas.clipRect(x, -100000, x + width, 100000);
                drawnAdvance = width;
            }
        }
        int tx = x;
        if (bounded) {
            switch (flags & HALIGN_MASK) {
                case HCENTER: tx = x + (width - drawnAdvance) / 2; break;
                case RIGHT:   tx = x + width - drawnAdvance; break;
                default:      break;
            }
        }
        int baseline;
        switch (flags & VALIGN_MASK) {
            case BASELINE: baseline = y; break;
            case VCENTER:  baseline = y - f.getHeight() / 2 + f.getAscent(); break;
            case BOTTOM:   baseline = y - f.getHeight() + f.getAscent(); break;
            default:       baseline = y + f.getAscent(); break;
        }
        if (!drawn.isEmpty()) {
            canvas.drawText(drawn, tx, baseline, paint);
        }
        canvas.restoreToCount(save);
        return drawnAdvance;
    }

    public int drawText(char c, int x, int y, int flags, int width) {
        return drawText(String.valueOf(c), x, y, flags, width);
    }

    public int drawText(char[] text, int offset, int length, int x, int y, int flags, int width) {
        return drawText(new String(text, offset, length), x, y, flags, width);
    }

    public int drawText(String text, int offset, int length, int x, int y, int flags, int width) {
        return drawText(text.substring(offset, offset + length), x, y, flags, width);
    }

    public int drawText(StringBuffer text, int offset, int length, int x, int y, int flags, int width) {
        return drawText(text.substring(offset, offset + length), x, y, flags, width);
    }

    public int drawText(byte[] text, int offset, int length, int x, int y, int flags, int width) {
        char[] chars = new char[length];
        for (int i = 0; i < length; i++) chars[i] = (char) (text[offset + i] & 0xFF);
        return drawText(new String(chars), x, y, flags, width);
    }

    public int getStippleType() { return 0; }
    public int getStipple() { return stipple; }
    public void setStipple(int mask) { stipple = mask; }
}
