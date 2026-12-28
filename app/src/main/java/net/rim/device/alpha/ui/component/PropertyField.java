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

package net.rim.device.alpha.ui.component;

import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.Graphics;

/** Simple "label: value" read-only field. */
public class PropertyField extends Field {
    private String label;
    private Object value;

    public PropertyField(String label, String value) {
        super();
        this.label = label;
        this.value = value;
    }

    public void setLabel(String label) {
        this.label = label;
        invalidate();
    }

    public void setValue(Object value) {
        this.value = value;
        invalidate();
    }

    public String getLabel() { return label; }

    public Object getValue() { return value; }

    private String text() {
        String l = label != null ? label : "";
        String v = value != null ? String.valueOf(value) : "";
        return l.isEmpty() ? v : l + " " + v;
    }

    @Override
    protected void layout(int width, int height) {
        int h = getFont().getHeight();
        setExtent(width, Math.min(height, h + 2));
    }

    @Override
    protected void paint(Graphics graphics) {
        graphics.drawText(text(), 0, 1);
    }
}
