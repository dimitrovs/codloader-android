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
import net.rim.device.api.system.Application;

/** Top-level UI surface; lives on the UiApplication screen stack. */
public abstract class Screen extends Manager {

    public static final int MENU_DEFAULT = 0;

    // Real RIM style bits (verified against 7.1 constant values).
    public static final long DEFAULT_MENU = 0x10000L;
    public static final long DEFAULT_CLOSE = 0x20000L;
    public static final long NO_SYSTEM_MENU_ITEMS = 0x40000L;

    private Field focusField;
    boolean displayed;
    /** The screen's content manager: add() delegates into it (real BB semantics). */
    private Manager delegate;

    public Screen(long style) {
        super(style);
    }

    public Screen(Manager delegate) {
        this(delegate, 0);
    }

    public Screen(Manager delegate, long style) {
        super(style);
        setDelegate(delegate);
    }

    protected final void setDelegate(Manager delegate) {
        if (delegate == null || this.delegate != null) return;
        this.delegate = delegate;
        super.add(delegate);
    }

    public Manager getDelegate() { return delegate; }

    @Override
    public void add(Field field) {
        if (delegate != null && field != delegate) delegate.add(field);
        else super.add(field);
    }

    @Override
    public void insert(Field field, int index) {
        if (delegate != null && field != delegate) delegate.insert(field, index);
        else super.insert(field, index);
    }

    @Override
    public void delete(Field field) {
        if (delegate != null && field != delegate) delegate.delete(field);
        else super.delete(field);
    }

    @Override
    public void deleteAll() {
        if (delegate != null) delegate.deleteAll();
        else super.deleteAll();
    }

    @Override
    public void replace(Field oldField, Field newField) {
        if (delegate != null && oldField != delegate) delegate.replace(oldField, newField);
        else super.replace(oldField, newField);
    }

    /** Deletes a range of fields from this screen's manager. */
    public void deleteRange(int start, int count) {
        Manager m = delegate != null ? delegate : this;
        for (int i = 0; i < count; i++) m.delete(m.getField(start));
    }

    // ---- lifecycle ----
    protected void onDisplay() {}
    protected void onUndisplay() {}
    protected void onExposed() {}
    /** Called when the screen's application moves to or from the foreground. */
    protected void onVisibilityChange(boolean visible) {}
    protected void onObscured() {}
    protected void onUiEngineAttached(boolean attached) {}

    public boolean isDisplayed() { return displayed; }

    /** Pops this screen; once the display stack is empty, exits (real BB behavior). */
    public void close() {
        UiApplication app = UiApplication.getUiApplication();
        if (app == null) return;
        boolean wasDisplayed = displayed;
        app.popScreen(this);
        if (wasDisplayed && app.getScreenCount() == 0) {
            dev.codloader.runtime.Device.requestExit(0);
        }
    }

    /**
     * Close event: if the screen is dirty, {@link #onSavePrompt()} decides
     * whether closing proceeds; then the screen closes.
     */
    public boolean onClose() {
        if (isDirty() && !onSavePrompt()) return false;
        close();
        return true;
    }

    /** Prompt the user to save before closing. Neutral default: proceed with close. */
    protected boolean onSavePrompt() { return true; }

    /** Saves the screen's contents; default verifies the data then delegates to {@link #save()}. */
    protected boolean onSave() {
        if (!isDataValid()) return false;
        try {
            save();
        } catch (java.io.IOException e) {
            return false;
        }
        setDirty(false);
        return true;
    }

    /** Invoked when the screen should save its contents. Default does nothing. */
    public void save() throws java.io.IOException {}

    /** Whether the data on this screen is valid. */
    public boolean isDataValid() { return true; }

    /**
     * Menu key pressed: builds this screen's menu (plus the system's
     * "Switch Application" entry) and shows it.
     */
    public boolean onMenu(int instance) {
        net.rim.device.api.ui.component.Menu menu = getMenu(instance);
        menu.add(new MenuItem("Switch Application", 0, Integer.MAX_VALUE) {
            @Override public void run() { dev.codloader.home.SystemUi.switchApplication(); }
        });
        if (menu.getSize() <= 1) return false;
        menu.show();
        return true;
    }

    /** Retrieves this screen's menu (populated via {@link #makeMenu}). */
    public net.rim.device.api.ui.component.Menu getMenu(int instance) {
        net.rim.device.api.ui.component.Menu menu = new net.rim.device.api.ui.component.Menu();
        makeMenu(menu, instance);
        return menu;
    }

    public MenuItem getDefaultMenuItem(int instance) { return null; }

    private boolean defaultClose = true;

    public void setDefaultClose(boolean defaultClose) { this.defaultClose = defaultClose; }

    public boolean trackwheelRoll(int amount, int status, int time) { return false; }

    private net.rim.device.api.ui.menu.ContextMenuProvider contextMenuProvider;

    public void setContextMenuProvider(net.rim.device.api.ui.menu.ContextMenuProvider provider) {
        contextMenuProvider = provider;
    }

    public net.rim.device.api.ui.menu.ContextMenuProvider getContextMenuProvider() {
        return contextMenuProvider;
    }

    // ---- per-screen input settings (attribute keys are small ints; see TouchscreenSettings) ----
    private static final int MAX_INPUT_ATTRIBUTE = 32;
    private final java.util.Hashtable<Integer, Integer> inputSettings = new java.util.Hashtable<>();

    /** Applies the set attributes of {@code settings} to this screen. */
    public void addInputSettings(net.rim.device.api.ui.input.InputSettings settings) {
        if (settings == null) return;
        for (int k = 0; k < MAX_INPUT_ATTRIBUTE; k++) {
            int v = settings.get(k);
            if (v != -1) inputSettings.put(k, v);
        }
    }

    /** Fills {@code settings} with this screen's stored attribute values. */
    public void getInputSettings(net.rim.device.api.ui.input.InputSettings settings) {
        if (settings == null) return;
        for (java.util.Enumeration<Integer> e = inputSettings.keys(); e.hasMoreElements();) {
            Integer k = e.nextElement();
            settings.set(k, inputSettings.get(k));
        }
    }

    /** Removes the attributes set in {@code settings} from this screen. */
    public void removeInputSettings(net.rim.device.api.ui.input.InputSettings settings) {
        if (settings == null) return;
        for (int k = 0; k < MAX_INPUT_ATTRIBUTE; k++) {
            if (settings.get(k) != -1) inputSettings.remove(k);
        }
    }

    /** Removes all custom input settings for this screen. */
    public void clearInputSettings() { inputSettings.clear(); }

    private VirtualKeyboard virtualKeyboard;

    public VirtualKeyboard getVirtualKeyboard() {
        if (virtualKeyboard == null) virtualKeyboard = new VirtualKeyboard();
        return virtualKeyboard;
    }

    public void setTrackballSensitivityXOffset(int offset) {}

    public void setTrackballSensitivityYOffset(int offset) {}

    public void setTrackballFilter(int filter) {}

    public void setCursorInputMode(boolean enable) {}

    /** Scrolling is not modeled; regions are always considered visible. */
    public void ensureRegionVisible(Field field, int x, int y, int width, int height) {}

    /** The local screen directly above this one on the display stack, or null. */
    public Screen getScreenAbove() {
        UiApplication app = UiApplication.getUiApplication();
        return app == null ? null : app.screenAbove(this);
    }

    /** The local screen directly below this one on the display stack, or null. */
    public Screen getScreenBelow() {
        UiApplication app = UiApplication.getUiApplication();
        return app == null ? null : app.screenBelow(this);
    }

    /** The application that owns this screen, or null if not attached. */
    public Application getApplication() {
        return displayed ? UiApplication.getUiApplication() : null;
    }

    /** Graphics context for direct drawing to the display (valid for the current event only). */
    public Graphics getGraphics() { return Graphics.forDevice(); }

    public boolean isGlobal() { return false; }

    /** Synchronous repaint of the whole display (Game calls this every frame). */
    public void doPaint() {
        UiApplication app = UiApplication.getUiApplication();
        if (app == null) return;
        if (dev.codloader.runtime.Device.get().isDispatchThread()) {
            app.paintAll();
        } else {
            app.repaintRequested();
        }
    }

    protected void makeMenu(net.rim.device.api.ui.component.Menu menu, int instance) {}

    // ---- layout ----
    public void doLayout() {
        layout(Device.WIDTH, Device.HEIGHT);
        setExtent(Device.WIDTH, Device.HEIGHT);
        setPosition(0, 0);
    }

    @Override
    protected void sublayout(int width, int height) {
        // default: lay out children full-screen, stacked at origin
        for (int i = 0; i < getFieldCount(); i++) {
            Field f = getField(i);
            layoutChild(f, width, height);
            setPositionChild(f, 0, 0);
        }
        setExtent(width, height);
    }

    public void requestRepaint() {
        UiApplication app = UiApplication.getUiApplication();
        if (app != null) app.repaintRequested();
    }

    private volatile boolean needsRelayout;

    /** Mark the screen as needing a fresh layout pass before the next paint. */
    public void requestRelayout() {
        needsRelayout = true;
        requestRepaint();
    }

    /** Re-run layout if the field tree changed since the last paint. */
    void relayoutIfNeeded() {
        if (needsRelayout && displayed) {
            needsRelayout = false;
            doLayout();
        }
    }

    // ---- focus ----
    void collectFocusables(Manager m, java.util.List<Field> out) {
        for (int i = 0; i < m.getFieldCount(); i++) {
            Field f = m.getField(i);
            if (f.isFocusable()) out.add(f);
            if (f instanceof Manager sub) collectFocusables(sub, out);
        }
    }

    /** Give the first focusable field focus when the screen appears. */
    void focusFirst() {
        if (getFieldWithFocus() != null) return;
        java.util.List<Field> fs = new java.util.ArrayList<>();
        collectFocusables(this, fs);
        if (!fs.isEmpty()) setFocusField(fs.get(0));
    }

    @Override
    protected boolean navigationMovement(int dx, int dy, int status, int time) {
        Field f = getFieldWithFocus();
        if (f != null && f != this && f.navigationMovement(dx, dy, status, time)) return true;
        int dir = dy != 0 ? dy : dx;
        if (dir == 0) return false;
        java.util.List<Field> fs = new java.util.ArrayList<>();
        collectFocusables(this, fs);
        if (fs.isEmpty()) return false;
        int idx = f != null ? fs.indexOf(f) : -1;
        int next = idx < 0 ? (dir > 0 ? 0 : fs.size() - 1) : idx + (dir > 0 ? 1 : -1);
        if (next < 0 || next >= fs.size()) return true;   // consumed at the edge
        setFocusField(fs.get(next));
        requestRepaint();
        return true;
    }

    void setFocusField(Field f) {
        if (focusField == f) return;
        if (focusField != null) focusField.onUnfocus();
        focusField = f;
        if (f != null) f.onFocus(0);
    }

    public Field getFieldWithFocus() { return focusField; }
    public Field getLeafFieldWithFocus() { return focusField; }

    // ---- painting (called by the UI engine) ----
    protected void paintScreen(Graphics g) {
        paintBackground(g);
        g.setColor(themeForegroundColor());
        paint(g);
    }

    /** Default text colour on this kind of screen (codloader-internal). */
    public int themeForegroundColor() { return 0x000000; }

    @Override
    protected void paintBackground(Graphics graphics) {
        if (getBackground() != null) {
            super.paintBackground(graphics);
        } else {
            graphics.clear();
        }
    }

    // ---- input entry (called by the UI engine; returns consumed) ----
    protected boolean keyCharUnhandled(char key, int status, int time) {
        if (key == Keypad.KEY_ESCAPE) {
            return onClose();
        }
        return false;
    }

    public final boolean dispatchKeyChar(char key, int status, int time) {
        if (keyChar(key, status, time)) return true;
        return keyCharUnhandled(key, status, time);
    }

    private Field touchDownField;

    /**
     * Deliver one touch. A screen that consumes the event owns the gesture.
     * Otherwise a finger-up on the same field that received the finger-down
     * is a click, which is how dialog buttons work on a touch device.
     */
    public boolean dispatchTouch(int kind, int x, int y, int time) {
        if (touchEvent(new TouchEvent(kind, x, y, time))) {
            touchDownField = null;
            return true;
        }
        if (kind == TouchEvent.CANCEL) {
            touchDownField = null;
            return false;
        }
        Field hit = fieldAt(this, x - getLeft(), y - getTop());
        if (kind == TouchEvent.DOWN) {
            touchDownField = hit;
            if (hit != null && hit.isFocusable()) hit.setFocus();
            return hit != null;
        }
        if (kind == TouchEvent.UP) {
            Field down = touchDownField;
            touchDownField = null;
            if (hit != null && hit == down) return hit.navigationClick(0, time);
        }
        return false;
    }

    /** Deepest field under a point in this manager's coordinates, or null. */
    private static Field fieldAt(Manager manager, int x, int y) {
        for (int i = manager.getFieldCount() - 1; i >= 0; i--) {
            Field f = manager.getField(i);
            int lx = x - f.getLeft();
            int ly = y - f.getTop();
            if (lx < 0 || ly < 0 || lx >= f.getWidth() || ly >= f.getHeight()) continue;
            if (f instanceof Manager sub) {
                Field deeper = fieldAt(sub, lx, ly);
                if (deeper != null) return deeper;
                continue;
            }
            return f;
        }
        return null;
    }
}
