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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.util.HashMap;
import java.util.Map;

/**
 * Registry of {@link PersistentObject}s keyed by long. Contents live in memory;
 * on commit they are additionally serialized (best effort, errors ignored) to
 * {@code ~/.codloader/persist/<key-hex>.bin} and lazily reloaded on first access.
 */
public class PersistentStore {

    private static final Map<Long, PersistentObject> registry = new HashMap<>();
    private static final Object SYNCH = new Object();

    /** Monitor object apps synchronize on for batch commits. */
    public static Object getSynchObject() {
        return SYNCH;
    }

    public static synchronized void destroyPersistentObject(long key) {
        registry.remove(key);
        try {
            fileFor(key).delete();
        } catch (Throwable ignored) {}
    }

    /** Commits every registered persistent object whose contents are (or contain) {@code obj}. */
    static synchronized void commitContaining(Object obj) {
        for (Map.Entry<Long, PersistentObject> e : registry.entrySet()) {
            if (e.getValue().getContents() == obj) e.getValue().commit();
        }
    }

    public static synchronized PersistentObject getPersistentObject(long key) {
        PersistentObject po = registry.get(key);
        if (po == null) {
            po = new PersistentObject(key);
            Object loaded = load(key);
            if (loaded != null) po.setContents(loaded);
            registry.put(key, po);
        }
        return po;
    }

    private static File fileFor(long key) {
        return new File(System.getProperty("user.home", "."),
                ".codloader/persist/" + Long.toHexString(key) + ".bin");
    }

    /** Best-effort serialization to disk; silently ignores failures (e.g. NotSerializableException). */
    static void save(long key, Object contents) {
        try {
            // serialize to a buffer first so a failure never leaves a corrupt file
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            try (ObjectOutputStream oos = new ObjectOutputStream(buf)) {
                oos.writeObject(contents);
            }
            File f = fileFor(key);
            File dir = f.getParentFile();
            if (dir != null) dir.mkdirs();
            try (FileOutputStream out = new FileOutputStream(f)) {
                buf.writeTo(out);
            }
        } catch (Throwable ignored) {
            // in-memory persistence still applies
        }
    }

    private static Object load(long key) {
        File f = fileFor(key);
        if (!f.isFile()) return null;
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f)) {
            @Override
            protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
                ClassLoader app = dev.codloader.runtime.Rt.appLoader;
                if (app != null) {
                    try {
                        return Class.forName(desc.getName(), false, app);
                    } catch (ClassNotFoundException ignored) {
                        // fall through to the default resolution
                    }
                }
                return super.resolveClass(desc);
            }
        }) {
            return ois.readObject();
        } catch (Throwable ignored) {
            return null;
        }
    }
}
