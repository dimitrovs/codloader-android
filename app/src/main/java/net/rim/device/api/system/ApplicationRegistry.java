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

import java.util.HashMap;
import java.util.Map;

public class ApplicationRegistry {
    private static final ApplicationRegistry INSTANCE = new ApplicationRegistry();
    private final Map<Long, Object> entries = new HashMap<>();

    protected ApplicationRegistry() {}

    public static ApplicationRegistry getApplicationRegistry() { return INSTANCE; }

    public Object get(long key) { return entries.get(key); }

    public void put(long key, Object value) { entries.put(key, value); }
}
