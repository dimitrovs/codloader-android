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

package net.rim.device.api.io.transport;

public class TransportInfo {

    // values match the documented RIM constants (apps inline them)
    public static final int TRANSPORT_TCP_CELLULAR = 1;
    public static final int TRANSPORT_WAP = 2;
    public static final int TRANSPORT_WAP2 = 3;
    public static final int TRANSPORT_MDS = 4;
    public static final int TRANSPORT_BIS_B = 5;
    public static final int TRANSPORT_TCP_WIFI = 6;

    public static String getTransportTypeName(int transportType) {
        switch (transportType) {
            case TRANSPORT_TCP_WIFI: return "TCP Wifi";
            case TRANSPORT_TCP_CELLULAR: return "TCP Cellular";
            case TRANSPORT_WAP: return "WAP";
            case TRANSPORT_WAP2: return "WAP2";
            case TRANSPORT_BIS_B: return "BIS B";
            case TRANSPORT_MDS: return "MDS";
            default: return "Unknown";
        }
    }
}
