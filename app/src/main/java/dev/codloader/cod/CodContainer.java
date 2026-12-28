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

package dev.codloader.cod;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Opens a .cod which may be a raw module or a ZIP container of sibling modules. */
public final class CodContainer {

    public static List<CodModule> open(Path path) throws IOException {
        byte[] file = Files.readAllBytes(path);
        List<CodModule> out = new ArrayList<>();
        if (file.length >= 4 && (file[0] & 0xFF) == 0x50 && (file[1] & 0xFF) == 0x4B) {
            try (ZipInputStream zis = new ZipInputStream(new java.io.ByteArrayInputStream(file))) {
                ZipEntry e;
                while ((e = zis.getNextEntry()) != null) {
                    if (e.isDirectory()) continue;
                    byte[] b = readAll(zis);
                    if (b.length >= 4 && ByteReader.s4(b, 0) == 0xFFFFC0DE) {
                        out.add(CodModule.parse(e.getName(), b));
                    }
                }
            }
        } else if (ByteReader.s4(file, 0) == 0xFFFFC0DE) {
            out.add(CodModule.parse(path.getFileName().toString(), file));
        } else {
            throw new IOException(path + ": not a COD file");
        }
        return out;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        return bos.toByteArray();
    }
}
