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

/**
 * Parses the RIM games-framework XML-ish config format:
 *
 * <pre>
 * &lt;config&gt;
 *   &lt;orientations&gt;
 *     &lt;landscape board="47 32 336 347 -1" ...&gt;
 *       &lt;images bg="bg.png" ... /&gt;
 *     &lt;/landscape&gt;
 *   &lt;/orientations&gt;
 * &lt;/config&gt;
 * </pre>
 *
 * Tag name = group name; attributes = values; nesting via open/close tags;
 * self-closing tags create a leaf group. The outermost tag (usually
 * "config") becomes the config root.
 */
public class ConfigurationParser {
    private ConfigurationGroup root = new ConfigurationGroup("config");

    public ConfigurationParser() {}

    public void parse(String text) {
        root = new ConfigurationGroup("config");
        if (text == null) return;
        java.util.Stack<ConfigurationGroup> stack = new java.util.Stack<>();
        ConfigurationGroup current = null;   // set to the first (root) tag
        int i = 0, n = text.length();
        while (i < n) {
            int lt = text.indexOf('<', i);
            if (lt < 0) break;
            int gt = text.indexOf('>', lt);
            if (gt < 0) break;
            String tag = text.substring(lt + 1, gt).trim();
            i = gt + 1;
            if (tag.isEmpty() || tag.startsWith("!") || tag.startsWith("?")) continue;
            if (tag.startsWith("/")) {
                if (!stack.isEmpty()) current = stack.pop();
                continue;
            }
            boolean selfClosing = tag.endsWith("/");
            if (selfClosing) tag = tag.substring(0, tag.length() - 1).trim();
            // split name from attributes
            int sp = 0;
            while (sp < tag.length() && !Character.isWhitespace(tag.charAt(sp))) sp++;
            String name = tag.substring(0, sp);
            ConfigurationGroup g = new ConfigurationGroup(name);
            parseAttributes(tag.substring(sp), g);
            if (current == null) {
                root = g;
                current = g;
                continue;
            }
            current.putGroup(name, g);
            if (!selfClosing) {
                stack.push(current);
                current = g;
            }
        }
    }

    private static void parseAttributes(String s, ConfigurationGroup g) {
        int i = 0, n = s.length();
        while (i < n) {
            while (i < n && (Character.isWhitespace(s.charAt(i)) || s.charAt(i) == ',')) i++;
            int eq = s.indexOf('=', i);
            if (eq < 0) break;
            String key = s.substring(i, eq).trim();
            int q1 = s.indexOf('"', eq);
            if (q1 < 0) break;
            int q2 = s.indexOf('"', q1 + 1);
            if (q2 < 0) break;
            String value = s.substring(q1 + 1, q2);
            if (!key.isEmpty()) g.putValue(key, value);
            i = q2 + 1;
        }
    }

    public ConfigurationGroup getConfigRoot() { return root; }
}
