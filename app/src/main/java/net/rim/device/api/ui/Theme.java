package net.rim.device.api.ui;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

import dev.codloader.runtime.SystemAssets;
import net.rim.device.api.system.Bitmap;

import java.util.HashMap;
import java.util.Map;

/** Android implementation of the BlackBerry 7 control theme. */
public final class Theme {
    public static final int POPUP_SCREEN_MARGIN = 32;
    public static final int POPUP_LEFT = 20, POPUP_TOP = 20, POPUP_RIGHT = 20, POPUP_BOTTOM = 23;
    public static final int POPUP_TEXT = 0xFFFFFF;
    public static final int SEPARATOR = 0x878787;

    public static final int BUTTON_PAD_X = 20, BUTTON_PAD_TOP = 12, BUTTON_PAD_BOTTOM = 13;
    public static final int BUTTON_TEXT = 0x202121, BUTTON_TEXT_FOCUS = 0xFFFFFF;
    public static final int ARROW_WIDTH = 20;

    public static final int FOCUS_TOP = 0x088FF0, FOCUS_BOTTOM = 0x1666DC;
    public static final int ARROW_TOP = 24;
    public static final int CHECK_SIZE = 32;

    public static void fillFocus(Graphics g, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        g.drawGradientFilledRect(x, y, w, h, FOCUS_TOP, FOCUS_BOTTOM);
    }

    public static boolean on() {
        return true;
    }

    public static int buttonHeight(Font font) {
        return font.getHeight() + BUTTON_PAD_TOP + BUTTON_PAD_BOTTOM;
    }

    public static void drawButton(Graphics g, int x, int y, int w, int h, boolean focus) {
        g.drawAndroidBitmap(shape(w, h, 3, 8, focus ? 0xFF098CEE : 0xFFEDEDEE, focus ? 0xFF1766DB : 0xFFB9BBBD,
                focus ? 0xFF004099 : 0xFF666A70), x, y, 0, 0, w, h);
    }

    public static void drawPopup(Graphics g, int w, int h) {
        g.drawAndroidBitmap(shape(w, h, 4, 12, 0xFF212429, 0xFF212429, 0xFF4D5154), 0, 0, 0, 0, w, h);
    }

    public static void drawInplaceFrame(Graphics g, int w, int h) {
        drawPanel(g, 0, 0, w, h, 6);
    }

    public static void drawMenuFrame(Graphics g, int w, int h) {
        drawPanel(g, -12, 0, w + 12, h + 40, 12);
    }

    public static Bitmap dialogIcon(String name) {
        android.graphics.Bitmap img = SystemAssets.icon(name);
        if (img == null) return null;
        android.graphics.Bitmap box = android.graphics.Bitmap.createBitmap(80, 80, android.graphics.Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(box);
        c.drawBitmap(img, (80 - img.getWidth()) / 2f, (80 - img.getHeight()) / 2f, null);
        return new Bitmap(box);
    }

    public static void drawPanel(Graphics g, int x, int y, int w, int h, int radius) {
        g.drawAndroidBitmap(shape(w, h, 0, radius, 0xFF212429, 0xFF212429, 0xFF4D5154), x, y, 0, 0, w, h);
    }

    public static void drawFocus(Graphics g, int x, int y, int w, int h, int radius) {
        g.drawAndroidBitmap(shape(w, h, 0, radius, 0xFF000000 | FOCUS_TOP, 0xFF000000 | FOCUS_BOTTOM, 0), x, y, 0, 0, w, h);
    }

    private static final Map<String, android.graphics.Bitmap> shapes = new HashMap<>();

    private static synchronized android.graphics.Bitmap shape(int w, int h, int inset, int radius, int top, int bottom, int edge) {
        String key = w + "x" + h + "/" + inset + "/" + radius + "/" + top + "/" + bottom + "/" + edge;
        return shapes.computeIfAbsent(key, k -> {
            if (shapes.size() > 64) shapes.clear();
            int bw = Math.max(1, w), bh = Math.max(1, h);
            android.graphics.Bitmap img = android.graphics.Bitmap.createBitmap(bw, bh, android.graphics.Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(img);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            RectF r = new RectF(inset + 0.5f, inset + 0.5f, bw - inset - 0.5f, bh - inset - 0.5f);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, inset, 0, bh - inset, top, bottom, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, radius, radius, p);
            if (edge != 0) {
                p.setShader(null);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1f);
                p.setColor(edge);
                c.drawRoundRect(r, radius, radius, p);
            }
            return img;
        });
    }

    public static void drawCheck(Graphics g, int x, int y, boolean checked, boolean focus) {
        String key = "check/" + checked + "/" + focus;
        android.graphics.Bitmap img;
        synchronized (Theme.class) {
            img = shapes.computeIfAbsent(key, k -> {
                android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(CHECK_SIZE, CHECK_SIZE, android.graphics.Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(b);
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                RectF box = new RectF(2.5f, 2.5f, 28.5f, 28.5f);
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, 3, 0, 29,
                        focus ? 0xFF1A8DEE : 0xFFF2F3F3, focus ? 0xFF1766DB : 0xFFC2C4C6, Shader.TileMode.CLAMP));
                c.drawRoundRect(box, 3.5f, 3.5f, p);
                p.setShader(null);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1f);
                p.setColor(focus ? 0xFF004099 : 0xFF7C8086);
                c.drawRoundRect(box, 3.5f, 3.5f, p);
                if (checked) {
                    p.setStrokeWidth(3.4f);
                    p.setStrokeCap(Paint.Cap.ROUND);
                    p.setStrokeJoin(Paint.Join.ROUND);
                    p.setColor(focus ? 0xFFFFFFFF : 0xFF0A52B8);
                    Path tick = new Path();
                    tick.moveTo(8.5f, 16.5f);
                    tick.lineTo(13.5f, 21.5f);
                    tick.lineTo(23f, 10f);
                    c.drawPath(tick, p);
                }
                return b;
            });
        }
        g.drawAndroidBitmap(img, x, y, 0, 0, CHECK_SIZE, CHECK_SIZE);
    }

    public static void drawArrow(Graphics g, int x, int y, boolean focus) {
        String key = "arrow/" + focus;
        android.graphics.Bitmap img;
        synchronized (Theme.class) {
            img = shapes.computeIfAbsent(key, k -> {
                android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(ARROW_WIDTH, 8, android.graphics.Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(b);
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setStyle(Paint.Style.FILL);
                p.setColor(focus ? 0xFFFFFFFF : 0xFF202121);
                Path t = new Path();
                t.moveTo(8f, 0.5f);
                t.lineTo(20f, 0.5f);
                t.lineTo(14f, 6.5f);
                t.close();
                c.drawPath(t, p);
                return b;
            });
        }
        g.drawAndroidBitmap(img, x, y, 0, 0, ARROW_WIDTH, 8);
    }

    public static String fieldLabel(String label) {
        if (label == null || label.isEmpty() || label.endsWith(":")) return label == null ? "" : label;
        return label + ":";
    }

    public static void drawCentered(Graphics g, String text, int x, int y, int width) {
        g.drawText(text, x + (width - g.getFont().getAdvance(text) + 1) / 2, y);
    }

    private Theme() {}
}
