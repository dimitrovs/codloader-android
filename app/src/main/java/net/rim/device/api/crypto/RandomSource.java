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

package net.rim.device.api.crypto;

import java.security.SecureRandom;

/** Bytes for callers that used to ask the device random source. */
public class RandomSource {
    private static final SecureRandom RANDOM = new SecureRandom();

    private RandomSource() {}

    public static byte[] getBytes(int length) {
        if (length <= 0) return new byte[0];
        byte[] out = new byte[length];
        RANDOM.nextBytes(out);
        return out;
    }
}
