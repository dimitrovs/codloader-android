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

import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.Theme;

/** A label with a toggleable checkbox. */
public class CheckboxField extends Field {

    // value matches the documented RIM constant (apps inline it)
    public static final long NO_USE_ALL_WIDTH = 1L << 31;

    private String label;
    private boolean checked;

    public CheckboxField() {
        this("", false, 0);
    }

    public CheckboxField(String label, boolean checked) {
        this(label, checked, 0);
    }

    public CheckboxField(String label, boolean checked, long style) {
        super(style | FOCUSABLE | EDITABLE);
        this.label = label == null ? "" : label;
        this.checked = checked;
    }

    public boolean getChecked() {
        return checked;
    }

    public void setChecked(boolean checked) {
        if (this.checked != checked) {
            this.checked = checked;
            fieldChangeNotify(net.rim.device.api.ui.FieldChangeListener.PROGRAMMATIC);
            invalidate();
        }
    }

    public String getLabel() { return label; }

    public void setLabel(String label) {
        this.label = label == null ? "" : label;
        updateLayout();
        invalidate();
    }

    private int boxSize() { return getFont().getHeight(); }

    /** Box drawn at the right edge instead of before the label (value from the 7.1 API). */
    public static final long CHECKBOX_ON_RIGHT = 1L << 27;

    @Override
    public int getPreferredWidth() {
        if (Theme.on()) return Theme.CHECK_SIZE + Theme.BUTTON_PAD_X + getFont().getAdvance(label);
        return boxSize() + 6 + getFont().getAdvance(label);
    }
    @Override
    public int getPreferredHeight() {
        return Theme.on() ? Theme.buttonHeight(getFont()) : getFont().getHeight() + 2;
    }
    @Override
    protected void layout(int width, int height) {
        // a checkbox uses the full available width unless NO_USE_ALL_WIDTH is set
        int w = isStyle(NO_USE_ALL_WIDTH) ? Math.min(width, getPreferredWidth()) : width;
        setExtent(w, Math.min(height, getPreferredHeight()));
    }
    @Override
    protected void paint(Graphics graphics) {
        if (Theme.on()) { paintThemed(graphics); return; }
        int box = boxSize();
        graphics.setFont(getFont());
        graphics.setColor(isFocus() ? 0x316AC5 : 0x000000);
        graphics.drawRect(0, 1, box, box);
        if (checked) {
            graphics.drawLine(3, box / 2, box / 2 - 1, box - 3);
            graphics.drawLine(box / 2 - 1, box - 3, box - 3, 4);
        }
        graphics.setColor(0x000000);
        graphics.drawText(label, box + 6, 1);
    }

    private void paintThemed(Graphics g) {
        boolean focus = isFocus();
        int w = getWidth(), h = getHeight();
        if (focus) Theme.fillFocus(g, 0, 0, w, h);
        int iconY = (h - Theme.CHECK_SIZE) / 2;
        boolean right = isStyle(CHECKBOX_ON_RIGHT);
        Theme.drawCheck(g, right ? w - Theme.CHECK_SIZE : 0, iconY, checked, focus);
        g.setFont(getFont());
        g.setColor(focus ? Theme.BUTTON_TEXT_FOCUS : themeForeground());
        g.drawText(right ? Theme.fieldLabel(label) : label, right ? 0 : Theme.CHECK_SIZE + 8, Theme.BUTTON_PAD_TOP);
        g.setColor(themeForeground());
    }

    /** Toggle by user interaction: flips the state and notifies the change listener. */
    private void toggle() {
        checked = !checked;
        setDirty(true);
        fieldChangeNotify(0);
        invalidate();
    }

    @Override
    protected boolean navigationClick(int status, int time) {
        toggle();
        return true;
    }

    /** SPACE toggles the checkbox. */
    @Override
    protected boolean keyChar(char key, int status, int time) {
        if (key == ' ') {
            toggle();
            return true;
        }
        return false;
    }

    @Override
    public boolean invokeAction(int action) {
        if (action == ACTION_INVOKE && isEditable()) {
            toggle();
            return true;
        }
        return false;
    }

    /** State as a string, matching the documented "[Yes]"/"[No]" form. */
    @Override
    public String toString() {
        return checked ? "[Yes]" : "[No]";
    }
}
