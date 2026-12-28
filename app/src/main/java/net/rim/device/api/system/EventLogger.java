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

public class EventLogger {
    // the level/viewer fields are not compile-time constants in the real API
    // (apps read them at run time), so only internal consistency matters here
    public static final int ALWAYS_LOG = 0;
    public static final int SEVERE_ERROR = 1;
    public static final int ERROR = 2;
    public static final int WARNING = 3;
    public static final int INFORMATION = 4;
    public static final int DEBUG_INFO = 5;

    public static final int VIEWER_STRING = 0;
    public static final int VIEWER_NUMBER = 1;
    public static final int VIEWER_EXCEPTION = 2;

    // value matches the documented RIM constant (apps inline it)
    public static final long SYSTEM_LOG_GUID = -7509200465648525729L;

    private static final java.util.Hashtable REGISTERED_NAMES = new java.util.Hashtable();
    private static final java.util.Hashtable REGISTERED_VIEWERS = new java.util.Hashtable();
    private static final java.util.Hashtable MIN_LEVELS = new java.util.Hashtable();
    private static int globalMinimumLevel = WARNING;

    private EventLogger() {}

    public static boolean logEvent(long guid, byte[] data, int level) { return true; }

    public static boolean logEvent(long guid, byte[] data) { return true; }

    public static boolean logEvent(long guid, int code) { return true; }

    public static boolean logEvent(long guid, int code, int level) { return true; }

    public static boolean logEvent(long guid, long value, int level) { return true; }

    public static boolean register(long guid, String name) {
        return register(guid, name, VIEWER_STRING);
    }

    public static boolean register(long guid, String name, int viewerType) {
        Long key = Long.valueOf(guid);
        if (name != null) REGISTERED_NAMES.put(key, name);
        REGISTERED_VIEWERS.put(key, Integer.valueOf(viewerType));
        return true;
    }

    public static String getRegisteredAppName(long forGUID) {
        return (String) REGISTERED_NAMES.get(Long.valueOf(forGUID));
    }

    public static int getRegisteredViewerType(long forGUID) {
        Object v = REGISTERED_VIEWERS.get(Long.valueOf(forGUID));
        return v != null ? ((Integer) v).intValue() : VIEWER_STRING;
    }

    public static int getMinimumLevel() { return globalMinimumLevel; }

    public static int getMinimumLevel(long guid) {
        Object v = MIN_LEVELS.get(Long.valueOf(guid));
        return v != null ? ((Integer) v).intValue() : globalMinimumLevel;
    }

    public static int getEffectiveMinimumLevel(long guid) { return getMinimumLevel(guid); }

    /** @deprecated use {@link #setMinimumLevel(int, long)} */
    public static void setMinimumLevel(int level) { globalMinimumLevel = level; }

    public static void setMinimumLevel(int level, long guid) {
        MIN_LEVELS.put(Long.valueOf(guid), Integer.valueOf(level));
    }

    public static void unsetMinimumLevel(long guid) {
        MIN_LEVELS.remove(Long.valueOf(guid));
    }

    public static void setGlobalMinimumLevel(int level) { globalMinimumLevel = level; }

    public static void clearLog() {}

    public static boolean startEventLogViewer() { return false; }

    /** Transmogrify (the first four bytes of) a byte array into an integer. */
    public static int getInt(byte[] data) {
        if (data == null) return 0;
        int v = 0;
        for (int i = 0; i < 4 && i < data.length; i++) v = (v << 8) | (data[i] & 0xFF);
        return v;
    }
}
