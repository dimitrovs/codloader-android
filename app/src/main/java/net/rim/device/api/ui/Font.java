package net.rim.device.api.ui;

import android.graphics.Paint;
import android.graphics.Typeface;

import dev.codloader.runtime.SystemAssets;

import java.util.HashMap;
import java.util.Map;

public class Font {
    public static final int PLAIN = 0;
    public static final int BOLD = 1;
    public static final int ITALIC = 2;
    public static final int UNDERLINED = 4;
    public static final int DOTTED_UNDERLINED = 8;
    public static final int BROKEN_LINE_UNDERLINED = 16;
    public static final int STRIKE_THROUGH = 32;
    public static final int EXTRA_BOLD = 64;
    public static final int WAVY_UNDERLINED = 128;

    public static final int ANTIALIAS_DEFAULT = 0;
    public static final int ANTIALIAS_NONE = 1;
    public static final int ANTIALIAS_STANDARD = 2;
    public static final int ANTIALIAS_SUBPIXEL = 3;
    public static final int ANTIALIAS_LOW_RES = 4;

    public static final int UNITS_px = Ui.UNITS_px;
    public static final int UNITS_pt = Ui.UNITS_pt;

    private static Font defaultFont;
    private static final int DEFAULT_HEIGHT = 32;
    private static final float EM_PER_HEIGHT = 1f / 1.2f;

    final Paint measurePaint;
    private final int style;
    private final String family;
    private final int height;
    private final float textScaleX;

    private static final Map<String, Font> cache = new HashMap<>();

    private Font(Typeface tf, int style, String family, int height, float textScaleX) {
        this.style = style;
        this.family = family;
        this.height = height;
        this.textScaleX = textScaleX;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(tf);
        p.setTextSize(height * EM_PER_HEIGHT);
        if (textScaleX != 1f) p.setTextScaleX(textScaleX);
        if ((style & (UNDERLINED | DOTTED_UNDERLINED | BROKEN_LINE_UNDERLINED | WAVY_UNDERLINED)) != 0) {
            p.setUnderlineText(true);
        }
        if ((style & STRIKE_THROUGH) != 0) {
            p.setStrikeThruText(true);
        }
        this.measurePaint = p;
    }

    public static synchronized Font getDefault() {
        if (defaultFont == null) {
            defaultFont = create("BBAlpha Sans", PLAIN, DEFAULT_HEIGHT);
        }
        return defaultFont;
    }

    private static Typeface resolveTypeface(String family, int style) {
        String f = family == null ? "" : family.toLowerCase();
        boolean condensed = f.contains("condensed");
        boolean bold = (style & (BOLD | EXTRA_BOLD)) != 0;
        boolean italic = (style & ITALIC) != 0;
        String name = condensed
                ? (bold && italic ? "NotoSans-CondensedBoldItalic" : bold ? "NotoSans-CondensedBold"
                : italic ? "NotoSans-CondensedItalic" : "NotoSans-Condensed")
                : (bold && italic ? "NotoSans-BoldItalic" : bold ? "NotoSans-Bold"
                : italic ? "NotoSans-Italic" : "NotoSans-Regular");
        Typeface tf = SystemAssets.typeface(name);
        if (tf != null) return tf;
        tf = SystemAssets.typeface("NotoSans-Regular");
        if (tf != null) {
            int tfStyle = (bold ? Typeface.BOLD : 0) | (italic ? Typeface.ITALIC : 0);
            return tfStyle == 0 ? tf : Typeface.create(tf, tfStyle);
        }
        int tfStyle = (bold ? Typeface.BOLD : 0) | (italic ? Typeface.ITALIC : 0);
        return Typeface.create(Typeface.SANS_SERIF, tfStyle);
    }

    static Font create(String family, int style, int height) {
        int h = Math.max(1, height);
        String key = style + "/" + h + "/" + family;
        synchronized (cache) {
            return cache.computeIfAbsent(key, k ->
                    new Font(resolveTypeface(family, style), style, family, h, 1f));
        }
    }

    public Font derive(int style) {
        return derive(style, getHeight());
    }

    public Font narrowed(float xScale) {
        String key = style + "/" + height + "/" + family + "/x" + xScale;
        synchronized (cache) {
            return cache.computeIfAbsent(key, k ->
                    new Font(measurePaint.getTypeface(), style, family, height, xScale));
        }
    }

    public Font derive(int style, int height) {
        return create(family, style, height);
    }

    public Font derive(int style, int height, int units) {
        return derive(style, Ui.convertSize(height, units, Ui.UNITS_px));
    }

    public Font derive(int style, int height, int units, int antialiasMode, int effects) {
        return derive(style, height, units);
    }

    public static synchronized void setDefaultFont(Font font) {
        if (font != null) defaultFont = font;
    }

    public int getStyle() { return style; }
    public boolean isBold() { return (style & BOLD) != 0; }
    public boolean isItalic() { return (style & ITALIC) != 0; }
    public boolean isPlain() { return style == PLAIN; }
    public boolean isUnderlined() {
        return (style & (UNDERLINED | DOTTED_UNDERLINED | BROKEN_LINE_UNDERLINED | WAVY_UNDERLINED)) != 0;
    }
    public int getAntialiasMode() { return ANTIALIAS_DEFAULT; }

    public int getHeight() { return height; }
    public int getAscent() { return Math.round(height * 0.8f); }
    public int getDescent() { return height - getAscent(); }
    public int getLeading() { return 0; }
    public int getBaseline() { return getLeading() + getAscent(); }

    public int getBounds(String text) { return getAdvance(text); }
    public int getBounds(String text, int start, int length) { return getAdvance(text, start, length); }
    public int getBounds(StringBuffer text) { return text == null ? 0 : getAdvance(text.toString()); }
    public int getBounds(StringBuffer text, int start, int length) { return getAdvance(text, start, length); }
    public int getBounds(char c) { return getAdvance(c); }
    public int getBounds(char[] text, int start, int length) { return getAdvance(text, start, length); }

    public int getHeight(int units) { return getHeight(); }

    public int getAdvance(String text) {
        if (text == null || text.isEmpty()) return 0;
        synchronized (measurePaint) {
            return Math.round(measurePaint.measureText(text));
        }
    }

    public int getAdvance(String text, int start, int length) {
        return getAdvance(text.substring(start, start + length));
    }

    public int getAdvance(StringBuffer text, int start, int length) {
        return getAdvance(text.substring(start, start + length));
    }

    public int getAdvance(char c) { return getAdvance(String.valueOf(c)); }

    public int getAdvance(char[] text, int start, int length) {
        return getAdvance(new String(text, start, length));
    }

    public FontFamily getFontFamily() {
        try {
            return FontFamily.forName(family);
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    public String toString() { return family; }

    void configurePaint(Paint dst) {
        dst.setTypeface(measurePaint.getTypeface());
        dst.setTextSize(measurePaint.getTextSize());
        dst.setTextScaleX(textScaleX);
        dst.setUnderlineText(measurePaint.isUnderlineText());
        dst.setStrikeThruText(measurePaint.isStrikeThruText());
    }
}
