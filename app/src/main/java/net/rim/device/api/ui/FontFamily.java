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

import java.util.HashMap;
import java.util.Map;

public class FontFamily {

    public static final int SCALABLE_FONT = 1;
    public static final int BITMAP_FONT = 2;

    private static final Map<String, FontFamily> cache = new HashMap<>();

    private final String name;

    private FontFamily(String name) {
        this.name = name;
    }

    /** Never actually throws; unknown family names map to the default font family. */
    public static synchronized FontFamily forName(String name) throws ClassNotFoundException {
        String key = name == null ? "" : name;
        return cache.computeIfAbsent(key, FontFamily::new);
    }

    public String getName() {
        return name;
    }

    public Font getFont(int style, int height) {
        return Font.create(name == null || name.isEmpty() ? "BBAlpha Sans" : name, style, height);
    }

    public Font getFont(int style, int height, int units) {
        return getFont(style, Ui.convertSize(height, units, Ui.UNITS_px));
    }
}
