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

package net.rim.device.api.ui;

public abstract class MenuItem implements Runnable {
    // prefab item ids — values match the documented RIM constants (apps inline them)
    public static final int CHANGE_OPTION = 0;
    public static final int COPY = 1;
    public static final int CUT = 2;
    public static final int PASTE = 3;
    public static final int SELECT = 4;
    public static final int CANCEL_SELECT = 5;
    public static final int CLOSE = 14;
    public static final int SAVE_CLOSE = 15;

    private String text;
    private int ordinal, priority;
    private boolean separator;

    public MenuItem(String text, int ordinal, int priority) {
        this.text = text; this.ordinal = ordinal; this.priority = priority;
    }

    public MenuItem(net.rim.device.api.i18n.ResourceBundle bundle, int id, int ordinal, int priority) {
        this(bundle != null ? bundle.getString(id) : "#" + id, ordinal, priority);
    }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public int getOrdinal() { return ordinal; }
    public int getPriority() { return priority; }
    public void setOrdinal(int ordinal) { this.ordinal = ordinal; }
    public void setPriority(int priority) { this.priority = priority; }
    public boolean isSeparator() { return separator; }

    public String toString() { return text; }

    public static MenuItem separator(int ordinal) {
        MenuItem m = new MenuItem("-", ordinal, 0) {
            @Override public void run() {}
        };
        m.separator = true;
        return m;
    }
}
