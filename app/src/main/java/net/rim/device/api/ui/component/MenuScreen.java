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
import net.rim.device.api.ui.MenuItem;
import net.rim.device.api.ui.Screen;
import net.rim.device.api.ui.Theme;
import net.rim.device.api.ui.UiApplication;

import java.util.List;

/**
 * The menu-key menu: a dark panel rising from the bottom-left corner with one
 * row per item. Movement changes the highlight, a click runs the item, Escape
 * dismisses. codloader-internal; geometry measured on the 9930 simulator.
 */
final class MenuScreen extends Screen {
    private static final int PAD_X = 7, PAD_TOP = 16, PAD_BOTTOM = 5, SEPARATOR = 3;
    private static final int TEXT = 0xE1E3E5, SEPARATOR_COLOR = 0x43454A;

    private final List<MenuItem> items;
    private final Font font = Font.getDefault();
    private int highlight;
    private int result = Menu.CANCELLED;

    MenuScreen(List<MenuItem> items, int initial) {
        super(0);
        this.items = items;
        this.highlight = initial;
    }

    int result() { return result; }

    private int rowHeight() { return Theme.buttonHeight(font); }

    private int contentHeight() {
        int h = 0;
        for (MenuItem m : items) h += m.isSeparator() ? SEPARATOR : rowHeight();
        return h;
    }

    @Override
    public void doLayout() {
        layout(Device.WIDTH, Device.HEIGHT);
    }

    @Override
    protected void sublayout(int width, int height) {
        int w = 0;
        for (MenuItem m : items) if (!m.isSeparator()) w = Math.max(w, font.getAdvance(m.getText()));
        w = Math.min(width, w + 2 * PAD_X + 1);              // includes the right edge line
        int h = Math.min(height, contentHeight() + PAD_TOP + PAD_BOTTOM + 1);
        setExtent(w, h);
        setPosition(0, height - h);
    }

    @Override
    protected void paintBackground(Graphics g) {
        // border_menu.png has 3 transparent columns/2 rows around its edge line; the
        // left and bottom edges are pushed off-screen so only top and right show
        Theme.drawMenuFrame(g, getWidth(), getHeight());
    }

    @Override
    protected void paint(Graphics g) {
        int rh = rowHeight(), w = getWidth() - 1;
        int y = 1 + PAD_TOP;
        g.setFont(font);
        for (int i = 0; i < items.size(); i++) {
            MenuItem m = items.get(i);
            if (m.isSeparator()) {
                g.setColor(SEPARATOR_COLOR);
                g.fillRect(0, y + 1, w, 1);
                y += SEPARATOR;
                continue;
            }
            if (i == highlight) Theme.fillFocus(g, 0, y, w, rh);
            g.setColor(i == highlight ? Theme.BUTTON_TEXT_FOCUS : TEXT);
            g.drawText(m.getText(), PAD_X, y + Theme.BUTTON_PAD_TOP);
            y += rh;
        }
    }

    @Override
    public int themeForegroundColor() { return TEXT; }

    @Override
    protected boolean navigationMovement(int dx, int dy, int status, int time) {
        int step = Integer.signum(dy);
        if (step == 0) return true;
        for (int i = highlight + step; i >= 0 && i < items.size(); i += step) {
            if (!items.get(i).isSeparator()) {
                highlight = i;
                invalidate();
                break;
            }
        }
        return true;
    }

    @Override
    protected boolean navigationClick(int status, int time) {
        result = highlight;
        UiApplication.getUiApplication().popScreen(this);
        return true;
    }

    @Override
    protected boolean keyChar(char key, int status, int time) {
        if (key == '\n') return navigationClick(status, time);
        return super.keyChar(key, status, time);
    }

    @Override
    public boolean onMenu(int instance) {
        close();   // the menu key toggles the menu
        return true;
    }

    @Override
    public void close() {
        UiApplication.getUiApplication().popScreen(this);
    }
}
