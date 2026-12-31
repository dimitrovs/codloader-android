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

/**
 * Screen shown while an application-permissions proxy is in front.
 * The permissions-proxy application invokes these three methods.
 */
public interface ApplicationPermissionsProxyScreen {
    void alertProxyFinishedShowingScreenListener();

    Screen getScreenToShowOnProxy();

    boolean showAsGlobalScreen();
}
