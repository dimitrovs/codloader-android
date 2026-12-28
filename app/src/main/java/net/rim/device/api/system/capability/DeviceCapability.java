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

package net.rim.device.api.system.capability;

public class DeviceCapability {
    // values match the documented RIM constants (apps inline them)
    public static final int HIGH_QUALITY = 16;
    public static final int TRUE_COLOR = 32;
    public static final long TYPE_CRADLE = 5650699089815728962L;
    public static final long TYPE_KEYBOARD_PHYSICAL = -1926223020561203640L;
    public static final long TYPE_KEYBOARD_VIRTUAL = 6396246035478648134L;
    public static final long TYPE_NFC = 5014418123911797104L;
    public static final long TYPE_ROTATION = 422408507586358923L;
    public static final long TYPE_TOUCH_CLICK = 7392874030968319668L;

    private DeviceCapability() {}

    // NOTE: the answers below drive the app's resource-module name selection
    // (touch -> "_t" suffix, rotation -> "_r") -- keep them stable.
    public static boolean isRotationSupported() { return true; }

    public static boolean isRotationAllowed() { return false; }

    public static boolean isTouchscreenSupported() { return true; }

    public static boolean isTrackballSupported() { return true; }

    public static boolean isVirtualKeyboardSupported() { return false; }

    public static boolean isOpticalJogballSupported() { return false; }

    public static boolean isVirtualKeyboardAllowed() { return false; }

    public static boolean isVirtualKeyboardAvailable() { return false; }

    public static boolean isPhysicalKeyboardSupported() { return true; }

    public static boolean isPhysicalKeyboardAvailable() { return true; }

    // emulated 9930: touch but no SurePress click, no NFC/cradle
    public static boolean isTouchClickSupported() { return false; }

    public static boolean isNFCSupported() { return false; }

    public static boolean isNFCAvailable() { return false; }

    public static int getDisplayColorQuality() { return TRUE_COLOR; }

    public static boolean isSupported(long type) {
        if (type == TYPE_ROTATION) return isRotationSupported();
        if (type == TYPE_KEYBOARD_PHYSICAL) return isPhysicalKeyboardSupported();
        if (type == TYPE_KEYBOARD_VIRTUAL) return isVirtualKeyboardSupported();
        if (type == TYPE_TOUCH_CLICK) return isTouchClickSupported();
        if (type == TYPE_NFC) return isNFCSupported();
        return false;
    }

    public static boolean isAllowed(long type) {
        if (type == TYPE_ROTATION) return isRotationAllowed();
        if (type == TYPE_KEYBOARD_VIRTUAL) return isVirtualKeyboardAllowed();
        return isSupported(type);
    }

    public static boolean isAvailable(long type) {
        if (type == TYPE_KEYBOARD_PHYSICAL) return isPhysicalKeyboardAvailable();
        if (type == TYPE_KEYBOARD_VIRTUAL) return isVirtualKeyboardAvailable();
        if (type == TYPE_NFC) return isNFCAvailable();
        return isSupported(type);
    }
}
