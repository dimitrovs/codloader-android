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

import net.rim.device.api.ui.Manager;
import net.rim.device.api.ui.Screen;
import net.rim.device.api.ui.TouchEvent;

/** A screen that occupies the entire display. */
public class FullScreen extends Screen {

    public FullScreen() {
        this(0);
    }

    public FullScreen(long style) {
        super(style);
    }

    public FullScreen(Manager delegate, long style) {
        super(delegate, style);
    }

    @Override
    public boolean keyControl(char ch, int status, int time) {
        return super.keyControl(ch, status, time);
    }

    @Override
    public boolean keyDown(int keycode, int time) {
        return super.keyDown(keycode, time);
    }

    @Override
    public boolean onMenu(int instance) {
        return super.onMenu(instance);
    }

    @Override
    public void onUiEngineAttached(boolean attached) {
        super.onUiEngineAttached(attached);
    }

    @Override
    public boolean touchEvent(TouchEvent message) {
        return super.touchEvent(message);
    }
}
