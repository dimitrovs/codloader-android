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

import dev.codloader.runtime.Device;
import net.rim.device.api.ui.Font;
import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.Screen;
import net.rim.device.api.ui.Theme;
import net.rim.device.api.ui.UiApplication;
import net.rim.device.api.ui.XYRect;

/**
 * The drop-down list a choice field opens when clicked: one row per choice,
 * the current one highlighted; movement changes the highlight, a click picks
 * it, Escape leaves the field unchanged. codloader-internal.
 */
final class ChoiceListScreen extends Screen {
    /** Row inset from the box edge (border_inplace.png), measured on the 9930 simulator. */
    private static final int LEFT = 8, TOP = 8, RIGHT = 8, BOTTOM = 8;
    /** Extra row width beyond the widest choice. */
    private static final int ROW_EXTRA = 27;
    /** The box image is this far right of the field's button image. */
    private static final int BOX_DX = 11;

    private final ChoiceField field;
    private final int anchorX, anchorY;   // screen position of the field's button image
    private int highlight;
    private int scroll;                   // rows scrolled off the top, in pixels

    ChoiceListScreen(ChoiceField field, int anchorX, int anchorY) {
        super(0);
        this.field = field;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.highlight = Math.max(0, field.getSelectedIndex());
    }

    private Font font() { return field.getFont(); }
    private int rowHeight() { return Theme.buttonHeight(font()); }

    private int rowWidth() {
        int max = 0;
        for (int i = 0, n = field.getSize(); i < n; i++) {
            Object c = field.getChoice(i);
            if (c != null) max = Math.max(max, font().getAdvance(c.toString()));
        }
        return max + ROW_EXTRA;
    }

    @Override
    public void doLayout() {
        layout(Device.WIDTH, Device.HEIGHT);
    }

    @Override
    protected void sublayout(int width, int height) {
        int rh = rowHeight();
        int w = rowWidth() + LEFT + RIGHT;
        int h = field.getSize() * rh + TOP + BOTTOM;
        int minY = 0, maxY = height - h;
        int y;
        if (maxY < minY) {
            // taller than the display: fill it and scroll
            y = minY;
            h = height;
            ensureVisible(h);
        } else {
            // put the current choice over the field, as far as the display allows
            y = Math.max(minY, Math.min(maxY, anchorY - TOP - highlight * rh));
        }
        int x = Math.max(0, Math.min(width - w, anchorX + BOX_DX));
        setExtent(w, h);
        setPosition(x, y);
    }

    private void ensureVisible(int h) {
        int rh = rowHeight();
        int visible = h - TOP - BOTTOM;
        int top = highlight * rh;
        if (top < scroll) scroll = top;
        if (top + rh > scroll + visible) scroll = top + rh - visible;
        scroll = Math.max(0, Math.min(scroll, field.getSize() * rh - visible));
    }

    @Override
    protected void paintBackground(Graphics g) {
        Theme.drawInplaceFrame(g, getWidth(), getHeight());
    }

    @Override
    protected void paint(Graphics g) {
        int rh = rowHeight(), rw = rowWidth();
        g.setFont(font());
        boolean pushed = g.pushContext(new XYRect(LEFT, 1, rw, getHeight() - 2), 0, 0);
        try {
            if (!pushed) return;
            for (int i = 0, n = field.getSize(); i < n; i++) {
                int y = TOP + i * rh - scroll;
                if (y + rh <= 0 || y >= getHeight()) continue;
                if (i == highlight) Theme.fillFocus(g, LEFT, y, rw, rh);
                Object c = field.getChoice(i);
                String text = c == null ? "" : c.toString();
                g.setColor(Theme.POPUP_TEXT);
                g.drawText(text, LEFT + rw - font().getAdvance(text), y + Theme.BUTTON_PAD_TOP);
            }
        } finally {
            g.popContext();
        }
    }

    @Override
    public int themeForegroundColor() { return Theme.POPUP_TEXT; }

    @Override
    protected boolean navigationMovement(int dx, int dy, int status, int time) {
        int next = Math.max(0, Math.min(field.getSize() - 1, highlight + Integer.signum(dy)));
        if (next != highlight) {
            highlight = next;
            ensureVisible(getHeight());
            invalidate();
        }
        return true;
    }

    @Override
    protected boolean navigationClick(int status, int time) {
        UiApplication.getUiApplication().popScreen(this);
        if (highlight != field.getSelectedIndex()) {
            field.setSelectedIndex(highlight, ChoiceField.CONTEXT_CHANGE_OPTION);
        }
        return true;
    }

    @Override
    protected boolean keyChar(char key, int status, int time) {
        if (key == '\n' || key == ' ') return navigationClick(status, time);
        return super.keyChar(key, status, time);
    }

    @Override
    public void close() {
        UiApplication.getUiApplication().popScreen(this);
    }
}
