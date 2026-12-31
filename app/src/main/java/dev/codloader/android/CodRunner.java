package dev.codloader.android;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import dev.codloader.runtime.CodClassLoader;
import dev.codloader.runtime.Device;
import dev.codloader.runtime.InputMapper;
import dev.codloader.runtime.ResourceRegistry;
import dev.codloader.runtime.Rt;
import dev.codloader.runtime.SystemAssets;
import dev.codloader.translate.World;
import net.rim.device.api.system.Application;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;

/**
 * Extracts bundled system symbol-database .cod files on first run and
 * translates/launches BlackBerry .cod applications on Android.
 */
public final class CodRunner {
    private static final String TAG = "CodRunner";
    private static final String SYSLIBS_ASSET_DIR = "syslibs";
    private static final String STAMP_NAME = ".syslibs-v2";

    public interface Callback {
        void onStatus(String message);
        void onStarted(String entryClass);
        void onExited(int code);
        void onError(String message, Throwable error);
    }

    private static volatile Thread activeThread;

    public static File ensureSysLibs(Context context) throws IOException {
        File sysDir = new File(context.getFilesDir(), "syslibs");
        File stamp = new File(sysDir, STAMP_NAME);
        if (stamp.exists()) return sysDir;

        if (!sysDir.exists() && !sysDir.mkdirs()) {
            throw new IOException("Cannot create syslibs dir: " + sysDir);
        }
        AssetManager am = context.getAssets();
        String[] files = am.list(SYSLIBS_ASSET_DIR);
        java.util.Set<String> bundled = new java.util.HashSet<>();
        if (files != null) {
            for (String name : files) {
                if (name.endsWith(".cod")) bundled.add(name);
            }
        }
        File[] already = sysDir.listFiles();
        if (already != null) {
            for (File old : already) {
                String name = old.getName();
                if (name.endsWith(".cod") && !bundled.contains(name) && !old.delete()) {
                    Log.w(TAG, "Could not remove stale system cod " + name);
                }
            }
        }
        if (!bundled.isEmpty()) {
            byte[] buf = new byte[32768];
            for (String name : bundled) {
                File out = new File(sysDir, name);
                try (InputStream in = am.open(SYSLIBS_ASSET_DIR + "/" + name);
                     FileOutputStream fos = new FileOutputStream(out)) {
                    int n;
                    while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                }
            }
            Log.i(TAG, "Extracted " + bundled.size() + " system symbol .cod files to " + sysDir);
        }
        try (FileOutputStream fos = new FileOutputStream(stamp)) {
            fos.write("ok\n".getBytes());
        }
        return sysDir;
    }

    public static synchronized void stopActive() {
        Application app = Application.getApplication();
        if (app != null) {
            try { app.systemShutdown(); } catch (Throwable ignored) {}
        }
        InputMapper.clearSink();
        Device dev = Device.get();
        Thread t = activeThread;
        activeThread = null;
        // AppExit is only for a dispatch thread that is actually running.
        // Posting one when nothing is running leaves it in the queue, and the
        // next app's event loop consumes it and returns before the first paint.
        if (t != null && t.isAlive()) {
            dev.clearEvents();
            dev.post(() -> { throw new Device.AppExit(); });
            dev.stopEventLoop();
            t.interrupt();
            try {
                t.join(2000);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
        }
        dev.clearEvents();
        dev.clearScreen();
    }

    public static void launch(Context context, List<Path> codFiles, Callback cb) {
        SystemAssets.init(context);
        stopActive();

        Thread loaderThread = new Thread(() -> {
            try {
                cb.onStatus("Preparing BlackBerry symbol database...");
                File sysDir = ensureSysLibs(context);
                if (!new File(sysDir, "net_rim_cldc.cod").exists()) {
                    Log.i(TAG, "CLDC symbol database is built in");
                }
                if (!new File(sysDir, "net_rim_ui_alpha.cod").exists()) {
                    Log.i(TAG, "net_rim_ui_alpha symbol database is built in");
                }
                for (String builtin : new String[] {
                        "net_rim_os.cod",
                        "net_rim_media_api.cod",
                        "net_rim_bb_framework_api.cod",
                        "net_rim_device_api_games.cod",
                        "net_rim_bb_browser.cod"}) {
                    if (!new File(sysDir, builtin).exists()) {
                        Log.i(TAG, builtin.substring(0, builtin.length() - 4) + " symbol database is built in");
                    }
                }

                ResourceRegistry.get().all().clear();
                Device.setExitHandler(code -> cb.onExited(code));

                cb.onStatus("Parsing " + codFiles.size() + " .cod file(s)...");
                World world = new World(sysDir.toPath());
                for (Path cod : codFiles) {
                    world.loadApp(cod);
                }

                cb.onStatus("Translating " + world.appClassNames().size() + " classes to DEX...");
                ClassLoader loader = CodClassLoader.create(world, CodRunner.class.getClassLoader());
                Rt.appLoader = loader;

                cb.onStatus("Loading resources...");
                for (String fqn : world.appClassNames()) {
                    if (fqn.endsWith("RIMResources")) {
                        try {
                            Class<?> c = Class.forName(fqn, true, loader);
                            c.getDeclaredConstructor().newInstance();
                        } catch (Throwable t) {
                            Log.w(TAG, "Resource class init failed: " + fqn, t);
                        }
                    }
                }

                String mainClass = world.entryClassFqn();
                if (mainClass == null) {
                    cb.onError("No entry point (main) found in selected .cod file(s). "
                            + "If you opened a resource-only .cod, also select the main app .cod.", null);
                    return;
                }

                Log.i(TAG, "Starting entry point: " + mainClass + ".main");
                Class<?> main = Class.forName(mainClass, true, loader);
                Method mm = main.getMethod("main", String[].class);

                cb.onStarted(mainClass);

                Thread bbThread = new Thread(() -> {
                    try {
                        mm.invoke(null, (Object) new String[0]);
                    } catch (Throwable e) {
                        Throwable cause = (e instanceof InvocationTargetException ite && ite.getCause() != null)
                                ? ite.getCause() : e;
                        if (cause instanceof Device.AppExit) {
                            cb.onExited(0);
                            return;
                        }
                        Log.e(TAG, "BlackBerry app crashed", cause);
                        cb.onError("App crashed: " + cause.getClass().getSimpleName()
                                + (cause.getMessage() != null ? ": " + cause.getMessage() : ""), cause);
                    }
                }, "BlackBerry-main");
                activeThread = bbThread;
                bbThread.start();
            } catch (Throwable t) {
                Log.e(TAG, "Failed to launch .cod", t);
                cb.onError("Failed to launch: " + t.getMessage(), t);
            }
        }, "CodLoader-init");
        loaderThread.start();
    }
}
