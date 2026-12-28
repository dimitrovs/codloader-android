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

package net.rim.device.api.util;

public class MathUtilities {
    private MathUtilities() {}

    public static int round(float f) { return Math.round(f); }

    public static long round(double d) { return Math.round(d); }

    public static double sqrt(double d) { return Math.sqrt(d); }

    public static double pow(double x, double y) { return Math.pow(x, y); }

    public static double log(double d) { return Math.log(d); }

    public static double exp(double x) { return Math.exp(x); }

    public static double acos(double x) { return Math.acos(x); }

    public static double asin(double x) { return Math.asin(x); }

    public static double atan(double x) { return Math.atan(x); }

    public static double atan2(double y, double x) { return Math.atan2(y, x); }

    /** Returns x * 2^exp. */
    public static double ldexp(double x, int exp) { return Math.scalb(x, exp); }

    /** Log base 2 of the unsigned value, rounded down; 0 and 1 both yield 0. */
    public static int log2(int value) {
        return value == 0 ? 0 : 31 - Integer.numberOfLeadingZeros(value);
    }

    /** Log base 2 of the unsigned value, rounded down; 0 and 1 both yield 0. */
    public static int log2(long value) {
        return value == 0 ? 0 : 63 - Long.numberOfLeadingZeros(value);
    }

    public static int clamp(int low, int value, int high) {
        if (low > high) throw new IllegalArgumentException();
        return value < low ? low : value > high ? high : value;
    }

    public static long clamp(long low, long value, long high) {
        if (low > high) throw new IllegalArgumentException();
        return value < low ? low : value > high ? high : value;
    }

    public static float clamp(float low, float value, float high) {
        if (low > high) throw new IllegalArgumentException();
        return value < low ? low : value > high ? high : value;
    }

    public static double clamp(double low, double value, double high) {
        if (low > high) throw new IllegalArgumentException();
        return value < low ? low : value > high ? high : value;
    }

    /** The opposite of clamp: below the lower bound yields the upper bound and vice versa. */
    public static int wrap(int low, int value, int high) {
        return value < low ? high : value > high ? low : value;
    }

    /** The opposite of clamp: below the lower bound yields the upper bound and vice versa. */
    public static long wrap(long low, long value, long high) {
        return value < low ? high : value > high ? low : value;
    }

    /** The opposite of clamp: below the lower bound yields the upper bound and vice versa. */
    public static float wrap(float low, float value, float high) {
        return value < low ? high : value > high ? low : value;
    }
}
