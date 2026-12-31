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
import dev.codloader.runtime.InputMapper;
import net.rim.device.api.system.Application;

import java.util.ArrayList;
import java.util.List;

/** Application with a screen stack and the paint/input pump. */
public class UiApplication extends Application implements InputMapper.EventSink {

    private static UiApplication uiInstance;
    private final List<Screen> screens = new ArrayList<>();
    private volatile boolean repaintPending;

    protected UiApplication() {
        uiInstance = this;   // a relaunch replaces the previous application
        InputMapper.setSink(this);
    }

    public static UiApplication getUiApplication() {
        return uiInstance;
    }

    /** Same lock as {@link Application#getEventLock()}. */
    public static Object getEventLock() {
        return Application.getEventLock();
    }

    /** Push a screen and pump events until it is popped (modal). */
    public void pushModalScreen(Screen screen) {
        pushScreen(screen);
        Device dev = Device.get();
        if (!dev.isDispatchThread()) {
            System.err.println("[codloader] pushModalScreen() called off the dispatch thread;"
                    + " returning without nested event pump");
            return;
        }
        while (screen.isDisplayed()) {
            if (!dev.pumpOne()) break;
        }
    }

    public void requestBackground() {}

    public void requestForeground() {}

    public UiEngineInstance getUiEngineInstance() {
        return Ui.getUiEngineInstance();
    }

    // ---- screen stack ----
    public void pushScreen(Screen screen) {
        synchronized (screens) {
            screens.add(screen);
        }
        screen.displayed = true;
        screen.doLayout();
        screen.focusFirst();
        screen.onDisplay();
        screen.onUiEngineAttached(true);
        repaintRequested();
    }

    public void popScreen(Screen screen) {
        synchronized (screens) {
            screens.remove(screen);
        }
        screen.displayed = false;
        screen.onUndisplay();
        screen.onUiEngineAttached(false);
        repaintRequested();
    }

    public Screen getActiveScreen() {
        synchronized (screens) {
            return screens.isEmpty() ? null : screens.get(screens.size() - 1);
        }
    }

    /** Lay every displayed screen out again at the current device size. */
    public void relayoutAll() {
        List<Screen> snapshot;
        synchronized (screens) {
            snapshot = new ArrayList<>(screens);
        }
        for (Screen s : snapshot) {
            if (s.isDisplayed()) s.requestRelayout();
        }
    }

    public int getScreenCount() {
        synchronized (screens) {
            return screens.size();
        }
    }

    /** Local screen directly above {@code s} on the stack, or null (for Screen.getScreenAbove). */
    Screen screenAbove(Screen s) {
        synchronized (screens) {
            int i = screens.indexOf(s);
            return i >= 0 && i + 1 < screens.size() ? screens.get(i + 1) : null;
        }
    }

    /** Local screen directly below {@code s} on the stack, or null (for Screen.getScreenBelow). */
    Screen screenBelow(Screen s) {
        synchronized (screens) {
            int i = screens.indexOf(s);
            return i > 0 ? screens.get(i - 1) : null;
        }
    }

    // ---- global screens: no cross-application display here, so they share the one stack ----
    /** UiEngine.GLOBAL_MODAL (real RIM value 1). */
    private static final int GLOBAL_MODAL_FLAG = 1;

    public void pushGlobalScreen(Screen screen, int priority, int flags) {
        if ((flags & GLOBAL_MODAL_FLAG) != 0) pushModalScreen(screen);
        else pushScreen(screen);
    }

    /** Deprecated form of {@link #pushGlobalScreen(Screen, int, int)}. */
    public void pushGlobalScreen(Screen screen, int priority, boolean inputRequired) {
        pushScreen(screen);
    }

    /** Deprecated: enqueue a global status screen (shown immediately here). */
    public void queueStatus(Screen screen, int priority, boolean inputRequired) {
        pushScreen(screen);
    }

    /** Deprecated: dismiss a global status screen. */
    public void dismissStatus(Screen screen) {
        popScreen(screen);
    }

    // ---- painting control ----
    private int suspendPaintingCount;

    /** Suspends or resumes repainting; resuming triggers a repaint. */
    public void suspendPainting(boolean suspend) {
        if (suspend) {
            suspendPaintingCount++;
        } else {
            if (suspendPaintingCount == 0)
                throw new IllegalStateException("painting not suspended");
            if (--suspendPaintingCount == 0) repaintRequested();
        }
    }

    public boolean isPaintingSuspended() { return suspendPaintingCount > 0; }

    /** Repaints the entire display. */
    public void repaint() {
        if (Device.get().isDispatchThread()) paintAll();
        else repaintRequested();
    }

    /** Updates the display for all the screens in this application. */
    public void updateDisplay() { repaint(); }

    /** Re-lays out all screens and repaints. */
    public void relayout() {
        List<Screen> snapshot;
        synchronized (screens) {
            snapshot = new ArrayList<>(screens);
        }
        for (Screen s : snapshot) s.requestRelayout();
    }

    /** Coalesced repaint: post one paint event per burst. */
    public void repaintRequested() {
        if (repaintPending) return;
        repaintPending = true;
        Device.get().post(() -> {
            repaintPending = false;
            paintAll();
        });
    }

    private static final boolean DEBUG = Boolean.getBoolean("codloader.debug");

    // ---- foreground/background (driven by the system UI: home screen, app switcher) ----

    private static volatile boolean inBackground;

    /** codloader-internal: the app leaves the display; it keeps running but stops drawing. */
    public void systemBackground(Runnable whenDone) {
        if (inBackground) { if (whenDone != null) whenDone.run(); return; }
        Device.get().post(() -> {
            Screen s = getActiveScreen();
            if (s != null) {
                try { s.onVisibilityChange(false); s.onObscured(); } catch (Throwable t) { t.printStackTrace(); }
            }
            try { deactivate(); } catch (Throwable t) { t.printStackTrace(); }
            paintAll();          // leave an up-to-date frame behind (the app may have paused itself)
            inBackground = true;
            if (whenDone != null) whenDone.run();
        });
    }

    /** codloader-internal: the app is shown again. */
    public void systemForeground() {
        inBackground = false;
        Device.get().post(() -> {
            try { activate(); } catch (Throwable t) { t.printStackTrace(); }
            Screen s = getActiveScreen();
            if (s != null) {
                try { s.onVisibilityChange(true); s.onExposed(); } catch (Throwable t) { t.printStackTrace(); }
            }
            paintAll();
        });
    }

    /** codloader-internal: paint the app's screens now (used to refresh the frame under an overlay). */
    public static boolean isInBackground() { return inBackground; }

    public static void systemReset() {
        inBackground = false;
        uiInstance = null;
    }

    void paintAll() {
        if (suspendPaintingCount > 0 || inBackground) return;
        synchronized (Device.get().paintLock) {
            paintAllLocked();
        }
    }

    private void paintAllLocked() {
        List<Screen> snapshot;
        synchronized (screens) {
            snapshot = new ArrayList<>(screens);
        }
        Graphics g = Graphics.forDevice();
        for (Screen s : snapshot) {
            s.relayoutIfNeeded();
            if (s.getWidth() == 0) s.doLayout();
            if (DEBUG) System.err.println("[ui] paint " + s.getClass().getName()
                    + " " + s.getLeft() + "," + s.getTop() + " " + s.getWidth() + "x" + s.getHeight()
                    + " children=" + s.getFieldCount());
            boolean visible = g.pushContext(new XYRect(s.getLeft(), s.getTop(), s.getWidth(), s.getHeight()),
                    s.getLeft(), s.getTop());
            try {
                // each screen starts from a clean drawing state, whatever the one below left behind
                g.setGlobalAlpha(255);
                if (visible) s.paintScreen(g);
            } catch (Throwable t) {
                System.err.println("[ui] paint failed for " + s.getClass().getName() + ":");
                t.printStackTrace();
            } finally {
                g.popContext();
            }
        }
        Device.get().flush();
    }

    // ---- input delivery (on the event dispatch thread) ----
    private Screen top() { return getActiveScreen(); }

    @Override public void keyChar(char ch, int status, int time) {
        Screen s = top();
        if (s != null) s.dispatchKeyChar(ch, status, time);
    }

    @Override public void keyDown(int keycode, int time) {
        Screen s = top();
        if (s == null) return;
        // an unconsumed menu key opens the screen's menu, as the device's UI engine does
        if (!s.keyDown(keycode, time) && Keypad.key(keycode) == Keypad.KEY_MENU) s.onMenu(0);
    }

    @Override public void keyUp(int keycode, int time) {
        Screen s = top();
        if (s != null) s.keyUp(keycode, time);
    }

    @Override public void navigationMovement(int dx, int dy, int status, int time) {
        Screen s = top();
        if (s != null) s.navigationMovement(dx, dy, status, time);
    }

    @Override public void navigationClick(int status, int time) {
        Screen s = top();
        if (s != null) s.navigationClick(status, time);
    }

    @Override public void navigationUnclick(int status, int time) {
        Screen s = top();
        if (s != null) s.navigationUnclick(status, time);
    }

    @Override public void touch(int event, int x, int y, int time) {
        Screen s = top();
        if (s != null) s.dispatchTouch(event, x, y, time);
    }
}
