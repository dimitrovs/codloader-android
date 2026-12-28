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

package net.rim.device.api.ui.input;

/** A set of attribute/value pairs for one input device (see TouchscreenSettings). */
public abstract class InputSettings {

    private final java.util.Hashtable<Integer, Integer> values = new java.util.Hashtable<>();

    protected InputSettings() {}

    /** Sets the value for an attribute; returns the previous value, or -1 if unset. */
    public int set(int property, int value) {
        Integer prev = values.put(property, value);
        return prev == null ? -1 : prev;
    }

    /** Returns the value associated with the attribute, or -1 if unset. */
    public int get(int property) {
        Integer v = values.get(property);
        return v == null ? -1 : v;
    }

    /** Removes the attribute's value; returns the previous value, or -1 if unset. */
    public int remove(int property) {
        Integer prev = values.remove(property);
        return prev == null ? -1 : prev;
    }

    /** Removes all values contained within this object. */
    public void removeAll() {
        values.clear();
    }
}
