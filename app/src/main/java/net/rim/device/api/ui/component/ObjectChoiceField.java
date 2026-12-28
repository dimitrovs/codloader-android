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

import net.rim.device.api.ui.FieldChangeListener;
import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.Theme;

/** A choice field over an array of objects; navigation cycles the selection. */
public class ObjectChoiceField extends ChoiceField {

    private Object[] choices;

    public ObjectChoiceField() {
        this("", new Object[0], 0, 0);
    }

    public ObjectChoiceField(String label, Object[] choices) {
        this(label, choices, 0, 0);
    }

    public ObjectChoiceField(String label, Object[] choices, int initialIndex) {
        this(label, choices, initialIndex, 0);
    }

    public ObjectChoiceField(String label, Object[] choices, int initialIndex, long style) {
        super(label, choices == null ? 0 : choices.length,
              choices != null && initialIndex >= 0 && initialIndex < choices.length ? initialIndex : 0,
              style);
        this.choices = choices == null ? new Object[0] : choices;
    }

    public ObjectChoiceField(String label, Object[] choices, Object initialObject) {
        this(label, choices, initialObject, 0);
    }

    public ObjectChoiceField(String label, Object[] choices, Object initialObject, long style) {
        this(label, choices, 0, style);
        if (initialObject != null) setSelectedIndex(initialObject);
    }

    /** Replaces the choice list; the selection resets to index 0. */
    public void setChoices(Object[] choices) {
        this.choices = choices == null ? new Object[0] : choices;
        if (this.choices.length > 0) {
            setSelectedIndex(0, FieldChangeListener.PROGRAMMATIC);
        }
        updateLayout();
        invalidate();
    }

    @Override
    public int getSize() {
        return choices.length;
    }

    @Override
    public Object getChoice(int index) {
        return choices[index];
    }

    private String currentText() {
        int i = getSelectedIndex();
        if (i < 0 || i >= choices.length || choices[i] == null) return "";
        return choices[i].toString();
    }

    private int maxChoiceWidth() {
        int max = 0;
        for (Object c : choices) {
            if (c != null) max = Math.max(max, getFont().getAdvance(c.toString()));
        }
        return max;
    }

    /** Width of the drop-down button: at least 30% of the display, as on the device. */
    private int buttonWidth() {
        return Math.max(dev.codloader.runtime.Device.WIDTH * 30 / 100,
                maxChoiceWidth() + 2 * Theme.BUTTON_PAD_X + Theme.ARROW_WIDTH);
    }

    @Override
    public int getPreferredWidth() {
        if (Theme.on()) return getFont().getAdvance(getLabel()) + Theme.BUTTON_PAD_X + buttonWidth();
        return getFont().getAdvance(getLabel()) + 8 + maxChoiceWidth() + 24;
    }

    @Override
    public int getPreferredHeight() {
        return Theme.on() ? Theme.buttonHeight(getFont()) : getFont().getHeight() + 4;
    }

    @Override
    protected void layout(int width, int height) {
        if (Theme.on()) {
            setExtent(width, Math.min(height, getPreferredHeight()));
            return;
        }
        setExtent(Math.min(width, getPreferredWidth()),
                  Math.min(height, getPreferredHeight()));
    }

    @Override
    protected void paint(Graphics graphics) {
        if (Theme.on()) { paintThemed(graphics); return; }
        graphics.setFont(getFont());
        graphics.setColor(0x000000);
        int x = 2;
        String label = getLabel();
        if (!label.isEmpty()) {
            x += graphics.drawText(label, x, 2) + 6;
        }
        int boxW = Math.max(0, getWidth() - x - 2);
        graphics.setColor(isFocus() ? 0x316AC5 : 0xFFFFFF);
        graphics.fillRoundRect(x, 0, boxW, getHeight(), 6, 6);
        graphics.setColor(0x000000);
        graphics.drawRoundRect(x, 0, boxW, getHeight(), 6, 6);
        graphics.setColor(isFocus() ? 0xFFFFFF : 0x000000);
        graphics.drawText(currentText(), x + 4, 2);
    }

    private void paintThemed(Graphics g) {
        boolean focus = isFocus();
        int top = 0, textY = top + Theme.BUTTON_PAD_TOP;
        g.setFont(getFont());
        g.setColor(themeForeground());
        g.drawText(Theme.fieldLabel(getLabel()), 0, textY);

        int bw = Math.min(buttonWidth(), getWidth()), bx = getWidth() - bw;
        Theme.drawButton(g, bx, top, bw, Theme.buttonHeight(getFont()), focus);
        int arrowX = bx + bw - Theme.BUTTON_PAD_X - Theme.ARROW_WIDTH;
        g.setColor(focus ? Theme.BUTTON_TEXT_FOCUS : Theme.BUTTON_TEXT);
        Theme.drawCentered(g, currentText(), bx + Theme.BUTTON_PAD_X, textY, arrowX - bx - Theme.BUTTON_PAD_X);
        Theme.drawArrow(g, arrowX, top + Theme.ARROW_TOP, focus);
        g.setColor(themeForeground());
    }

    @Override
    protected boolean navigationMovement(int dx, int dy, int status, int time) {
        if (Theme.on()) return false;   // movement changes focus; a click opens the list
        if (choices.length == 0) return false;
        int delta = dx != 0 ? dx : dy;
        if (delta == 0) return false;
        int n = choices.length;
        int next = ((getSelectedIndex() + (delta > 0 ? 1 : -1)) % n + n) % n;
        setSelectedIndex(next, CONTEXT_CHANGE_OPTION);
        return true;
    }

    @Override
    protected boolean navigationClick(int status, int time) {
        if (!Theme.on() || choices.length == 0 || !isEditable()) return false;
        net.rim.device.api.ui.Screen screen = getScreen();
        net.rim.device.api.ui.UiApplication app = net.rim.device.api.ui.UiApplication.getUiApplication();
        if (screen == null || app == null) return false;
        net.rim.device.api.ui.XYRect r = new net.rim.device.api.ui.XYRect(0, 0, getWidth(), getHeight());
        transformToScreen(r);
        int bx = getWidth() - Math.min(buttonWidth(), getWidth());
        app.pushScreen(new ChoiceListScreen(this, screen.getLeft() + r.x + bx, screen.getTop() + r.y));
        return true;
    }
}
