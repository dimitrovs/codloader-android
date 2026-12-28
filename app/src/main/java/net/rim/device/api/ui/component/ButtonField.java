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
import net.rim.device.api.ui.Theme;
import net.rim.device.api.ui.decor.Border;

/** A clickable push button. */
public class ButtonField extends Field {

    // values match the documented RIM constants (apps inline them)
    public static final int BARE = 1 << 10;
    public static final long NEVER_DIRTY = 1L << 15;
    public static final long CONSUME_CLICK = 1L << 16;

    private String label;

    public ButtonField(String label) {
        this(label, 0);
    }

    public ButtonField(String label, long style) {
        super(style | FOCUSABLE);
        this.label = label == null ? "" : label;
    }

    public void setLabel(String label) {
        this.label = label == null ? "" : label;
        updateLayout();
        invalidate();
    }

    public String getLabel() {
        return label;
    }

    /** Content (label) width; the border and padding are added by layout. */
    @Override
    public int getPreferredWidth() {
        return Theme.on() ? getFont().getAdvance(label) : getFont().getAdvance(label) + 16;
    }
    @Override
    public int getPreferredHeight() {
        return Theme.on() ? Theme.buttonHeight(getFont()) : getFont().getHeight() + 8;
    }
    @Override
    protected void layout(int width, int height) {
        if (Theme.on()) {
            // the device sizes a button from its preferred (label) width even with USE_ALL_WIDTH
            setExtent(Math.min(width, getPreferredWidth() + 2 * Theme.BUTTON_PAD_X),
                    Math.min(height, getPreferredHeight()));
            return;
        }
        setExtent(Math.min(width, getPreferredWidth()),
                  Math.min(height, getPreferredHeight()));
    }
    @Override
    protected void paint(Graphics graphics) {
        int w = getWidth(), h = getHeight();
        graphics.setFont(getFont());
        if (Theme.on()) {
            boolean focus = isFocus();
            Theme.drawButton(graphics, 0, 0, w, h, focus);
            graphics.setColor(focus ? Theme.BUTTON_TEXT_FOCUS : Theme.BUTTON_TEXT);
            Theme.drawCentered(graphics, label, 0, Theme.BUTTON_PAD_TOP, w);
            graphics.setColor(themeForeground());
            return;
        }
        graphics.setColor(isFocus() ? 0x316AC5 : 0xDDDDDD);
        graphics.fillRoundRect(0, 0, w, h, 8, 8);
        graphics.setColor(0x000000);
        graphics.drawRoundRect(0, 0, w, h, 8, 8);
        graphics.setColor(isFocus() ? 0xFFFFFF : 0x000000);
        graphics.drawText(label, 0, (h - getFont().getHeight()) / 2,
                DrawStyle.HCENTER | DrawStyle.TOP, w);
    }
    @Override
    protected boolean navigationClick(int status, int time) {
        fieldChangeNotify(0);
        return true;
    }

    @Override
    public Border getBorder() {
        return Theme.on() ? new Border(6, 10, 7, 10) : new Border(2, 2, 2, 2);
    }

    @Override
    public int getPaddingLeft() { return Theme.on() ? 10 : 8; }

    @Override
    public int getPaddingRight() { return Theme.on() ? 10 : 8; }
}
