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

package net.rim.device.api.system;

/** Process launcher the application-manager app and the permissions proxy share. */
public class ApplicationManager {
    private static ApplicationManager instance;

    protected ApplicationManager() {}

    public static ApplicationManager getApplicationManager() {
        if (instance == null) instance = new ApplicationManagerImpl();
        return instance;
    }

    static void register(ApplicationManager manager) {
        instance = manager;
    }

    /** Module launch has no separate process here; the call returns. */
    public void launch(String moduleName) {}
}
