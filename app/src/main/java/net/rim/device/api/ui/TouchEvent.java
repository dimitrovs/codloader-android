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

public class TouchEvent {
    // values match the documented RIM constants (apps inline them)
    public static final int CANCEL = 0;
    public static final int GESTURE = 1;
    public static final int DOWN = 13569;
    public static final int UP = 13570;
    public static final int MOVE = 13571;
    public static final int CLICK = 13573;
    public static final int UNCLICK = 13574;

    private final int event, x1, y1, time;

    public TouchEvent(int event, int x, int y) {
        this(event, x, y, 0);
    }

    public TouchEvent(int event, int x, int y, int time) {
        this.event = event; this.x1 = x; this.y1 = y; this.time = time;
    }

    // touchPoint is 1 or 2 (first/second finger); -1 = no such touch point
    public int getEvent() { return event; }
    public int getGlobalX(int touchPoint) { return touchPoint == 1 ? x1 : -1; }
    public int getGlobalY(int touchPoint) { return touchPoint == 1 ? y1 : -1; }
    public int getX(int touchPoint) { return touchPoint == 1 ? x1 : -1; }
    public int getY(int touchPoint) { return touchPoint == 1 ? y1 : -1; }
    public int getTime() { return time; }

    /** Proxy-lifetime check; our events are plain values, always usable. */
    public boolean isValid() { return true; }

    // move-point history is not recorded by the runtime
    public int getMovePointsSize() { return 0; }
    public void getMovePoints(int touchPoint, int[] x, int[] y, int[] time) {}
}
