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

public class Trackball {

    // values match the documented RIM constants (apps inline them)
    public static final int FILTER_XY_SNAP = 1;
    public static final int FILTER_NO_TIME_WINDOW = 2;
    public static final int FILTER_ACCELERATION = 4;
    public static final int FILTER_DEFAULT = -1;
    public static final int SENSITIVITY_OFF = 0;
    public static final int SENSITIVITY_UNSET = Integer.MAX_VALUE;

    private static int sensitivityX = SENSITIVITY_UNSET;
    private static int sensitivityY = SENSITIVITY_UNSET;
    private static int filter = FILTER_DEFAULT;

    public static boolean isSupported() {
        return true;
    }

    /** Navigation is emulated via the optical-trackpad-style event path (9930 target). */
    public static boolean isOpticalSupported() { return true; }

    public static void setSensitivityX(int sensitivity) { sensitivityX = sensitivity; }
    public static void setSensitivityY(int sensitivity) { sensitivityY = sensitivity; }
    public static int getSensitivityX() { return sensitivityX; }
    public static int getSensitivityY() { return sensitivityY; }
    public static int getSensitivityXForSystem() { return 100; }   // nominal percentage
    public static int getSensitivityYForSystem() { return 100; }

    /** Documented as "the integer 10". */
    public static int getSensitivityIncrement() { return 10; }

    public static void setFilter(int f) { filter = f; }
    public static int getFilter() { return filter; }
    public static int getFilterForSystem() { return 0; }   // no movement filters applied

    public static boolean isFeedbackAudibleForSystem() { return false; }
}
