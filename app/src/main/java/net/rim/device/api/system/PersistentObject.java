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

/** A keyed persistent container. In-memory always; best-effort disk persistence on commit. */
public class PersistentObject {

    private final long key;
    private Object contents;

    PersistentObject(long key) {
        this.key = key;
    }

    public synchronized Object getContents() {
        return contents;
    }

    public synchronized void setContents(Object contents) {
        this.contents = contents;
    }

    public synchronized void commit() {
        PersistentStore.save(key, contents);
    }

    public synchronized void forceCommit() {
        PersistentStore.save(key, contents);
    }

    /** Commits the persistent object whose contents are the provided object. */
    public static void commit(Object obj) {
        PersistentStore.commitContaining(obj);
    }

    /** Immediately commits the persistent object whose contents are the provided object. */
    public static void forceCommit(Object obj) {
        PersistentStore.commitContaining(obj);
    }
}
