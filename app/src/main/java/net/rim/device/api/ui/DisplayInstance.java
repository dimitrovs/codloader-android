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

package net.rim.device.api.ui;

import dev.codloader.runtime.Device;

public class DisplayInstance {

    DisplayInstance() {}

    public int getWidth() {
        return Device.WIDTH;
    }

    public int getHeight() {
        return Device.HEIGHT;
    }

    public int getOrientation() {
        // 32 portrait, 16 landscape. Game.getLayoutGroup switches on this.
        return Device.HEIGHT > Device.WIDTH ? 32 : 16;
    }

    public int getCurrentDirection() {
        return 1;
    }
}
