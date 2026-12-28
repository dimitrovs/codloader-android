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

/** Low-level touchscreen capability probe. */
public final class Touchscreen {

    private Touchscreen() {}

    /**
     * The emulated 9930 has a touchscreen, and apps draw their touch
     * affordances accordingly (as on the simulator). The runtime does not
     * generate {@link TouchEvent}s yet; trackpad and keys still drive the app.
     */
    public static boolean isSupported() {
        return true;
    }
}
