package dev.codloader.home;

import dev.codloader.runtime.Device;

/** Minimal Android stub for Screen's "Switch Application" menu item. */
public final class SystemUi {
    public static void switchApplication() {
        Device.requestExit(0);
    }

    private SystemUi() {}
}
