package dev.codloader.runtime;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.IntConsumer;

/**
 * Android simulated BlackBerry handset: 640x480 framebuffer + event dispatch thread.
 */
public final class Device {
    public static final int WIDTH = 640;
    public static final int HEIGHT = 480;

    private static Device instance;

    /** Render target for the UI engine (back buffer). */
    public final Bitmap framebuffer = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
    /** Completed frame shown by the Android view (front buffer). */
    public final Bitmap front = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
    private final Canvas frontCanvas = new Canvas(front);

    private volatile Runnable frameListener;
    private final LinkedBlockingQueue<Runnable> eventQueue = new LinkedBlockingQueue<>();
    private volatile Thread dispatchThread;

    public static synchronized Device get() {
        if (instance == null) instance = new Device();
        return instance;
    }

    private Device() {
        framebuffer.eraseColor(0xFF000000);
        front.eraseColor(0xFF000000);
    }

    private static volatile IntConsumer exitHandler;

    public static void setExitHandler(IntConsumer handler) {
        exitHandler = handler;
    }

    public static void requestExit(int code) {
        IntConsumer h = exitHandler;
        if (h != null) h.accept(code);
    }

    public void setFrameListener(Runnable listener) {
        this.frameListener = listener;
    }

    public void open(String title) {
        // Android display is already hosted by MainActivity's CodDisplayView.
    }

    /** Present the completed frame: copy back buffer to front, then notify the Android view. */
    public void flush() {
        synchronized (front) {
            frontCanvas.drawBitmap(framebuffer, 0, 0, null);
        }
        Runnable l = frameListener;
        if (l != null) l.run();
    }

    public void clearScreen() {
        synchronized (paintLock) {
            framebuffer.eraseColor(0xFF000000);
        }
        flush();
    }

    public void post(Runnable r) {
        eventQueue.add(r);
    }

    public void stopEventLoop() {
        Thread t = dispatchThread;
        if (t != null && t != Thread.currentThread()) t.interrupt();
    }

    public void clearEvents() {
        eventQueue.clear();
    }

    /** Held while anything draws into {@link #framebuffer}. */
    public final Object paintLock = new Object();

    /** Thrown through an application's event loop to end it cleanly without killing the process. */
    public static final class AppExit extends Error {
        public AppExit() { super("application exited", null, false, false); }
    }

    public boolean isDispatchThread() {
        return Thread.currentThread() == dispatchThread;
    }

    public boolean pumpOne() {
        try {
            Runnable r = eventQueue.take();
            try {
                r.run();
            } catch (AppExit e) {
                throw e;
            } catch (Throwable t) {
                android.util.Log.e("CodLoader", "exception in event dispatch", t);
            }
            return true;
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public void runEventLoop() {
        dispatchThread = Thread.currentThread();
        while (true) {
            try {
                Runnable r = eventQueue.take();
                try {
                    r.run();
                } catch (AppExit e) {
                    dispatchThread = null;
                    return;
                } catch (Throwable t) {
                    android.util.Log.e("CodLoader", "exception in event dispatch", t);
                }
            } catch (InterruptedException ie) {
                dispatchThread = null;
                return;
            }
        }
    }
}
