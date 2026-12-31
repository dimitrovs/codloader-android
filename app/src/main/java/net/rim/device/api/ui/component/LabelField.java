/*
 * This file is part of codloader, a compatibility layer for running
 * BlackBerry OS 7 .cod applications on the JVM.
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details: <https://www.gnu.org/licenses/>.
 */

package net.rim.device.api.ui.component;

import net.rim.device.api.ui.DrawStyle;
import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.Graphics;

/** A read-only text field. */
public class LabelField extends Field implements DrawStyle {

    // value matches the documented RIM constant (apps inline it)
    public static final int DEFAULT_POSITION = 1;

    private String text = "";
    private int position;
    /** Lines produced when the text is wider than the field; null means one line. */
    private java.util.List<String> lines;

    public LabelField() {
        this("", 0);
    }

    public LabelField(Object text) {
        this(text, 0);
    }

    public LabelField(Object text, long style) {
        super(style);
        this.text = stringValue(text);
    }

    public LabelField(Object text, int offset, int length, long style) {
        super(style);
        this.text = substring(stringValue(text), offset, length);
    }

    /** Accepts String, StringBuffer, char[] or byte[] (null means empty). */
    private static String stringValue(Object text) {
        if (text == null) return "";
        if (text instanceof char[] c) return new String(c);
        if (text instanceof byte[] b) {
            char[] chars = new char[b.length];
            for (int i = 0; i < b.length; i++) chars[i] = (char) (b[i] & 0xFF);
            return new String(chars);
        }
        return text.toString();
    }

    private static String substring(String s, int offset, int length) {
        if (length < 0) return s.substring(offset);
        return s.substring(offset, offset + length);
    }

    public void setText(Object text) {
        this.text = stringValue(text);
        updateLayout();
        invalidate();
    }

    public void setText(Object text, int offset, int length) {
        setText(substring(stringValue(text), offset, length));
    }

    public void setText(String text, int offset, int length) {
        setText((Object) substring(text == null ? "" : text, offset, length));
    }

    public String getText() {
        return text;
    }

    @Override
    public String toString() {
        return text;
    }

    /** Drawing offset of the label text from the left edge. */
    public int getPosition() { return position; }

    public void setPosition(int position) {
        this.position = Math.max(0, position);
        updateLayout();
        invalidate();
    }

    @Override
    public int getPreferredWidth() { return position + getFont().getAdvance(getText()); }

    @Override
    public int getPreferredHeight() { return getFont().getHeight(); }

    @Override
    protected void layout(int width, int height) {
        int pref = getPreferredWidth();
        int w = isStyle(USE_ALL_WIDTH) ? width : Math.min(width, pref);
        if (pref > w) {
            lines = wrap(getText(), Math.max(1, w - position));
        } else {
            lines = null;
        }
        int rows = lines == null ? 1 : Math.max(1, lines.size());
        setExtent(w, Math.min(height, rows * getFont().getHeight()));
    }

    /** Break text so each line fits {@code width}. Words stay whole when they can. */
    private java.util.List<String> wrap(String text, int width) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        net.rim.device.api.ui.Font font = getFont();
        int n = text.length();
        int i = 0;
        while (i < n) {
            if (text.charAt(i) == '\n') {
                out.add("");
                i++;
                continue;
            }
            int j = i;
            int breakAt = -1;
            while (j < n && text.charAt(j) != '\n') {
                if (font.getAdvance(text.substring(i, j + 1)) > width) break;
                if (text.charAt(j) == ' ') breakAt = j;
                j++;
            }
            if (j < n && text.charAt(j) != '\n' && j > i && breakAt > i) {
                out.add(text.substring(i, breakAt));
                i = breakAt + 1;
                continue;
            }
            if (j == i) j++;
            out.add(text.substring(i, j));
            i = j;
            if (i < n && text.charAt(i) == '\n') i++;
        }
        if (out.isEmpty()) out.add("");
        return out;
    }

    /** DrawStyle flags from the field style: low-int DrawStyle bits plus FIELD_* alignment. */
    private int drawFlags() {
        int flags = (int) getStyle() & (HALIGN_MASK | ELLIPSIS | TRUNCATE_BEGINNING);
        long halign = getStyle() & FIELD_HALIGN_MASK;
        if ((halign & FIELD_HCENTER) == FIELD_HCENTER) flags |= HCENTER;
        else if ((halign & FIELD_RIGHT) == FIELD_RIGHT) flags |= RIGHT;
        return flags;
    }

    @Override
    protected void paint(Graphics graphics) {
        graphics.setFont(getFont());
        int flags = drawFlags();
        int width = getWidth() - position;
        if (lines == null || lines.size() <= 1) {
            String drawn = lines == null || lines.isEmpty() ? getText() : lines.get(0);
            graphics.drawText(drawn, position, 0, flags, width);
            return;
        }
        int lineH = getFont().getHeight();
        for (int i = 0; i < lines.size(); i++) {
            int y = i * lineH;
            if (y >= getHeight()) break;
            graphics.drawText(lines.get(i), position, y, flags, width);
        }
    }
}
