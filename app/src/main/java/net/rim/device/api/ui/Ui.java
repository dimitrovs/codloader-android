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

public class Ui {
    // values match the documented RIM constants (apps inline them)
    public static final int UNITS_px = 0;
    public static final int UNITS_pt = 2;
    public static final int UNITS_pm = 262148;
    private static final UiEngineInstance engine = new UiEngineInstance();

    public static UiEngineInstance getUiEngineInstance() { return engine; }
    public static int convertSize(int size, int sourceUnits, int targetUnits) {
        if (sourceUnits == targetUnits) return size;
        // the 9930 panel is 287 dpi: 8 pt = 32 px
        if (sourceUnits == UNITS_pt && targetUnits == UNITS_px) return Math.round(size * 287 / 72f);
        if (sourceUnits == UNITS_px && targetUnits == UNITS_pt) return Math.round(size * 72 / 287f);
        return size;
    }
}
