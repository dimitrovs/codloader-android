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

package dev.codloader.runtime;

import java.util.HashMap;
import java.util.Map;

/** Runtime support for translated code. */
public final class Rt {

    /** The classloader holding translated app classes (set by Launcher). */
    public static volatile ClassLoader appLoader;

    private static final Map<String, byte[]> blobs = new HashMap<>();
    private static final Map<String, String[]> stringArrays = new HashMap<>();

    public static void registerBlob(String key, byte[] data) { blobs.put(key, data); }
    public static void registerStrings(String key, String[] data) { stringArrays.put(key, data); }

    private static byte[] blob(String key) {
        byte[] b = blobs.get(key);
        if (b == null) throw new IllegalStateException("no array blob " + key);
        return b;
    }

    public static boolean[] arrayZ(String key) {
        byte[] b = blob(key);
        boolean[] a = new boolean[b.length];
        for (int i = 0; i < b.length; i++) a[i] = b[i] != 0;
        return a;
    }

    public static byte[] arrayB(String key) {
        return blob(key).clone();
    }

    public static char[] arrayC(String key) {
        byte[] b = blob(key);
        char[] a = new char[b.length / 2];
        for (int i = 0; i < a.length; i++) a[i] = (char) ((b[i * 2] & 0xFF) | ((b[i * 2 + 1] & 0xFF) << 8));
        return a;
    }

    public static short[] arrayS(String key) {
        byte[] b = blob(key);
        short[] a = new short[b.length / 2];
        for (int i = 0; i < a.length; i++) a[i] = (short) ((b[i * 2] & 0xFF) | ((b[i * 2 + 1] & 0xFF) << 8));
        return a;
    }

    public static int[] arrayI(String key) {
        byte[] b = blob(key);
        int[] a = new int[b.length / 4];
        for (int i = 0; i < a.length; i++) {
            a[i] = (b[i*4] & 0xFF) | ((b[i*4+1] & 0xFF) << 8) | ((b[i*4+2] & 0xFF) << 16) | ((b[i*4+3] & 0xFF) << 24);
        }
        return a;
    }

    public static long[] arrayJ(String key) {
        byte[] b = blob(key);
        long[] a = new long[b.length / 8];
        for (int i = 0; i < a.length; i++) {
            long v = 0;
            for (int j = 7; j >= 0; j--) v = (v << 8) | (b[i * 8 + j] & 0xFF);
            a[i] = v;
        }
        return a;
    }

    public static String[] arrayStr(String key) {
        String[] s = stringArrays.get(key);
        if (s == null) throw new IllegalStateException("no string array " + key);
        return s.clone();
    }

    public static Error halt() {
        return new Error("RIM halt instruction executed");
    }

    // ---- float/double ops over raw int/long bit slots (RIM value model) ----

    private static float f(int v) { return Float.intBitsToFloat(v); }
    private static int f(float v) { return Float.floatToRawIntBits(v); }
    private static double d(long v) { return Double.longBitsToDouble(v); }
    private static long d(double v) { return Double.doubleToRawLongBits(v); }

    public static int fadd(int a, int b) { return f(f(a) + f(b)); }
    public static int fsub(int a, int b) { return f(f(a) - f(b)); }
    public static int fmul(int a, int b) { return f(f(a) * f(b)); }
    public static int fdiv(int a, int b) { return f(f(a) / f(b)); }
    public static int frem(int a, int b) { return f(f(a) % f(b)); }
    public static int fneg(int a) { return f(-f(a)); }
    public static long dadd(long a, long b) { return d(d(a) + d(b)); }
    public static long dsub(long a, long b) { return d(d(a) - d(b)); }
    public static long dmul(long a, long b) { return d(d(a) * d(b)); }
    public static long ddiv(long a, long b) { return d(d(a) / d(b)); }
    public static long drem(long a, long b) { return d(d(a) % d(b)); }
    public static long dneg(long a) { return d(-d(a)); }
    public static int i2f(int a) { return f((float) a); }
    public static long i2d(int a) { return d((double) a); }
    public static int l2f(long a) { return f((float) a); }
    public static long l2d(long a) { return d((double) a); }
    public static int f2i(int a) { return (int) f(a); }
    public static long f2l(int a) { return (long) f(a); }
    public static long f2d(int a) { return d((double) f(a)); }
    public static int d2i(long a) { return (int) d(a); }
    public static long d2l(long a) { return (long) d(a); }
    public static int d2f(long a) { return f((float) d(a)); }
    public static int fcmpl(int a, int b) { float x = f(a), y = f(b); return x > y ? 1 : x == y ? 0 : x < y ? -1 : -1; }
    public static int fcmpg(int a, int b) { float x = f(a), y = f(b); return x > y ? 1 : x == y ? 0 : x < y ? -1 : 1; }
    public static int dcmpl(long a, long b) { double x = d(a), y = d(b); return x > y ? 1 : x == y ? 0 : x < y ? -1 : -1; }
    public static int dcmpg(long a, long b) { double x = d(a), y = d(b); return x > y ? 1 : x == y ? 0 : x < y ? -1 : 1; }

    private Rt() {}
}
