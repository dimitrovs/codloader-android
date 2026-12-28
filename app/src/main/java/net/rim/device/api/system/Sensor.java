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

package net.rim.device.api.system;

public class Sensor {
    // values match the documented RIM constants (apps inline them)
    public static final int HOLSTER = 1;
    public static final int FLIP = 2;
    public static final int SLIDE = 4;

    public static final int STATE_OUT_OF_HOLSTER = 0;
    public static final int STATE_IN_HOLSTER = 1;
    public static final int STATE_FLIP_OPEN = 0;
    public static final int STATE_FLIP_CLOSED = 1;
    public static final int STATE_SLIDE_OPEN = 0;
    public static final int STATE_SLIDE_CLOSED = 1;
    public static final int STATE_SLIDE_IN_TRANSITION = 2;

    private Sensor() {}

    public static void addListener(Application app, SensorListener listener, int sensorId) {}

    public static void removeListener(Application app, SensorListener listener) {}

    public static boolean isSupported(int sensorId) { return false; }

    /** The emulated 9930 has no slider; the simulator reports it as not opened. */
    public static boolean isSlideOpened() { return false; }
}
