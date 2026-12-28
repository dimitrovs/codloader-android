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

/** Stacks child fields vertically. */
public class VerticalFieldManager extends Manager {

    public VerticalFieldManager() {
        this(0);
    }

    public VerticalFieldManager(long style) {
        super(style);
    }

    @Override
    protected void sublayout(int width, int height) {
        // first pass: lay out children top to bottom; vertical margins of
        // neighbours overlap (the larger one wins), as on the device
        int n = getFieldCount();
        int[] tops = new int[n];
        int y = 0, prevBottom = 0, maxWidth = 0;
        for (int i = 0; i < n; i++) {
            Field f = getField(i);
            y += Math.max(prevBottom, f.getMarginTop());
            int avail = Math.max(0, width - f.getMarginLeft() - f.getMarginRight());
            layoutChild(f, avail, Math.max(0, height - y));
            tops[i] = y;
            y += f.getHeight();
            prevBottom = f.getMarginBottom();
            maxWidth = Math.max(maxWidth, f.getWidth() + f.getMarginLeft() + f.getMarginRight());
        }
        y += prevBottom;
        int mw = isStyle(USE_ALL_WIDTH) ? width : Math.min(maxWidth, width);
        int mh = isStyle(USE_ALL_HEIGHT) ? height : Math.min(y, height);
        // second pass: position, honoring each child's horizontal alignment style
        // (children without an alignment style keep the historic left default)
        for (int i = 0; i < n; i++) {
            Field f = getField(i);
            long halign = f.getStyle() & Field.FIELD_HALIGN_MASK;
            int x = f.getMarginLeft();
            if ((halign & Field.FIELD_HCENTER) == Field.FIELD_HCENTER) {
                x = (mw - f.getWidth()) / 2;
            } else if ((halign & Field.FIELD_RIGHT) == Field.FIELD_RIGHT) {
                x = mw - f.getWidth() - f.getMarginRight();
            }
            setPositionChild(f, Math.max(0, x), tops[i]);
        }
        setExtent(mw, mh);
    }

    @Override
    public int getPreferredWidth() {
        int max = 0;
        for (int i = 0; i < getFieldCount(); i++) {
            max = Math.max(max, getField(i).getPreferredWidth());
        }
        return max;
    }

    @Override
    public int getPreferredHeight() {
        int sum = 0;
        for (int i = 0; i < getFieldCount(); i++) {
            sum += getField(i).getPreferredHeight();
        }
        return sum;
    }
}
