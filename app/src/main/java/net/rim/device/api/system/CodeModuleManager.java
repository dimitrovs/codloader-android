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

public class CodeModuleManager {
    // values match the documented RIM constants (apps inline them)
    public static final int CMM_OK = 0;
    public static final int CMM_OK_MODULE_OVERWRITTEN = 1;
    public static final int CMM_HASH_INVALID = 2;
    public static final int CMM_SIGNATURE_INVALID = 3;
    public static final int CMM_MODULE_INVALID = 4;
    public static final int CMM_MODULE_INCOMPATIBLE = 5;
    public static final int CMM_OK_MODULE_MARKED_FOR_DELETION = 6;
    public static final int CMM_MODULE_IN_USE = 7;
    public static final int CMM_MODULE_IN_USE_BY_PERSISTENT_STORE = 8;
    public static final int CMM_MODULE_REQUIRED = 9;
    public static final int CMM_HANDLE_INVALID = 10;
    public static final int CMM_OUT_OF_MEMORY = 11;
    public static final int CMM_MODULE_EXCLUDED = 12;
    public static final int MODULE_FLAG_DELETE = 1;
    public static final int MODULE_FLAG_OTA = 2;
    public static final int MODULE_FLAG_INSTALLED = 4;

    /** handle -> name, for reading back names of handles we issued. */
    private static final java.util.Hashtable names = new java.util.Hashtable();

    private CodeModuleManager() {}

    public static int getModuleHandle(String name) {
        if (name == null || name.isEmpty()) return 0;
        int handle = Math.abs(name.hashCode()) | 1;
        names.put(Integer.valueOf(handle), name);
        return handle;
    }

    public static String getModuleName(int moduleHandle) {
        return (String) names.get(Integer.valueOf(moduleHandle));
    }

    /** Unknown: 0 is the documented "no module" handle. */
    public static int getModuleHandleForClass(Class clazz) { return 0; }

    public static int getModuleHandleForObject(Object obj) { return 0; }

    public static int[] getModuleHandles() { return new int[0]; }

    public static int getModuleFlags(int moduleHandle) { return MODULE_FLAG_INSTALLED; }

    public static boolean isLibrary(int moduleHandle) { return false; }
}
