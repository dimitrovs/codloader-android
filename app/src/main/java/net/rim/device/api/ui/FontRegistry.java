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

/** Split-font registration used by the Indic font module. */
public class FontRegistry {
    private FontRegistry() {}

    /** Returns a font id. Zero is a valid id for the default face. */
    public static int loadSplitFont(String module, String name, String locale,
                                     int a, int b, int c, int d) {
        return 0;
    }
}
