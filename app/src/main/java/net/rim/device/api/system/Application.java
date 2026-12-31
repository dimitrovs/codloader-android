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

import dev.codloader.runtime.Device;

import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.atomic.AtomicInteger;

/** Base application class: owns the event dispatch model. */
public class Application {

    private static Application instance;
    private static final Object eventLock = new Object();
    private final Timer timer = new Timer("BlackBerry-timer", true);
    private static final AtomicInteger timerIds = new AtomicInteger(1);

    protected Application() {
        instance = this;   // one application runs at a time; a relaunch replaces the old one
    }

    /** codloader-internal: the application is gone; stop its timers. */
    public void systemShutdown() {
        timer.cancel();
        if (instance == this) instance = null;
    }

    public static Application getApplication() {
        return instance;
    }

    public Object getAppEventLock() {
        return eventLock;
    }

    /** Static accessor for the single application event lock. */
    public static Object getEventLock() {
        return eventLock;
    }

    /** Run on the dispatch thread and wait for completion. */
    public void invokeAndWait(Runnable runnable) {
        Device dev = Device.get();
        if (dev.isDispatchThread()) {
            runnable.run();
            return;
        }
        java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        dev.post(() -> {
            try {
                runnable.run();
            } finally {
                done.countDown();
            }
        });
        try {
            done.await();
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    public void requestBackground() {}

    public void requestForeground() {}

    /** Default base behavior: the application does not handle the close request. */
    public boolean requestClose() { return false; }

    /**
     * Public because translated callers live outside this package and the
     * translator hoists {@code acceptsForeground} to this class.
     */
    public boolean acceptsForeground() { return true; }

    public boolean shouldAppearInApplicationSwitcher() { return true; }

    public void setAcceptEvents(boolean on) {}

    public boolean isInTouchCompatibilityMode() { return false; }

    public boolean isAlive() { return true; }

    public boolean hasEventThread() { return true; }

    public boolean isEventThread() { return Device.get().isDispatchThread(); }

    public static boolean isEventDispatchThread() { return Device.get().isDispatchThread(); }

    public int getProcessId() { return 1; }

    public void enterEventDispatcher() {
        Device.get().open("codloader");
        Device.get().runEventLoop();
    }

    public void invokeLater(Runnable runnable) {
        Device.get().post(runnable);
    }

    public int invokeLater(Runnable runnable, long delayMillis, boolean repeat) {
        int id = timerIds.getAndIncrement();
        TimerTask task = new TimerTask() {
            @Override public void run() {
                if (cancelled.contains(id)) { cancel(); return; }
                Device.get().post(runnable);
            }
        };
        if (repeat) timer.scheduleAtFixedRate(task, delayMillis, Math.max(1, delayMillis));
        else timer.schedule(task, delayMillis);
        return id;
    }

    private static final java.util.Set<Integer> cancelled = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public void cancelInvokeLater(int id) {
        cancelled.add(id);
    }

    public boolean isHandlingEvents() {
        return true;
    }

    public boolean isForeground() {
        return true;
    }

    public void activate() {}
    public void deactivate() {}

    public static class EventLogger {
    }
}
