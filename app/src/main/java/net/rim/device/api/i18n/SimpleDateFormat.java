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

package net.rim.device.api.i18n;

/**
 * Pattern-based date formatting. BlackBerry patterns are largely compatible
 * with {@link java.text.SimpleDateFormat}; unsupported patterns fall back to
 * {@code Date.toString()}.
 */
public class SimpleDateFormat extends DateFormat {

    private java.text.SimpleDateFormat fmt;
    private String pattern;

    public SimpleDateFormat(String pattern) {
        applyPattern(pattern);
    }

    public SimpleDateFormat(String pattern, Locale locale) {
        applyPattern(pattern);
    }

    public SimpleDateFormat(int style) {
        applyPattern(style);
    }

    public void applyPattern(String pattern) {
        this.pattern = pattern;
        java.text.SimpleDateFormat f = null;
        if (pattern != null) {
            try {
                f = new java.text.SimpleDateFormat(pattern);
            } catch (RuntimeException ignored) {
                // unsupported pattern; fall back in formatLocal
            }
        }
        this.fmt = f;
    }

    public void applyPattern(int style) {
        DateFormat df = DateFormat.getInstance(style);
        applyPattern(df instanceof SimpleDateFormat ? ((SimpleDateFormat) df).pattern : null);
    }

    public String toPattern() {
        return pattern;
    }

    @Override
    public String formatLocal(long millis) {
        java.util.Date date = new java.util.Date(millis);
        if (fmt != null) {
            try {
                return fmt.format(date);
            } catch (RuntimeException ignored) {
                // fall through
            }
        }
        return date.toString();
    }
}
