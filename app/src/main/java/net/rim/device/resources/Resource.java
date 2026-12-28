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

package net.rim.device.resources;

import dev.codloader.runtime.ResourceRegistry;
import dev.codloader.runtime.Rt;

import java.io.ByteArrayOutputStream;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.Map;
import java.util.TreeMap;

/**
 * Container for a module's embedded resources. The first hashtable maps
 * resource name -> byte[] directly (populated by the module's generated
 * RIMResourcesPopulatorN.populate code). Large resources are split into
 * chunks stored under "__name@offset" keys.
 */
public class Resource {
    private static final Map<String, Resource> REGISTRY =
            java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>());

    private final Hashtable resources;
    private final Hashtable properties;
    private final byte[] appIcons;

    public Resource(Hashtable resources, Hashtable properties, byte[] appIcons) {
        this.resources = resources != null ? resources : new Hashtable();
        this.properties = properties;
        this.appIcons = appIcons;
        selfRegister();
        publishAll();
    }

    /** codloader-internal: the module's application icon blob (PNG images, possibly several). */
    public byte[] appIconData() { return appIcons; }

    public byte[] getResource(String name) {
        if (name == null) return null;
        Object v = resources.get(name);
        if (v instanceof byte[] b) {
            // a direct entry may be just the FIRST chunk of a split resource
            if (resources.containsKey("__" + name + "@0")) return joinChunks(name);
            return b;
        }
        if (resources.containsKey("__" + name + "@0")) return joinChunks(name);
        return null;
    }

    private byte[] joinChunks(String name) {
        TreeMap<Integer, byte[]> chunks = new TreeMap<>();
        String prefix = "__" + name + "@";
        for (Enumeration e = resources.keys(); e.hasMoreElements(); ) {
            Object k = e.nextElement();
            if (k instanceof String s && s.startsWith(prefix)) {
                Object v = resources.get(s);
                if (v instanceof byte[] b) {
                    try {
                        chunks.put(Integer.parseInt(s.substring(prefix.length())), b);
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        if (chunks.isEmpty()) return null;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        for (byte[] b : chunks.values()) bos.write(b, 0, b.length);
        return bos.toByteArray();
    }

    /** Derive the module name from this instance's class name (subclasses are generated). */
    private void selfRegister() {
        String cls = getClass().getName();
        int dot = cls.lastIndexOf('.');
        String simple = cls.substring(dot + 1);
        if (simple.endsWith("RIMResources")) {
            REGISTRY.put(simple.substring(0, simple.length() - "RIMResources".length()), this);
        }
    }

    /** Make every resource findable by plain name (Bitmap.getBitmapResource etc.). */
    private void publishAll() {
        for (Enumeration e = resources.keys(); e.hasMoreElements(); ) {
            Object k = e.nextElement();
            if (!(k instanceof String name) || name.startsWith("__")) continue;
            byte[] b = getResource(name);
            if (b != null) ResourceRegistry.get().put(name, b);
        }
    }

    public static void register(String key, Resource r) {
        REGISTRY.put(key, r);
    }

    public static class Internal {
        public static Resource getResourceClass(String moduleName) {
            if (moduleName == null) return null;
            Resource r = REGISTRY.get(moduleName);
            if (r != null) return r;
            ClassLoader loader = Rt.appLoader != null ? Rt.appLoader : Resource.class.getClassLoader();
            try {
                Class<?> c = Class.forName("com.rim.resources." + moduleName + "RIMResources", true, loader);
                Object o = c.getDeclaredConstructor().newInstance();
                if (o instanceof Resource res) {
                    REGISTRY.put(moduleName, res);
                    return res;
                }
            } catch (Throwable t) {
                System.err.println("[codloader] no resource class for module " + moduleName + ": " + t);
            }
            return REGISTRY.get(moduleName);
        }
    }
}
