package dev.codloader.runtime;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.provider.Settings;
import android.view.Surface;

import net.rim.device.api.ui.UiApplication;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.IntConsumer;

/**
 * Android simulated BlackBerry handset. The logical screen is the Torch 9860,
 * 480×800 portrait, or 800×480 when the phone is landscape. A larger panel
 * scales that bitmap in {@code CodDisplayView} and keeps the aspect ratio.
 */
public final class Device {
    /** Torch 9860 portrait width. Landscape uses {@link #PORTRAIT_HEIGHT}. */
    private static final int PORTRAIT_WIDTH = 480;
    /** Torch 9860 portrait height. Landscape uses {@link #PORTRAIT_WIDTH}. */
    private static final int PORTRAIT_HEIGHT = 800;

    /** Pixel width in the current orientation. */
    public static int WIDTH = PORTRAIT_WIDTH;
    /** Pixel height in the current orientation. */
    public static int HEIGHT = PORTRAIT_HEIGHT;

    private static volatile boolean touchscreen;
    private static volatile boolean rotationSupported;
    private static volatile boolean rotationAllowed;

    private static Device instance;

    /** Render target for the UI engine (back buffer). */
    public Bitmap framebuffer = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
    /** Completed frame shown by the Android view (front buffer). */
    public Bitmap front = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
    private Canvas frontCanvas = new Canvas(front);

    /** True when this Android device has a real touchscreen. */
    public static boolean hasTouchscreen() { return touchscreen; }

    /** Hardware can change orientation, or the panel is already rotated. */
    public static boolean isRotationSupported() { return rotationSupported; }

    /** The current orientation is one the handset will lay out for. */
    public static boolean isRotationAllowed() { return rotationAllowed; }

    /**
     * Read touch and rotation from the phone and size the framebuffer to match.
     * Portrait stays 480×800; landscape swaps to 800×480.
     */
    public void applyConfiguration(Context context) {
        PackageManager pm = context.getPackageManager();
        touchscreen = pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN);
        boolean landscape = context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int rotation = Surface.ROTATION_0;
        try {
            rotation = context.getDisplay().getRotation();
        } catch (Throwable ignored) {
            // Display is not available yet; the configuration orientation is enough.
        }
        boolean canSense = pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_ACCELEROMETER);
        boolean autoRotate = false;
        try {
            autoRotate = Settings.System.getInt(context.getContentResolver(),
                    Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        } catch (Throwable ignored) {
            autoRotate = false;
        }
        rotationSupported = canSense || landscape || rotation != Surface.ROTATION_0;
        rotationAllowed = landscape || (rotationSupported && autoRotate);
        resize(landscape ? PORTRAIT_HEIGHT : PORTRAIT_WIDTH,
                landscape ? PORTRAIT_WIDTH : PORTRAIT_HEIGHT);
    }

    private void resize(int w, int h) {
        boolean changed;
        synchronized (paintLock) {
            changed = framebuffer == null || WIDTH != w || HEIGHT != h;
            if (!changed) return;
            WIDTH = w;
            HEIGHT = h;
            if (framebuffer != null) framebuffer.recycle();
            if (front != null) front.recycle();
            framebuffer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            front = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            frontCanvas = new Canvas(front);
            framebuffer.eraseColor(0xFF000000);
            front.eraseColor(0xFF000000);
        }
        UiApplication app = UiApplication.getUiApplication();
        if (app != null) post(app::relayoutAll);
    }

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
        synchronized (paintLock) {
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
