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

import java.util.Hashtable;

import net.rim.device.api.ui.Font;
import net.rim.device.api.ui.XYRect;

public class ConfigurationGroup {
    private final String name;
    private final Hashtable values = new Hashtable();   // String -> String
    private final Hashtable groups = new Hashtable();   // String -> ConfigurationGroup

    public ConfigurationGroup() { this(""); }

    public ConfigurationGroup(String name) { this.name = name; }

    public String getName() { return name; }

    /** Returns null when absent — callers explicitly null-check (Game.getLayoutGroup). */
    public ConfigurationGroup getGroup(String groupName) {
        return (ConfigurationGroup) groups.get(groupName);
    }

    public String getStringValue(String key, String defaultValue) {
        String v = (String) values.get(key);
        return v != null ? v : defaultValue;
    }

    public int getIntValue(String key, int defaultValue) {
        String v = (String) values.get(key);
        if (v == null) return defaultValue;
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** Accepts both "x y w h" and "Rectangle(x,y,w,h)". */
    public XYRect getRectValue(String key, XYRect defaultValue) {
        String v = (String) values.get(key);
        if (v == null) return defaultValue;
        int[] n = parseInts(v, 4);
        if (n == null) return defaultValue;
        return new XYRect(n[0], n[1], n[2], n[3]);
    }

    /** Accepts "Font(Family Name, Bold, 36px, AA)". */
    public Font getFontValue(String key, Font defaultValue) {
        String v = (String) values.get(key);
        if (v == null) return defaultValue;
        int open = v.indexOf('(');
        int close = v.lastIndexOf(')');
        if (open < 0 || close < open) return defaultValue;
        int style = 0;
        int height = defaultValue != null ? defaultValue.getHeight() : 16;
        java.util.StringTokenizer st = new java.util.StringTokenizer(v.substring(open + 1, close), ",");
        while (st.hasMoreTokens()) {
            String part = st.nextToken().trim();
            String lower = part.toLowerCase();
            if (lower.equals("bold")) style |= Font.BOLD;
            else if (lower.equals("italic")) style |= Font.ITALIC;
            else if (lower.endsWith("px") || lower.endsWith("pt")) {
                try {
                    height = Integer.parseInt(lower.substring(0, lower.length() - 2).trim());
                } catch (NumberFormatException ignored) {}
            }
        }
        Font base = defaultValue != null ? defaultValue : Font.getDefault();
        return base.derive(style, height);
    }

    // -- used by ConfigurationParser --

    void putValue(String key, String value) { values.put(key, value); }

    void putGroup(String key, ConfigurationGroup group) { groups.put(key, group); }

    private static int[] parseInts(String s, int count) {
        int[] out = new int[count];
        int idx = 0;
        java.util.StringTokenizer st = new java.util.StringTokenizer(s, ", \t()");
        while (st.hasMoreTokens() && idx < count) {
            String tok = st.nextToken().trim();
            try {
                int v = Integer.parseInt(tok);
                out[idx++] = v;
            } catch (NumberFormatException e) {
                // skip non-numeric tokens like "Rectangle"
            }
        }
        return idx == count ? out : null;
    }
}
