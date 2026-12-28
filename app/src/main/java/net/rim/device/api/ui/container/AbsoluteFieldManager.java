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

/** Lays out child fields at explicitly assigned positions. */
public class AbsoluteFieldManager extends Manager {

    public AbsoluteFieldManager() {
        this(0);
    }

    public AbsoluteFieldManager(long style) {
        super(style);
    }

    /** Add a field at an explicit position. */
    public void add(Field field, int x, int y) {
        add(field);
        setPositionChild(field, x, y);
    }

    /** Insert a field at an explicit position. */
    public void insert(Field field, int index, int x, int y) {
        insert(field, index);
        setPositionChild(field, x, y);
    }

    /** Reposition a child; the position persists across layout passes. */
    public void setPosChild(Field field, int x, int y) {
        setPositionChild(field, x, y);
        invalidate();
    }

    @Override
    public int getPreferredWidth() { return net.rim.device.api.system.Display.getWidth(); }

    @Override
    public int getPreferredHeight() { return net.rim.device.api.system.Display.getHeight(); }

    @Override
    protected void sublayout(int width, int height) {
        int maxX = 0, maxY = 0;
        for (int i = 0; i < getFieldCount(); i++) {
            Field f = getField(i);
            int fx = f.getLeft(), fy = f.getTop();
            layoutChild(f, Math.max(0, width - fx), Math.max(0, height - fy));
            setPositionChild(f, fx, fy); // keep assigned position
            maxX = Math.max(maxX, fx + f.getWidth());
            maxY = Math.max(maxY, fy + f.getHeight());
        }
        setExtent(Math.min(maxX, width), Math.min(maxY, height));
    }
}
