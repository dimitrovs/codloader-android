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

package net.rim.device.api.ui.container;

import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.Manager;
import net.rim.device.api.ui.component.RichTextField;

/** Dialog body used by the safe-mode screen: a message, then custom fields. */
public class DialogFieldManager extends Manager {
    private RichTextField message;

    public DialogFieldManager() {
        super(0);
    }

    public void setMessage(RichTextField message) {
        if (this.message != null) delete(this.message);
        this.message = message;
        if (message != null) insert(message, 0);
    }

    public void addCustomField(Field field) {
        add(field);
    }

    @Override
    protected void sublayout(int width, int height) {
        int y = 0;
        int maxWidth = 0;
        for (int i = 0; i < getFieldCount(); i++) {
            Field f = getField(i);
            int avail = Math.max(0, height - y);
            layoutChild(f, width, avail);
            setPositionChild(f, 0, y);
            y += f.getHeight();
            maxWidth = Math.max(maxWidth, f.getWidth());
        }
        setExtent(width > 0 ? width : maxWidth, y);
    }
}
