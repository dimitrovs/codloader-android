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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Parser for BlackBerry .crb compiled resource bundles.
 *
 * Layout: "cr" header, gzip blob (find 1F 8B) or uncompressed table starting
 * at offset 10; the table layout is described at {@link #parseTable}. Data
 * that does not fit it is parsed the older way: string entries by framing,
 * ids by walking back from the first.
 */
public final class Crb {

    public static Map<Integer, String> parse(byte[] crb) {
        try {
            byte[] dec = payload(crb);
            if (dec == null) return Map.of();
            Map<Integer, String> table = parseTable(dec, null);
            if (table != null) return table;
            // entries: 's', 0x00, u2-LE length, UTF-8 bytes
            int s0 = -1;
            for (int i = 4; i + 4 <= dec.length; i++) {
                if (dec[i] == 's' && dec[i + 1] == 0 && chainLength(dec, i) >= 3) {
                    s0 = i;
                    break;
                }
            }
            if (s0 < 0) return Map.of();
            List<String> strings = new ArrayList<>();
            int p = s0;
            while (p + 4 <= dec.length && dec[p] == 's' && dec[p + 1] == 0) {
                int len = (dec[p + 2] & 0xFF) | ((dec[p + 3] & 0xFF) << 8);
                if (p + 4 + len > dec.length) break;
                strings.add(new String(dec, p + 4, len, java.nio.charset.StandardCharsets.UTF_8));
                p += 4 + len;
            }
            int count = strings.size();
            Map<Integer, String> out = new LinkedHashMap<>();
            int idsStart = s0 - count * 2 - count * 4;
            if (idsStart >= 0) {
                for (int i = 0; i < count; i++) {
                    int id = ((dec[idsStart + i * 4] & 0xFF) << 24) | ((dec[idsStart + i * 4 + 1] & 0xFF) << 16)
                           | ((dec[idsStart + i * 4 + 2] & 0xFF) << 8) | (dec[idsStart + i * 4 + 3] & 0xFF);
                    out.put(id, strings.get(i));
                }
            } else {
                for (int i = 0; i < count; i++) out.put(i + 1, strings.get(i));
            }
            return out;
        } catch (Exception e) {
            System.err.println("[codloader] crb parse failed: " + e);
            return Map.of();
        }
    }

    /** String arrays of a bundle (resource id to its strings), for getStringArray. */
    public static Map<Integer, String[]> parseArrays(byte[] crb) {
        try {
            byte[] dec = payload(crb);
            if (dec == null) return Map.of();
            Map<Integer, String[]> arrays = new LinkedHashMap<>();
            parseTable(dec, arrays);
            return arrays;
        } catch (Exception e) {
            return Map.of();
        }
    }

    /** Extract the bundle payload from a gzip-wrapped or uncompressed .crb blob. */
    private static byte[] payload(byte[] crb) throws IOException {
        if (crb == null) return null;
        if (crb.length >= 12 && crb[0] == 'c' && crb[1] == 'r') {
            if (crb[10] == 0x1F && crb[11] == (byte) 0x8B) return gunzip(crb, 10);
            byte[] slice = Arrays.copyOfRange(crb, 10, crb.length);
            if (fitsTable(slice)) return slice;
        }
        int gz = indexOf(crb, (byte) 0x1F, (byte) 0x8B);
        return gz >= 0 ? gunzip(crb, gz) : null;
    }

    private static boolean fitsTable(byte[] dec) {
        int p = 13;
        if (dec.length < p + 4) return false;
        int count = u2(dec, p);
        int offs = p + 2 + count * 4, base = offs + (count + 1) * 2;
        return count > 0 && base <= dec.length && base + u2(dec, offs + count * 2) == dec.length;
    }

    /**
     * The full layout: 5 bytes of locale ("en", 0, country), the 8-byte bundle
     * id, u2-BE count, count u4-BE resource ids, count+1 u2-BE offsets into
     * the entry area (the last is its length), then the entries. A string is
     * 's', u2-BE byte length, u1 encoding (0 ISO-8859-1, 1 UTF-8), bytes; an
     * array is '[', 's', u2-BE count and that many strings without the 's'.
     * Returns null when the data does not fit this layout.
     */
    private static Map<Integer, String> parseTable(byte[] dec, Map<Integer, String[]> arrays) {
        if (!fitsTable(dec)) return null;
        int p = 13;
        int count = u2(dec, p);
        p += 2;
        int ids = p, offs = p + count * 4, base = offs + (count + 1) * 2;
        Map<Integer, String> out = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            int id = (u2(dec, ids + i * 4) << 16) | u2(dec, ids + i * 4 + 2);
            int e = base + u2(dec, offs + i * 2);
            if (e >= dec.length) return null;
            if (dec[e] == 's') {
                if (e + 4 > dec.length) return null;
                out.put(id, string(dec, e + 1));
            } else if (dec[e] == '[' && e + 4 <= dec.length && dec[e + 1] == 's') {
                int n = u2(dec, e + 2), q = e + 4;
                String[] items = new String[n];
                for (int k = 0; k < n; k++) {
                    if (q + 3 > dec.length) return null;
                    items[k] = string(dec, q);
                    q += 3 + u2(dec, q);
                }
                if (arrays != null) arrays.put(id, items);
            }
        }
        return out;
    }

    private static int u2(byte[] b, int p) { return ((b[p] & 0xFF) << 8) | (b[p + 1] & 0xFF); }

    private static String string(byte[] dec, int p) {
        int len = Math.min(u2(dec, p), dec.length - p - 3);
        return new String(dec, p + 3, len, dec[p + 2] == 0
                ? java.nio.charset.StandardCharsets.ISO_8859_1 : java.nio.charset.StandardCharsets.UTF_8);
    }

    private static int chainLength(byte[] dec, int start) {
        int n = 0, p = start;
        while (p + 4 <= dec.length && dec[p] == 's' && dec[p + 1] == 0) {
            int len = (dec[p + 2] & 0xFF) | ((dec[p + 3] & 0xFF) << 8);
            if (p + 4 + len > dec.length) break;
            p += 4 + len;
            n++;
        }
        return (p == dec.length) ? n : 0;
    }

    private static int indexOf(byte[] a, byte b0, byte b1) {
        for (int i = 0; i + 1 < a.length; i++) {
            if (a[i] == b0 && a[i + 1] == b1) return i;
        }
        return -1;
    }

    private static byte[] gunzip(byte[] data, int off) throws IOException {
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(data, off, data.length - off))) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        }
    }

    private Crb() {}
}
