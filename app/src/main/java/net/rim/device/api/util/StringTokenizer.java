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

public class StringTokenizer {
    private final java.util.StringTokenizer impl;

    public StringTokenizer(String str) {
        impl = new java.util.StringTokenizer(str);
    }

    public StringTokenizer(String str, char delim) {
        impl = new java.util.StringTokenizer(str, String.valueOf(delim));
    }

    public StringTokenizer(String str, String delim) {
        impl = new java.util.StringTokenizer(str, delim);
    }

    public boolean hasMoreTokens() { return impl.hasMoreTokens(); }

    public String nextToken() { return impl.nextToken(); }

    public int countTokens() { return impl.countTokens(); }
}
