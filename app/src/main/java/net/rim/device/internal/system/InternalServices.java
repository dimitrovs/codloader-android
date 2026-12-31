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

package net.rim.device.internal.system;

/** Safe-boot and reset queries used by the app manager and the safe-mode app. */
public class InternalServices {
    private InternalServices() {}

    public static void catastrophicFailure(int code, String message) {
        System.err.println("[codloader] catastrophicFailure " + code + " " + message);
    }

    public static boolean getSafeBootMode() { return false; }

    /** Returns to the caller. There is no device reset to perform. */
    public static void initiateReset(String reason) {}
}
