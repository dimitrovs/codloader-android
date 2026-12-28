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

package net.rim.device.api.ui.component;

import net.rim.device.api.ui.MenuItem;

import java.util.ArrayList;
import java.util.List;

public class Menu {

    // values match the documented RIM constants (apps inline them)
    public static final int CANCELLED = -1;
    public static final int UNDEFINED = -1;
    public static final long SORTED = 1L << 16;
    public static final int INSTANCE_DEFAULT = 0;
    public static final int INSTANCE_CONTEXT = 0x10000;
    public static final int INSTANCE_CONTEXT_SELECTION = 0x10001;
    public static final int MENU_POPUP = 0x11000;
    public static final int INSTANCE_FROM_MENU_KEY = 1 << 30;

    private final List<MenuItem> items = new ArrayList<>();
    private MenuItem defaultItem;

    public Menu() {
        this(0);
    }

    public Menu(long style) {}

    /** Adds an item, keeping items ordered by ordinal (real BB ordering); null is ignored. */
    public void add(MenuItem item) {
        if (item == null) return;
        int i = items.size();
        while (i > 0 && items.get(i - 1).getOrdinal() > item.getOrdinal()) i--;
        items.add(i, item);
    }

    /** Add a separator item after the last item; returns its position. */
    public int addSeparator() {
        items.add(MenuItem.separator(items.size()));
        return items.size() - 1;
    }

    public void deleteItem(int position) {
        if (position >= 0 && position < items.size()) {
            MenuItem removed = items.remove(position);
            if (removed == defaultItem) defaultItem = null;
        }
    }

    public void deleteAll() {
        items.clear();
        defaultItem = null;
    }

    public int getSize() { return items.size(); }
    public MenuItem getItem(int i) { return items.get(i); }

    public MenuItem getDefault() { return defaultItem; }

    public void setDefault(MenuItem item) { defaultItem = item; }

    public void setDefault(int position) {
        if (position >= 0 && position < items.size()) defaultItem = items.get(position);
    }

    private MenuScreen screen;

    public boolean isDisplayed() { return screen != null && screen.isDisplayed(); }

    /**
     * Shows the menu and blocks (pumping events) until an item is chosen or
     * the menu is dismissed; the chosen item is run. Returns its position,
     * or {@link #CANCELLED}.
     */
    public int show() {
        dev.codloader.runtime.Device device = dev.codloader.runtime.Device.get();
        net.rim.device.api.ui.UiApplication app = net.rim.device.api.ui.UiApplication.getUiApplication();
        if (app == null || !device.isDispatchThread() || !net.rim.device.api.ui.Theme.on()) return CANCELLED;

        // separators only between items: none leading, trailing or doubled
        List<MenuItem> shown = new ArrayList<>();
        for (MenuItem m : items) {
            if (m.isSeparator() && (shown.isEmpty() || shown.get(shown.size() - 1).isSeparator())) continue;
            shown.add(m);
        }
        while (!shown.isEmpty() && shown.get(shown.size() - 1).isSeparator()) shown.remove(shown.size() - 1);
        if (shown.isEmpty()) return CANCELLED;

        // highlight the default item, else the one with the best (lowest) priority
        int initial = defaultItem != null ? shown.indexOf(defaultItem) : -1;
        if (initial < 0) {
            for (int i = 0; i < shown.size(); i++) {
                MenuItem m = shown.get(i);
                if (m.isSeparator()) continue;
                if (initial < 0 || m.getPriority() < shown.get(initial).getPriority()) initial = i;
            }
        }
        screen = new MenuScreen(shown, initial);
        app.pushScreen(screen);
        while (screen.isDisplayed()) {
            if (!device.pumpOne()) break;
        }
        int r = screen.result();
        screen = null;
        if (r < 0) return CANCELLED;
        MenuItem chosen = shown.get(r);
        chosen.run();
        return items.indexOf(chosen);
    }

    public void close() {
        if (screen != null) screen.close();
    }
}
