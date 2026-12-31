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

package net.rim.device.api.system;

import dev.codloader.runtime.Device;

/**
 * Display metrics for the Android handset. Pixel size is the Torch 9860
 * (480×800 portrait, 800×480 landscape); {@code CodDisplayView} scales that
 * bitmap to the phone.
 */
public class Display {
    // values match the documented RIM constants (apps inline them)
    public static final int DIRECTION_NORTH = 1;
    public static final int DIRECTION_EAST = 2;
    public static final int DIRECTION_WEST = 8;
    public static final int DIRECTION_LANDSCAPE = 16;
    public static final int DIRECTION_PORTRAIT = 32;

    public static final int ORIENTATION_SQUARE = 0;
    public static final int ORIENTATION_LANDSCAPE = 16;
    public static final int ORIENTATION_PORTRAIT = 32;

    public static final int DISPLAY_PROPERTY_REQUIRES_BACKLIGHT = 16384;
    public static final int DISPLAY_PROPERTY_NO_SUBPIXELS = 32768;

    private Display() {}

    public static int getHorizontalResolution() { return Device.WIDTH; }

    public static int getVerticalResolution() { return Device.HEIGHT; }

    public static int getWidth() { return Device.WIDTH; }

    public static int getHeight() { return Device.HEIGHT; }

    public static int getOrientation() {
        return Device.HEIGHT >= Device.WIDTH ? ORIENTATION_PORTRAIT : ORIENTATION_LANDSCAPE;
    }

    public static boolean isColor() { return true; }

    // the framebuffer is 32-bit XRGB; real OS 7 devices report 24-bit color
    public static int getNumColors() { return 1 << 24; }
}
