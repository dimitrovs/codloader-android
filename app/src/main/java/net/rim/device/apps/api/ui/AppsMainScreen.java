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

package net.rim.device.apps.api.ui;

import net.rim.device.api.ui.Screen;
import net.rim.device.api.ui.component.Menu;

/** Base screen used by RIM's bundled applications. */
public class AppsMainScreen extends Screen {

    public AppsMainScreen() {
        this(0);
    }

    public AppsMainScreen(long style) {
        super(style);
    }

    public boolean invokeAction(int action) {
        return false;
    }

    @Override
    public void makeMenu(Menu menu, int instance) {
    }

    public void setHelp(int helpId) {}

    @Override

    public boolean onMenu(int instance) {
        return false;
    }
}
