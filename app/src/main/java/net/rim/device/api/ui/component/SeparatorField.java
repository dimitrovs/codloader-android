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
import net.rim.device.api.ui.Theme;

/** A horizontal (or, with LINE_VERTICAL, vertical) rule. */
public class SeparatorField extends Field {

    // values match the documented RIM constants (apps inline them)
    public static final long LINE_HORIZONTAL = 1L << 16;
    public static final long LINE_VERTICAL = 2L << 16;
    public static final long LINE_MASK = 3L << 16;

    public SeparatorField() {
        this(0);
    }

    public SeparatorField(long style) {
        super(style);
    }

    private boolean vertical() {
        return (getStyle() & LINE_MASK) == LINE_VERTICAL;
    }

    /** Offset of the separator line within the field. */
    protected int getLinePosition() {
        if (Theme.on()) return 1;   // a 3 px field with the rule in the middle
        return (vertical() ? getWidth() : getHeight()) / 2;
    }

    @Override
    public void setMargin(int top, int right, int bottom, int left) {
        super.setMargin(top, right, bottom, left);
    }

    @Override
    public int getPreferredWidth() { return vertical() ? 2 : super.getPreferredWidth(); }

    @Override
    public int getPreferredHeight() { return vertical() ? super.getPreferredHeight() : 2; }

    @Override
    protected void layout(int width, int height) {
        int t = Theme.on() ? 3 : 2;
        if (vertical()) setExtent(Math.min(width, t), height);
        else setExtent(width, Math.min(height, t));
    }

    @Override
    protected void paint(Graphics graphics) {
        int saved = graphics.getColor();
        graphics.setColor(Theme.on() ? Theme.SEPARATOR : 0x808080);
        int p = getLinePosition();
        if (vertical()) graphics.drawLine(p, 0, p, getHeight() - 1);
        else graphics.drawLine(0, p, getWidth() - 1, p);
        graphics.setColor(saved);
    }

    /** Documented form: a string of 20 dashes. */
    @Override
    public String toString() {
        return "--------------------";
    }
}
