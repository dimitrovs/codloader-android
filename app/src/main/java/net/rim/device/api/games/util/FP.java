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

package net.rim.device.api.games.util;

import net.rim.device.api.ui.XYPoint;

/** 16.16 fixed-point math helpers. */
public class FP {
    private FP() {}

    public static int toFP(int v) { return v << 16; }

    public static int toInt(int fp) { return fp >> 16; }

    public static int round(int fp) { return (fp + 0x8000) >> 16; }

    public static int mul(int a, int b) { return (int) (((long) a * b) >> 16); }

    public static int div(int a, int b) { return (int) (((long) a << 16) / b); }

    public static int sqrt(int fp) {
        return (int) (Math.sqrt(fp / 65536.0) * 65536.0);
    }

    /**
     * Intersection of segments (x1,y1)-(x2,y2) and (x3,y3)-(x4,y4), all in
     * 16.16 fixed point. Stores the intersection point (fixed point) into
     * {@code out} and returns true when the segments cross.
     */
    public static boolean intersectionXY(int x1, int y1, int x2, int y2,
                                         int x3, int y3, int x4, int y4,
                                         XYPoint out) {
        double d1x = (double) x2 - x1, d1y = (double) y2 - y1;
        double d2x = (double) x4 - x3, d2y = (double) y4 - y3;
        double denom = d1x * d2y - d1y * d2x;
        if (denom == 0.0) return false; // parallel or degenerate
        double sx = (double) x3 - x1, sy = (double) y3 - y1;
        double t = (sx * d2y - sy * d2x) / denom;
        double u = (sx * d1y - sy * d1x) / denom;
        if (t < 0.0 || t > 1.0 || u < 0.0 || u > 1.0) return false;
        if (out != null) {
            out.x = (int) Math.rint(x1 + t * d1x);
            out.y = (int) Math.rint(y1 + t * d1y);
        }
        return true;
    }
}
