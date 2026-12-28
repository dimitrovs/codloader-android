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

/** Offline stub: the high-score server is never contacted. */
public class HighScoreAccessor {
    private HighScoreAccessor() {}

    public static String getHighScoreURL(String game, String version) { return ""; }

    /** No-op: the listener is never called back, as if the network were down. */
    public static void isGameActivated(String game, String version, HighScoreServerListener listener) {}

    public static void sendScore(String game, String version, int score, int level,
                                 String name, String data, HighScoreServerListener listener) {}
}
