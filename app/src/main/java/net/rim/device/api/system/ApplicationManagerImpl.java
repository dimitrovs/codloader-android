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

import net.rim.device.internal.system.ApplicationManagerInternal;

/**
 * Concrete manager created by {@code ApplicationManagerApp.main}.
 * Implements the internal interface the permissions proxy casts to.
 */
public class ApplicationManagerImpl extends ApplicationManager implements ApplicationManagerInternal {
    public ApplicationManagerImpl() {
        register(this);
    }

    @Override
    public void clearPermissionsRequestingProcess() {}

    @Override
    public void clearApplicationPermissionsProxyProcess() {}
}
