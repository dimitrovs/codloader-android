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

package net.rim.device.api.ui.text;

/** Filters/converts characters typed into text fields. Identity by default. */
public class TextFilter {

    // Real RIM filter type ids (verified against 7.1 constant values).
    public static final int DEFAULT = 0;
    public static final int NUMERIC = 1;
    public static final int UPPERCASE = 2;
    public static final int LOWERCASE = 3;
    public static final int HEXADECIMAL = 4;
    public static final int INTEGER = 5;
    public static final int PHONE = 6;
    public static final int URL = 7;
    public static final int EMAIL = 8;
    public static final int PIN_ADDRESS = 9;
    public static final int SIM_PHONE = 10;
    public static final int ADN_SIM_PHONE = 10;
    public static final int FDN_SIM_PHONE = 11;
    public static final int SMS_PHONE = 12;
    public static final int DEFAULT_SMART_PHONE = 13;
    public static final int VOICEMAIL_PHONE = 14;
    public static final int REAL_NUMERIC = 15;
    public static final int FILENAME = 16;
    public static final int IP = 17;
    /** Filter ids are placed in EditField style bits at this shift (FILTER_* = id << 24). */
    public static final byte STYLE_SHIFT = 24;

    public TextFilter() {}

    public char convert(char character, int status) {
        return character;
    }

    public boolean validate(char character) {
        return true;
    }

    /** Cached filter instances ("objects are cached upon creation" per the docs). */
    private static final java.util.Hashtable<Integer, TextFilter> CACHE = new java.util.Hashtable<>();

    /**
     * Factory: returns the filter for the given type id, or null for
     * {@link #DEFAULT} or an invalid type. Also accepts the style-encoded
     * BasicEditField.FILTER_* form (id << {@link #STYLE_SHIFT}).
     */
    public static TextFilter get(int type) {
        if (type >= (1 << STYLE_SHIFT)) type >>>= STYLE_SHIFT;   // BasicEditField.FILTER_* bits
        if (type <= DEFAULT || type > IP) return null;
        Integer key = type;
        TextFilter f = CACHE.get(key);
        if (f == null) {
            f = create(type);
            if (f != null) CACHE.put(key, f);
        }
        return f;
    }

    private static TextFilter create(int type) {
        switch (type) {
            case NUMERIC: return charset("0123456789");
            case UPPERCASE: return new TextFilter() {
                public char convert(char c, int status) { return Character.toUpperCase(c); }
                public boolean validate(char c) { return c == Character.toUpperCase(c); }
            };
            case LOWERCASE: return new TextFilter() {
                public char convert(char c, int status) { return Character.toLowerCase(c); }
                public boolean validate(char c) { return c == Character.toLowerCase(c); }
            };
            case HEXADECIMAL: return charset("0123456789abcdefABCDEF");
            case INTEGER: return charset("0123456789-");
            case REAL_NUMERIC: return charset("0123456789-.");
            case PHONE:
            case SIM_PHONE:     // == ADN_SIM_PHONE
            case FDN_SIM_PHONE:
            case SMS_PHONE:
            case DEFAULT_SMART_PHONE:
            case VOICEMAIL_PHONE:
                return charset("0123456789+()-#*.,;x ");
            default:            // URL, EMAIL, PIN_ADDRESS, FILENAME, IP: permissive
                return new TextFilter() {
                    public boolean validate(char c) { return c >= ' '; }
                };
        }
    }

    private static TextFilter charset(final String ok) {
        return new TextFilter() {
            public boolean validate(char c) { return ok.indexOf(c) >= 0; }
        };
    }
}
