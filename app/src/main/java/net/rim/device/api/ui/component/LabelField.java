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
        int w = isStyle(USE_ALL_WIDTH) ? width : Math.min(width, getPreferredWidth());
        setExtent(w, Math.min(height, getPreferredHeight()));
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
        graphics.drawText(getText(), position, 0, drawFlags(), getWidth() - position);
    }
}
