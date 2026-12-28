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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Named resources (PNGs etc.) gathered from loaded COD modules, plus an
 * optional overlay directory of extracted files for anything the loader
 * cannot yet pull from the binaries.
 */
public final class ResourceRegistry {
    private static final ResourceRegistry INSTANCE = new ResourceRegistry();
    private final Map<String, byte[]> resources = new LinkedHashMap<>();
    private Path overlayDir;

    public static ResourceRegistry get() { return INSTANCE; }

    public void put(String name, byte[] data) {
        resources.putIfAbsent(name, data);
    }

    public void setOverlayDir(Path dir) { overlayDir = dir; }

    public byte[] find(String name) {
        byte[] d = resources.get(name);
        if (d != null) return d;
        // some callers pass paths like "foo/bar.png"
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            d = resources.get(name.substring(slash + 1));
            if (d != null) return d;
        }
        if (overlayDir != null) {
            Path p = overlayDir.resolve(slash >= 0 ? name.substring(slash + 1) : name);
            if (Files.isRegularFile(p)) {
                try {
                    return Files.readAllBytes(p);
                } catch (IOException ignored) {}
            }
        }
        return null;
    }

    public Map<String, byte[]> all() { return resources; }
}
