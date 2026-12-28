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

public class Arrays {
    private Arrays() {}

    /**
     * Surface descriptor is (Object[],Object)V — cannot grow the array, so
     * store the element into the first null slot (no-op when full).
     */
    public static void add(Object[] array, Object element) {
        if (array == null) return;
        for (int i = 0; i < array.length; i++) {
            if (array[i] == null) {
                array[i] = element;
                return;
            }
        }
    }

    /** Removes the first matching element, shifting the rest left and nulling the last slot. */
    public static void remove(Object[] array, Object object) {
        int i = getIndex(array, object);
        if (i < 0) return;
        System.arraycopy(array, i + 1, array, i, array.length - i - 1);
        array[array.length - 1] = null;
    }

    public static int getIndex(Object[] array, Object object) {
        if (array == null) return -1;
        for (int i = 0; i < array.length; i++) {
            if (object == null ? array[i] == null : object.equals(array[i])) return i;
        }
        return -1;
    }

    public static int getIndex(int[] array, int element) {
        if (array == null) return -1;
        for (int i = 0; i < array.length; i++) if (array[i] == element) return i;
        return -1;
    }

    public static int getIndex(byte[] array, byte element) {
        if (array == null) return -1;
        for (int i = 0; i < array.length; i++) if (array[i] == element) return i;
        return -1;
    }

    public static int getIndex(char[] array, char element) {
        if (array == null) return -1;
        for (int i = 0; i < array.length; i++) if (array[i] == element) return i;
        return -1;
    }

    public static int getIndex(long[] array, long element) {
        if (array == null) return -1;
        for (int i = 0; i < array.length; i++) if (array[i] == element) return i;
        return -1;
    }

    public static boolean contains(Object[] array, Object object) { return getIndex(array, object) >= 0; }

    public static boolean contains(int[] array, int element) { return getIndex(array, element) >= 0; }

    public static boolean contains(byte[] array, byte element) { return getIndex(array, element) >= 0; }

    public static boolean contains(char[] array, char element) { return getIndex(array, element) >= 0; }

    public static boolean contains(long[] array, long element) { return getIndex(array, element) >= 0; }

    public static boolean equals(byte[] a, byte[] a2) { return java.util.Arrays.equals(a, a2); }

    public static boolean equals(char[] a, char[] a2) { return java.util.Arrays.equals(a, a2); }

    public static boolean equals(int[] a, int[] a2) { return java.util.Arrays.equals(a, a2); }

    public static boolean equals(long[] a, long[] a2) { return java.util.Arrays.equals(a, a2); }

    public static boolean equals(short[] a, short[] a2) { return java.util.Arrays.equals(a, a2); }

    public static boolean equals(Object[] a, Object[] a2) { return java.util.Arrays.equals(a, a2); }

    public static boolean equals(byte[] a, int aOffset, byte[] a2, int a2Offset, int length) {
        if (a == null || a2 == null) return a == a2;
        if (aOffset + length > a.length || a2Offset + length > a2.length) return false;
        for (int i = 0; i < length; i++) if (a[aOffset + i] != a2[a2Offset + i]) return false;
        return true;
    }

    public static boolean equals(char[] a, int aOffset, char[] a2, int a2Offset, int length) {
        if (a == null || a2 == null) return a == a2;
        if (aOffset + length > a.length || a2Offset + length > a2.length) return false;
        for (int i = 0; i < length; i++) if (a[aOffset + i] != a2[a2Offset + i]) return false;
        return true;
    }

    public static void fill(boolean[] array, boolean element) { java.util.Arrays.fill(array, element); }

    public static void fill(byte[] array, byte element) { java.util.Arrays.fill(array, element); }

    public static void fill(char[] array, char element) { java.util.Arrays.fill(array, element); }

    public static void fill(int[] array, int element) { java.util.Arrays.fill(array, element); }

    public static void fill(long[] array, long element) { java.util.Arrays.fill(array, element); }

    public static void fill(short[] array, short element) { java.util.Arrays.fill(array, element); }

    // RIM's range variants take (offset, length), not (from, to)
    public static void fill(boolean[] array, boolean element, int offset, int length) { java.util.Arrays.fill(array, offset, offset + length, element); }

    public static void fill(byte[] array, byte element, int offset, int length) { java.util.Arrays.fill(array, offset, offset + length, element); }

    public static void fill(char[] array, char element, int offset, int length) { java.util.Arrays.fill(array, offset, offset + length, element); }

    public static void fill(int[] array, int element, int offset, int length) { java.util.Arrays.fill(array, offset, offset + length, element); }

    public static void fill(long[] array, long element, int offset, int length) { java.util.Arrays.fill(array, offset, offset + length, element); }

    public static void fill(short[] array, short element, int offset, int length) { java.util.Arrays.fill(array, offset, offset + length, element); }

    public static void zero(byte[] array) { java.util.Arrays.fill(array, (byte) 0); }

    public static void zero(char[] array) { java.util.Arrays.fill(array, (char) 0); }

    public static void zero(int[] array) { java.util.Arrays.fill(array, 0); }

    public static void zero(long[] array) { java.util.Arrays.fill(array, 0L); }

    public static void zero(short[] array) { java.util.Arrays.fill(array, (short) 0); }

    public static boolean[] copy(boolean[] array) { return array == null ? null : array.clone(); }

    public static byte[] copy(byte[] array) { return array == null ? null : array.clone(); }

    public static char[] copy(char[] array) { return array == null ? null : array.clone(); }

    public static int[] copy(int[] array) { return array == null ? null : array.clone(); }

    public static long[] copy(long[] array) { return array == null ? null : array.clone(); }

    public static short[] copy(short[] array) { return array == null ? null : array.clone(); }

    public static boolean[] copy(boolean[] array, int offset, int length) {
        boolean[] out = new boolean[length];
        System.arraycopy(array, offset, out, 0, length);
        return out;
    }

    public static byte[] copy(byte[] array, int offset, int length) {
        byte[] out = new byte[length];
        System.arraycopy(array, offset, out, 0, length);
        return out;
    }

    public static char[] copy(char[] array, int offset, int length) {
        char[] out = new char[length];
        System.arraycopy(array, offset, out, 0, length);
        return out;
    }

    public static int[] copy(int[] array, int offset, int length) {
        int[] out = new int[length];
        System.arraycopy(array, offset, out, 0, length);
        return out;
    }

    public static long[] copy(long[] array, int offset, int length) {
        long[] out = new long[length];
        System.arraycopy(array, offset, out, 0, length);
        return out;
    }

    public static short[] copy(short[] array, int offset, int length) {
        short[] out = new short[length];
        System.arraycopy(array, offset, out, 0, length);
        return out;
    }

    public static void sort(int[] a, int fromIndex, int toIndex) { java.util.Arrays.sort(a, fromIndex, toIndex); }

    public static void sort(long[] a, int fromIndex, int toIndex) { java.util.Arrays.sort(a, fromIndex, toIndex); }

    public static int binarySearch(int[] a, int key) { return java.util.Arrays.binarySearch(a, key); }

    public static int binarySearch(int[] a, int key, int fromIndex, int toIndex) {
        return java.util.Arrays.binarySearch(a, fromIndex, toIndex, key);
    }

    public static int binarySearch(long[] a, long key, int fromIndex, int toIndex) {
        return java.util.Arrays.binarySearch(a, fromIndex, toIndex, key);
    }

    public static int binarySearch(short[] a, short key) { return java.util.Arrays.binarySearch(a, key); }
}
