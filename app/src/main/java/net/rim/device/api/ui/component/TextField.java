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

import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.text.TextFilter;

/** Base class for text-bearing editable fields. */
public class TextField extends Field {

    // values match the documented RIM constants (apps inline them)
    public static final long NO_SWITCHING_INPUT = 1L << 5;
    public static final long NO_EDIT_MODE_INPUT = 1L << 6;
    public static final long CONSUME_INPUT = 1L << 10;
    public static final int JUMP_FOCUS_AT_END = 1 << 12;
    public static final long NO_LEARNING = 1L << 14;
    public static final long NO_COMPLEX_INPUT = 1L << 30;
    public static final long NO_NEWLINE = 1L << 31;
    public static final int DEFAULT_MAXCHARS = 1000000;

    private String text = "";
    private TextFilter filter;
    private boolean allowUnicode = true;

    public TextField() {
        this(0);
    }

    public TextField(long style) {
        super(style);
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text == null ? "" : text;
        invalidate();
    }

    public int getTextLength() {
        return text.length();
    }

    public void setFilter(TextFilter filter) {
        this.filter = filter;
    }

    public TextFilter getFilter() {
        return filter;
    }

    public void setAllowUnicodeInput(boolean allow) {
        this.allowUnicode = allow;
    }

    public boolean isAllowUnicodeInput() {
        return allowUnicode;
    }

    @Override
    public void setFocus() {
        super.setFocus();
    }

    @Override
    public int getPreferredWidth() {
        return Math.max(getFont().getAdvance(getText()), getFont().getHeight());
    }

    @Override
    public int getPreferredHeight() {
        return getFont().getHeight() + 4;
    }

    @Override
    protected void layout(int width, int height) {
        setExtent(width, Math.min(height, getPreferredHeight()));
    }

    /** Text shown when painting; subclasses (e.g. password fields) override. */
    protected String displayText() {
        return getText();
    }

    @Override
    protected void paint(Graphics graphics) {
        graphics.setFont(getFont());
        graphics.setColor(0x000000);
        graphics.drawText(displayText(), 2, 2);
        if (isFocus()) {
            int cx = 2 + getFont().getAdvance(displayText());
            graphics.drawLine(cx, 2, cx, 2 + getFont().getHeight() - 1);
        }
    }
}
