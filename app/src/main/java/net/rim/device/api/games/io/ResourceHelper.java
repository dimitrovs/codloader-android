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

package net.rim.device.api.games.io;

public class ResourceHelper {
    private ResourceHelper() {}

    /**
     * Looks the resource up in the module's {@link net.rim.device.resources.Resource}
     * registry first, then in the global ResourceRegistry. Never returns null
     * (apps treat a null config as fatal); a missing resource yields an empty
     * array instead.
     */
    public static byte[] getBinaryResource(String module, String name) {
        net.rim.device.resources.Resource r =
                net.rim.device.resources.Resource.Internal.getResourceClass(module);
        if (r != null) {
            byte[] data = r.getResource(name);
            if (data != null) return data;
        }
        byte[] data = dev.codloader.runtime.ResourceRegistry.get().find(name);
        if (data != null) return data;
        return new byte[0];
    }
}
