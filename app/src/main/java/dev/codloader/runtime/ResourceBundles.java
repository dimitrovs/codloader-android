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

package dev.codloader.runtime;

import java.util.HashMap;
import java.util.Map;

import net.rim.device.api.i18n.ResourceBundleFamily;

/**
 * Registry of i18n resource bundles. Bundle data comes from .crb resources
 * registered by the app's RIMResources classes (keys look like
 * "the.bundle.Name£en.crb"); parsed with {@link Crb}.
 */
public final class ResourceBundles {
    private static final Map<String, ResourceBundleFamily> BUNDLES = new HashMap<>();

    private ResourceBundles() {}

    public static synchronized ResourceBundleFamily getBundle(long id, String name) {
        ResourceBundleFamily b = BUNDLES.get(name);
        if (b == null) {
            b = new ResourceBundleFamily(id, name);
            load(b, name);
            BUNDLES.put(name, b);
        }
        return b;
    }

    private static void load(ResourceBundleFamily b, String name) {
        byte[] crb = findCrb(name);
        if (crb == null) {
            System.err.println("[codloader] no .crb found for bundle " + name);
            return;
        }
        Map<Integer, String> strings = Crb.parse(crb);
        for (Map.Entry<Integer, String> e : strings.entrySet()) {
            int raw = e.getKey();
            b.put(raw, e.getValue());
            // resource ids in the table are (id << 16); apps pass the plain id
            if ((raw & 0xFFFF) == 0 && raw != 0) b.put(raw >>> 16, e.getValue());
        }
        Map<Integer, String[]> arrays = Crb.parseArrays(crb);
        for (Map.Entry<Integer, String[]> e : arrays.entrySet()) {
            int raw = e.getKey();
            b.putArray(raw, e.getValue());
            if ((raw & 0xFFFF) == 0 && raw != 0) b.putArray(raw >>> 16, e.getValue());
        }
    }

    private static byte[] findCrb(String name) {
        ResourceRegistry r = ResourceRegistry.get();
        String[] candidates = {
            name + "£en.crb",
            name + ".crb",
            name + "£en_GB.crb",
        };
        for (String c : candidates) {
            byte[] d = r.find(c);
            if (d != null) return d;
        }
        // fall back to any locale of this bundle
        for (Map.Entry<String, byte[]> e : r.all().entrySet()) {
            if (e.getKey().startsWith(name) && e.getKey().endsWith(".crb")) return e.getValue();
        }
        return null;
    }
}
