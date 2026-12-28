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

package net.rim.device.api.games.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Persistent record store backed by files under ~/.codloader/rms/. */
public class RMSAccessor {
    private RMSAccessor() {}

    public static boolean save(byte[] data, String name) {
        try {
            Path p = pathFor(name);
            Files.createDirectories(p.getParent());
            Files.write(p, data != null ? data : new byte[0]);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    public static byte[] restore(String name) {
        try {
            Path p = pathFor(name);
            if (!Files.isRegularFile(p)) return null;
            return Files.readAllBytes(p);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static Path pathFor(String name) {
        StringBuilder sb = new StringBuilder();
        String s = name == null ? "default" : name;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            sb.append(Character.isLetterOrDigit(c) || c == '.' || c == '-' || c == '_' ? c : '_');
        }
        if (sb.length() == 0) sb.append("default");
        return Paths.get(System.getProperty("user.home"), ".codloader", "rms", sb.toString() + ".bin");
    }
}
