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

package dev.codloader.cod;

/** Little-endian cursor over a byte array. */
final class ByteReader {
    final byte[] data;
    int pos;

    ByteReader(byte[] data, int pos) {
        this.data = data;
        this.pos = pos;
    }

    int u1() { return data[pos++] & 0xFF; }
    int s1() { return data[pos++]; }

    int u2() {
        int v = (data[pos] & 0xFF) | ((data[pos + 1] & 0xFF) << 8);
        pos += 2;
        return v;
    }

    int s2() { return (short) u2(); }

    int s4() {
        int v = (data[pos] & 0xFF) | ((data[pos + 1] & 0xFF) << 8)
              | ((data[pos + 2] & 0xFF) << 16) | ((data[pos + 3] & 0xFF) << 24);
        pos += 4;
        return v;
    }

    long s8() {
        long lo = s4() & 0xFFFFFFFFL;
        long hi = s4() & 0xFFFFFFFFL;
        return lo | (hi << 32);
    }

    /** LEB128-style varint (rapc readUnsignedShort1). */
    int varint() {
        int v = 0, shift = 0, b;
        do {
            b = u1();
            v |= (b & 0x7F) << shift;
            shift += 7;
        } while ((b & 0x80) != 0);
        return v;
    }

    /** Skip zero padding up to an n-byte boundary (n power of two). */
    void align(int n) {
        int target = (pos + (n - 1)) & ~(n - 1);
        while (pos < target) {
            if (data[pos] != 0) throw new IllegalStateException("nonzero slack at " + pos);
            pos++;
        }
    }

    static int u2(byte[] d, int off) {
        return (d[off] & 0xFF) | ((d[off + 1] & 0xFF) << 8);
    }

    static int s4(byte[] d, int off) {
        return (d[off] & 0xFF) | ((d[off + 1] & 0xFF) << 8)
             | ((d[off + 2] & 0xFF) << 16) | ((d[off + 3] & 0xFF) << 24);
    }
}
