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

package net.rim.device.cldc.io.daemon;

import net.rim.device.api.ui.UiApplication;

/**
 * IO daemon started by {@code AppDaemonStartup}. The static methods match the
 * 9860 {@code net_rim_cldc-23} class. Virtual methods match its vtable.
 */
public class ProtocolDaemon extends UiApplication {
    private static ProtocolDaemon instance;

    public ProtocolDaemon() {}

    public static ProtocolDaemon getInstance() {
        if (instance == null) instance = new ProtocolDaemon();
        return instance;
    }

    /** Ensures the singleton exists. The daemon has no separate native thread. */
    public static void start() {
        getInstance();
    }

    @Override
    public boolean acceptsForeground() { return false; }

    public void submitRunnable(Runnable runnable) {
        if (runnable != null) invokeLater(runnable);
    }

    public void startThread(Thread thread) {
        if (thread != null && !thread.isAlive()) thread.start();
    }
}
