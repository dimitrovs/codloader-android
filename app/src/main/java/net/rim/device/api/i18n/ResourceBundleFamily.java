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

package net.rim.device.api.i18n;

public class ResourceBundleFamily extends ResourceBundle {
    private final long id;
    private final String name;

    public ResourceBundleFamily(long id, String name) {
        this.id = id;
        this.name = name;
    }

    public long getId() { return id; }

    public String getName() { return name; }

    /** The family doubles as the single (default-locale) bundle. */
    public ResourceBundle getBundle(Locale locale) { return this; }

    public boolean isEmpty() { return contents.isEmpty(); }

    /** Merges the provided bundle's entries into this family. */
    public void put(Locale locale, ResourceBundle bundle) {
        if (bundle == null || bundle == this) return;
        java.util.Enumeration keys = bundle.contents.keys();
        while (keys.hasMoreElements()) {
            Object k = keys.nextElement();
            contents.put(k, bundle.contents.get(k));
        }
        java.util.Enumeration akeys = bundle.arrays.keys();
        while (akeys.hasMoreElements()) {
            Object k = akeys.nextElement();
            arrays.put(k, bundle.arrays.get(k));
        }
    }
}
