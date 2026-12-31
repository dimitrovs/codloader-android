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

package com.sun.cldc.i18n.j2me;

/** Stand-in for the CLDC text-processing table the Shift-JIS loader registers. */
public class TextProcessingRegistry {
    private TextProcessingRegistry() {}

    /**
     * The translated loader treats a true result as a completed registration.
     * The bytes stay in the calling module; this only lets that call return.
     */
    public static boolean loadTextProcessingData(String module, String name, int offset,
                                                 String locale, int kind, int flags, String extra) {
        return true;
    }
}
