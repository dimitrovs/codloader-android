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
import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.Manager;
import net.rim.device.api.ui.MenuItem;
import net.rim.device.api.ui.component.LabelField;

/** A full screen with banner/title/status sections and a vertical content manager. */
public class MainScreen extends FullScreen {

    private static final int TITLE_HEIGHT = 30;

    private Field bannerField, titleField, statusField;
    private int titleTop, titleAreaHeight;
    private final java.util.List<MenuItem> menuItems = new java.util.ArrayList<>();

    public MainScreen() {
        this(0);
    }

    public MainScreen(long style) {
        super(new VerticalFieldManager(), style);
    }

    /** The subordinate vertical field manager holding the scrollable section. */
    public Manager getMainManager() {
        return getDelegate();
    }

    // ---- title / banner / status sections ----
    public void setTitle(String title) {
        setTitle(title == null ? null : new LabelField(title));
    }

    /** Sets the title section's field (real BB keeps the field, not its text). */
    public void setTitle(Field field) {
        titleField = field;
        updateLayout();
        invalidate();
    }

    /** Sets the banner section's field (shown above the title). */
    public void setBanner(Field banner) {
        bannerField = banner;
        updateLayout();
        invalidate();
    }

    /** Sets the status section's field (shown at the bottom of the screen). */
    public void setStatus(Field status) {
        statusField = status;
        updateLayout();
        invalidate();
    }

    // ---- screen menu ----
    /** Adds an item to the menu built by the default {@link #makeMenu}. */
    public void addMenuItem(MenuItem item) {
        if (item != null) menuItems.add(item);
    }

    public void removeMenuItem(MenuItem item) {
        menuItems.remove(item);
    }

    public void removeAllMenuItems() {
        menuItems.clear();
    }

    @Override
    protected void makeMenu(net.rim.device.api.ui.component.Menu menu, int instance) {
        for (MenuItem item : menuItems) menu.add(item);
    }

    // ---- field access forwards to the scrollable section (documented MainScreen behavior) ----
    @Override
    public int getFieldCount() {
        Manager d = getDelegate();
        return d != null ? d.getFieldCount() : super.getFieldCount();
    }

    @Override
    public Field getField(int index) {
        Manager d = getDelegate();
        return d != null ? d.getField(index) : super.getField(index);
    }

    @Override
    public int getFieldWithFocusIndex() {
        Manager d = getDelegate();
        return d != null ? d.getFieldWithFocusIndex() : super.getFieldWithFocusIndex();
    }

    // ---- layout & paint ----
    @Override
    protected void sublayout(int width, int height) {
        int y = 0;
        if (bannerField != null) {
            layoutChild(bannerField, width, height);
            setPositionChild(bannerField, 0, y);
            y += bannerField.getHeight();
        }
        if (titleField != null) {
            layoutChild(titleField, Math.max(0, width - 12), height);
            titleTop = y;
            titleAreaHeight = Math.max(TITLE_HEIGHT, titleField.getHeight() + 8);
            setPositionChild(titleField, 6, y + (titleAreaHeight - titleField.getHeight()) / 2);
            y += titleAreaHeight;
        }
        int statusHeight = 0;
        if (statusField != null) {
            layoutChild(statusField, width, Math.max(0, height - y));
            statusHeight = statusField.getHeight();
            setPositionChild(statusField, 0, height - statusHeight);
        }
        Manager d = getDelegate();
        if (d != null) {
            layoutChild(d, width, Math.max(0, height - y - statusHeight));
            setPositionChild(d, 0, y);
        }
        setExtent(width, height);
    }

    @Override
    protected void paint(Graphics graphics) {
        super.paint(graphics);   // content (delegate manager)
        if (titleField != null) {
            int oldColor = graphics.getColor();
            graphics.setColor(0x1A1A1A);
            graphics.fillRect(0, titleTop, getWidth(), titleAreaHeight);
            graphics.setColor(0x666666);
            int sepY = titleTop + titleAreaHeight - 1;
            graphics.drawLine(0, sepY, getWidth() - 1, sepY);
            graphics.setColor(0xFFFFFF);
            paintChild(graphics, titleField);
            graphics.setColor(oldColor);
        }
        if (bannerField != null) paintChild(graphics, bannerField);
        if (statusField != null) paintChild(graphics, statusField);
    }
}
