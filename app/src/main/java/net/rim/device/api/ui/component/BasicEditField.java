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

import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.text.TextFilter;

/** A single-line editable text field with an optional label. */
public class BasicEditField extends TextField {

    // values match the documented RIM constants (apps inline them);
    // DEFAULT_MAXCHARS is inherited from TextField
    public static final long FILTER_DEFAULT = 0L;
    public static final long FILTER_NUMERIC = 1L << 24;
    public static final long FILTER_UPPERCASE = 2L << 24;
    public static final long FILTER_LOWERCASE = 3L << 24;
    public static final long FILTER_HEXADECIMAL = 4L << 24;
    public static final long FILTER_INTEGER = 5L << 24;
    public static final long FILTER_PHONE = 6L << 24;
    public static final long FILTER_URL = 7L << 24;
    public static final long FILTER_EMAIL = 8L << 24;
    public static final long FILTER_PIN_ADDRESS = 9L << 24;
    public static final long FILTER_REAL_NUMERIC = 15L << 24;
    public static final long FILTER_FILENAME = 1L << 28;

    private String label;
    private int maxChars;

    public BasicEditField() {
        this("", "", DEFAULT_MAXCHARS, 0);
    }

    public BasicEditField(String label, String initialValue) {
        this(label, initialValue, DEFAULT_MAXCHARS, 0);
    }

    public BasicEditField(long style) {
        this("", "", DEFAULT_MAXCHARS, style);
    }

    public BasicEditField(String label, String initialValue, int maxChars, long style) {
        super(style | FOCUSABLE);
        this.label = label == null ? "" : label;
        this.maxChars = maxChars > 0 ? maxChars : DEFAULT_MAXCHARS;
        setText(initialValue == null ? "" : initialValue);
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label == null ? "" : label;
        updateLayout();
        invalidate();
    }

    public int getMaxSize() {
        return maxChars;
    }

    public void setMaxSize(int maxChars) {
        this.maxChars = maxChars;
    }

    @Override
    protected boolean keyChar(char key, int status, int time) {
        String text = getText();
        if (key == 8) { // backspace
            if (!text.isEmpty()) {
                setText(text.substring(0, text.length() - 1));
                fieldChangeNotify(0);
            }
            return true;
        }
        if (key == '\n' || key == 27) {
            return false; // let the screen handle enter/escape
        }
        if (key >= 32 && text.length() < maxChars) {
            char c = key;
            TextFilter f = getFilter();
            if (f != null) {
                if (!f.validate(c)) return true;
                c = f.convert(c, status);
            }
            setText(text + c);
            fieldChangeNotify(0);
            return true;
        }
        return false;
    }

    @Override
    protected void paint(Graphics graphics) {
        graphics.setFont(getFont());
        graphics.setColor(0x000000);
        int x = 2;
        if (!label.isEmpty()) {
            x += graphics.drawText(label, x, 2);
        }
        x += graphics.drawText(displayText(), x, 2);
        if (isFocus()) {
            graphics.drawLine(x, 2, x, 2 + getFont().getHeight() - 1);
        }
    }
}
