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

package net.rim.device.api.ui.input;

public final class TouchscreenSettings extends InputSettings {

    // Real RIM attribute keys (verified against 7.1 constant values).
    public static final int DETECT_SWIPE = 1;
    public static final int DETECT_HOVER = 2;
    public static final int DETECT_PINCH = 4;
    public static final int DETECT_FACE_PROXIMITY = 5;
    public static final int MOVE_THRESHOLD = 16;
    public static final int SWIPE_SENSITIVITY = 17;
    public static final int HOVER_PERIOD = 18;
    public static final int TAP_INTERVAL = 19;
    public static final int TAP_TOLERANCE = 20;

    public TouchscreenSettings() {}

    public static InputSettings createEmptySet() {
        return new TouchscreenSettings();
    }
}
