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

public class RadioInfo {
    // values match the documented RIM constants (apps inline them)
    public static final int STATE_OFF = 0;
    public static final int STATE_ON = 1;
    public static final int STATE_LOWBATT = 2;
    public static final int STATE_SERVICE_REQUIRED = 4;
    public static final int STATE_TURNING_ON = 5;
    public static final int STATE_TURNING_OFF = 6;
    public static final int STATE_RELOAD_REQUIRED = 8;

    public static final int WAF_3GPP = 1;
    public static final int WAF_CDMA = 2;
    public static final int WAF_WLAN = 4;
    public static final int WAF_IDEN = 8;

    public static final int NETWORK_MOBITEX = 1;
    public static final int NETWORK_DATATAC = 2;
    public static final int NETWORK_GPRS = 3;
    public static final int NETWORK_CDMA = 4;
    public static final int NETWORK_IDEN = 5;
    public static final int NETWORK_802_11 = 6;
    public static final int NETWORK_UMTS = 7;
    public static final int NETWORK_NONE = 8;

    public static final int NETWORK_SERVICE_EMERGENCY_ONLY = 1;
    public static final int NETWORK_SERVICE_VOICE = 2;
    public static final int NETWORK_SERVICE_DATA = 4;
    public static final int NETWORK_SERVICE_ROAMING = 8;
    public static final int NETWORK_SERVICE_ROAMING_OFF_CAMPUS = 16;
    public static final int NETWORK_SERVICE_DIRECT_CONNECT = 32;
    public static final int NETWORK_SERVICE_IN_HOME_ZONE = 64;
    public static final int NETWORK_SERVICE_IN_CITY_ZONE = 128;
    public static final int NETWORK_SERVICE_E911_CALLBACK_MODE = 256;
    public static final int NETWORK_SERVICE_SUPPRESS_ROAMING = 512;
    public static final int NETWORK_SERVICE_EDGE = 1024;
    public static final int NETWORK_SERVICE_EVDO = 1024;
    public static final int NETWORK_SERVICE_MODEM_MODE_ENABLED = 2048;
    public static final int NETWORK_SERVICE_UMTS = 4096;
    public static final int NETWORK_SERVICE_EVDO_ONLY = 8192;
    public static final int NETWORK_SERVICE_GAN = 16384;
    public static final int NETWORK_SERVICE_EVDO_REV0 = 65536;
    public static final int NETWORK_SERVICE_EVDO_REVA = 131072;
    public static final int NETWORK_SERVICE_EVDO_REV0_ONLY = 262144;
    public static final int NETWORK_SERVICE_EVDO_REVA_ONLY = 524288;
    public static final int NETWORK_SERVICE_SDGC = 1048576;

    public static final int BAND_MOBITEX_900 = 1;
    public static final int BAND_DATATAC_800 = 2;
    public static final int BAND_GSM_900 = 4;
    public static final int BAND_GSM_1800 = 8;
    public static final int BAND_GSM_1900 = 16;
    public static final int BAND_CDMA_800 = 32;
    public static final int BAND_CDMA_1900 = 64;
    public static final int BAND_IDEN_800 = 128;
    public static final int BAND_GSM_850 = 256;
    public static final int BAND_UMTS_2100 = 512;

    public static final int LEVEL_NO_COVERAGE = -256;

    // emulated 9930: CDMA/GSM world phone with WLAN, healthy coverage
    private static final int SUPPORTED_WAFS = WAF_3GPP | WAF_CDMA | WAF_WLAN;

    private RadioInfo() {}

    public static int getState() { return STATE_ON; }

    public static int getNetworkType() { return NETWORK_CDMA; }

    public static int getSupportedWAFs() { return SUPPORTED_WAFS; }

    public static int getEnabledWAFs() { return SUPPORTED_WAFS; }

    public static int getActiveWAFs() { return SUPPORTED_WAFS; }

    public static boolean areWAFsSupported(int wafs) { return (wafs & SUPPORTED_WAFS) != 0; }

    public static int getSignalLevel() { return -75; }

    public static int getSignalLevel(int waf) {
        return (waf & SUPPORTED_WAFS) != 0 ? -75 : LEVEL_NO_COVERAGE;
    }

    public static int getNetworkService() { return NETWORK_SERVICE_VOICE | NETWORK_SERVICE_DATA; }

    public static int getNetworkService(int waf) {
        return (waf & SUPPORTED_WAFS) != 0 ? NETWORK_SERVICE_VOICE | NETWORK_SERVICE_DATA : 0;
    }

    public static boolean isDataServiceOperational() { return true; }

    public static boolean isDataServiceOperational(int wafs) { return (wafs & SUPPORTED_WAFS) != 0; }

    public static boolean isDataServiceSuspended() { return false; }

    public static int getSupportedBands() {
        return BAND_CDMA_800 | BAND_CDMA_1900 | BAND_GSM_850 | BAND_GSM_900
                | BAND_GSM_1800 | BAND_GSM_1900 | BAND_UMTS_2100;
    }
}
