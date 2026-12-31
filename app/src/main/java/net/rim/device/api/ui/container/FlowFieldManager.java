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

/** Places children left to right and wraps to the next row. */
public class FlowFieldManager extends Manager {
    public FlowFieldManager(long style) {
        super(style);
    }

    @Override
    protected void sublayout(int width, int height) {
        int x = 0;
        int y = 0;
        int rowHeight = 0;
        int usedWidth = 0;
        int limit = width > 0 ? width : Integer.MAX_VALUE;
        for (int i = 0; i < getFieldCount(); i++) {
            Field f = getField(i);
            layoutChild(f, limit, Math.max(0, height - y));
            if (x > 0 && x + f.getWidth() > limit) {
                x = 0;
                y += rowHeight;
                rowHeight = 0;
            }
            setPositionChild(f, x, y);
            x += f.getWidth();
            rowHeight = Math.max(rowHeight, f.getHeight());
            usedWidth = Math.max(usedWidth, x);
        }
        int extentW = width > 0 ? width : usedWidth;
        setExtent(extentW, y + rowHeight);
    }
}
