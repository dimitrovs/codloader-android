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

package net.rim.device.api.ui.container;

import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.Manager;

/** Lays out child fields left-to-right. */
public class HorizontalFieldManager extends Manager {

    // value matches the documented RIM constant (apps inline it)
    public static final int LOCALE_AWARE_LAYOUT = 1 << 21;

    public HorizontalFieldManager() {
        this(0);
    }

    public HorizontalFieldManager(long style) {
        super(style);
    }

    @Override
    protected void sublayout(int width, int height) {
        // first pass: lay out children left to right; horizontal margins of
        // neighbours overlap (the larger one wins)
        int n = getFieldCount();
        int[] lefts = new int[n];
        int x = 0, prevRight = 0, maxHeight = 0;
        for (int i = 0; i < n; i++) {
            Field f = getField(i);
            x += Math.max(prevRight, f.getMarginLeft());
            int avail = Math.max(0, height - f.getMarginTop() - f.getMarginBottom());
            layoutChild(f, Math.max(0, width - x), avail);
            lefts[i] = x;
            x += f.getWidth();
            prevRight = f.getMarginRight();
            maxHeight = Math.max(maxHeight, f.getHeight() + f.getMarginTop() + f.getMarginBottom());
        }
        x += prevRight;
        int mw = isStyle(USE_ALL_WIDTH) ? width : Math.min(x, width);
        int mh = isStyle(USE_ALL_HEIGHT) ? height : Math.min(maxHeight, height);
        // second pass: position, honoring each child's vertical alignment style
        // (children without an alignment style keep the historic top default)
        for (int i = 0; i < n; i++) {
            Field f = getField(i);
            long valign = f.getStyle() & Field.FIELD_VALIGN_MASK;
            int y = f.getMarginTop();
            if (valign == Field.FIELD_VCENTER) {
                y = (mh - f.getHeight()) / 2;
            } else if (valign == Field.FIELD_BOTTOM) {
                y = mh - f.getHeight() - f.getMarginBottom();
            }
            setPositionChild(f, lefts[i], Math.max(0, y));
        }
        setExtent(mw, mh);
    }

    @Override
    public int getPreferredWidth() {
        int sum = 0;
        for (int i = 0; i < getFieldCount(); i++) {
            sum += getField(i).getPreferredWidth();
        }
        return sum;
    }

    @Override
    public int getPreferredHeight() {
        int max = 0;
        for (int i = 0; i < getFieldCount(); i++) {
            max = Math.max(max, getField(i).getPreferredHeight());
        }
        return max;
    }
}
