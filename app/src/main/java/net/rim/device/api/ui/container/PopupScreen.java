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
import net.rim.device.api.ui.Screen;
import net.rim.device.api.ui.Theme;

/** A screen drawn as a centered rounded box on top of the screen below it. */
public class PopupScreen extends Screen {

    /** Inner padding between the box edge and the delegate content. */
    protected static final int PADDING = 15;

    public PopupScreen(Manager delegate) {
        this(delegate, 0);
    }

    public PopupScreen(Manager delegate, long style) {
        super(delegate, style);
    }

    @Override
    public void doLayout() {
        // Unlike Screen.doLayout, keep the extent/position computed by
        // sublayout (a centered box) instead of forcing full-screen.
        layout(dev.codloader.runtime.Device.WIDTH, dev.codloader.runtime.Device.HEIGHT);
    }

    @Override
    protected void sublayout(int width, int height) {
        if (!Theme.on()) { plainSublayout(width, height); return; }
        int padW = Theme.POPUP_LEFT + Theme.POPUP_RIGHT, padH = Theme.POPUP_TOP + Theme.POPUP_BOTTOM;
        int maxW = Math.max(0, width - 2 * Theme.POPUP_SCREEN_MARGIN - padW);
        int maxH = Math.max(0, height - 2 * Theme.POPUP_SCREEN_MARGIN - padH);
        int boxW = padW, boxH = padH;
        for (int i = 0; i < getFieldCount(); i++) {
            Field f = getField(i);
            layoutChild(f, maxW, maxH);
            setPositionChild(f, Theme.POPUP_LEFT, Theme.POPUP_TOP);
            boxW = Math.max(boxW, f.getWidth() + padW);
            boxH = Math.max(boxH, f.getHeight() + padH);
        }
        setExtent(boxW, boxH);
        setPosition((width - boxW) / 2, (height - boxH) / 2);
    }

    private void plainSublayout(int width, int height) {
        int maxW = Math.max(0, width - 60);
        int maxH = Math.max(0, height - 60);
        int boxW = 2 * PADDING;
        int boxH = 2 * PADDING;
        for (int i = 0; i < getFieldCount(); i++) {
            Field f = getField(i);
            layoutChild(f, maxW, maxH);
            setPositionChild(f, PADDING, PADDING);
            boxW = Math.max(boxW, f.getWidth() + 2 * PADDING);
            boxH = Math.max(boxH, f.getHeight() + 2 * PADDING);
        }
        boxW = Math.min(boxW, width);
        boxH = Math.min(boxH, height);
        setExtent(boxW, boxH);
        setPosition((width - boxW) / 2, (height - boxH) / 2);
    }

    @Override
    protected void paintBackground(Graphics graphics) {
        int w = getWidth(), h = getHeight();
        if (Theme.on()) {
            Theme.drawPopup(graphics, w, h);
            return;
        }
        graphics.setColor(0xFFFFFF);
        graphics.fillRoundRect(0, 0, w, h, 12, 12);
        graphics.setColor(0x000000);
        graphics.drawRoundRect(0, 0, w, h, 12, 12);
    }

    @Override
    public int themeForegroundColor() { return Theme.on() ? Theme.POPUP_TEXT : 0x000000; }

    @Override
    public int getContentWidth() {
        return Theme.on() ? getWidth() - Theme.POPUP_LEFT - Theme.POPUP_RIGHT : getWidth() - 2 * PADDING;
    }

    @Override
    public int getContentHeight() {
        return Theme.on() ? getHeight() - Theme.POPUP_TOP - Theme.POPUP_BOTTOM : getHeight() - 2 * PADDING;
    }

    public boolean onSave() { return true; }

    /** Popups have no menu-key menu. */
    @Override
    public boolean onMenu(int instance) { return false; }

    @Override

    public boolean keyControl(char ch, int status, int time) {
        return super.keyControl(ch, status, time);
    }

    @Override
    public boolean keyDown(int keycode, int time) {
        return super.keyDown(keycode, time);
    }
}
