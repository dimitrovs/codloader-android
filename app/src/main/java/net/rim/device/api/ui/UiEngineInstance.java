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

package net.rim.device.api.ui;

public class UiEngineInstance {
    // values match Display.DIRECTION_* (apps inline them)
    public static final int DIRECTION_NORTH = 1;
    public static final int DIRECTION_EAST = 2;
    public static final int DIRECTION_WEST = 8;
    public static final int DIRECTION_LANDSCAPE = 16;
    public static final int DIRECTION_PORTRAIT = 32;

    public void setAcceptableDirections(int directions) {}
    public boolean addDisplayDirectionListener(DisplayDirectionListener listener) { return true; }
    public boolean removeDisplayDirectionListener(DisplayDirectionListener listener) { return true; }
    public int getDisplayDirection() { return DIRECTION_NORTH; }
}
