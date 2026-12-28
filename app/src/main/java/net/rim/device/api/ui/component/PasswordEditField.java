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

package net.rim.device.api.ui.component;

/** An edit field that masks its contents with '*'. */
public class PasswordEditField extends BasicEditField {

    public PasswordEditField() {
        super();
    }

    public PasswordEditField(String label, String initialValue) {
        super(label, initialValue);
    }

    public PasswordEditField(String label, String initialValue, int maxChars, long style) {
        super(label, initialValue, maxChars, style);
    }

    @Override
    protected String displayText() {
        return "*".repeat(getText().length());
    }
}
