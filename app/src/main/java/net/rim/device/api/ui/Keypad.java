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

public class Keypad {

    // values match the documented RIM constants (apps inline them)
    public static final int KEY_BACKSPACE = 8;
    public static final int KEY_ENTER = 10;
    public static final int KEY_SEND = 17;
    public static final int KEY_END = 18;
    public static final int KEY_CONVENIENCE_1 = 19;
    public static final int KEY_MIDDLE = 19;
    public static final int KEY_NEXT = 20;
    public static final int KEY_APPLICATION = 21;
    public static final int KEY_CONVENIENCE_2 = 21;
    public static final int KEY_ESCAPE = 27;
    public static final int KEY_SPACE = 32;
    public static final int KEY_DELETE = 127;
    public static final int KEY_SHIFT_RIGHT = 256;
    public static final int KEY_ALT = 257;
    public static final int KEY_SHIFT_LEFT = 258;
    public static final int KEY_BACKLIGHT = 259;
    public static final int KEY_SHIFT_X = 261;
    public static final int KEY_SPEAKERPHONE = 273;
    public static final int KEY_VOLUME_UP = 4096;
    public static final int KEY_VOLUME_DOWN = 4097;
    public static final int KEY_MENU = 4098;
    public static final int KEY_LOCK = 4099;
    public static final int KEY_FORWARD = 4100;
    public static final int KEY_BACKWARD = 4101;

    /** Extract the key code from a packed keycode-and-status value (key in the high 16 bits). */
    public static int key(int keycodeAndStatus) {
        return keycodeAndStatus >>> 16;
    }

    public static int status(int keycodeAndStatus) {
        return keycodeAndStatus & 0xFFFF;
    }

    /** Pack a key code and status the way keyDown/keyUp receive them. */
    public static int keycode(int key, int status) {
        return key << 16 | (status & 0xFFFF);
    }
}
