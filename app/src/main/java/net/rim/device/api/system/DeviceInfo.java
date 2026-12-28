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

/** Static information about the (emulated) device. */
public class DeviceInfo {

    // values match the documented RIM constants (apps inline them)
    public static final int BSTAT_DEAD = 0x80000000;
    public static final int BSTAT_TOO_COLD = 0x40000000;
    public static final int BSTAT_TOO_HOT = 0x20000000;
    public static final int BSTAT_LOW = 0x10000000;
    public static final int BSTAT_NONE = 0x800000;
    public static final int BSTAT_REVERSED = 0x400000;
    public static final int BSTAT_UNKNOWN_BATTERY = 0x200000;
    public static final int BSTAT_NO_TURN_ON = 0x8000;
    public static final int BSTAT_NO_RADIO = 0x4000;
    public static final int BSTAT_NO_CAMERA_FLASH = 0x2000;
    public static final int BSTAT_NO_WLAN = 0x1000;
    public static final int BSTAT_AC_CONTACTS = 16;
    public static final int BSTAT_LOW_RATE_CHARGING = 8;
    public static final int BSTAT_IS_USING_EXTERNAL_POWER = 4;
    public static final int BSTAT_LEVEL_CHANGED = 2;
    public static final int BSTAT_CHARGING = 1;
    public static final int INVALID_DEVICE_ID = -1;

    /** Documented default simulator PIN. */
    public static int getDeviceId() {
        return 0x2100000a;
    }

    public static String getDeviceName() {
        return "9930";
    }

    public static String getSoftwareVersion() {
        return "7.1.0.355";
    }

    public static String getPlatformVersion() {
        return "5.1.0.700";
    }

    public static boolean isSimulator() {
        return true;
    }

    public static String getManufacturerName() {
        return "Research In Motion";
    }

    public static int getBatteryLevel() { return 100; }

    public static int getBatteryStatus() { return BSTAT_IS_USING_EXTERNAL_POWER; }

    public static int getBatteryVoltage() { return 4100; }

    public static int getBatteryTemperature() { return 25; }

    public static boolean isBatteryRemovable() { return true; }

    public static long getIdleTime() { return 0L; }

    public static boolean canResetIdleTime() { return false; }

    public static boolean isInHolster() { return false; }

    public static boolean hasCamera() { return false; }

    public static boolean isPasswordEnabled() { return false; }

    public static int getLockTimeout() { return 0; }

    public static long getTotalFlashSizeEx() { return 0x40000000L; }

    /** @deprecated limited to 2GB; use {@link #getTotalFlashSizeEx()} */
    public static int getTotalFlashSize() { return 0x40000000; }
}
