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

public class VirtualKeyboard {

    // values match the documented RIM constants (apps inline them)
    public static final int HIDE = 0;
    public static final int SHOW = 1;
    public static final int HIDE_FORCE = 2;
    public static final int SHOW_FORCE = 3;
    public static final int IGNORE = 4;
    public static final int RESTORE = 5;

    private int visibility = HIDE;

    public void setVisibility(int visibility) {
        // IGNORE/RESTORE direct the engine's focus handling; they are not a stored state
        if (visibility != IGNORE && visibility != RESTORE) this.visibility = visibility;
    }

    public int getVisibility() {
        return visibility;
    }

    public static boolean isSupported() {
        return false;
    }
}
