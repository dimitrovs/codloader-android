package dev.codloader.runtime;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Android asset loader for bundled Noto Sans fonts and open-source icons.
 */
public final class SystemAssets {
    private static volatile AssetManager assetManager;
    private static final Map<String, Object> fonts = new ConcurrentHashMap<>();
    private static final Map<String, Object> icons = new ConcurrentHashMap<>();
    private static final Object MISSING = new Object();

    public static void init(Context context) {
        if (context != null) {
            assetManager = context.getApplicationContext().getAssets();
        }
    }

    public static Typeface typeface(String baseName) {
        AssetManager am = assetManager;
        if (am == null) return null;
        Object v = fonts.computeIfAbsent(baseName, n -> {
            try {
                return Typeface.createFromAsset(am, "dev/codloader/fonts/" + n + ".ttf");
            } catch (Exception e) {
                return MISSING;
            }
        });
        return v == MISSING ? null : (Typeface) v;
    }

    public static Bitmap icon(String name) {
        AssetManager am = assetManager;
        if (am == null) return null;
        Object v = icons.computeIfAbsent(name, n -> {
            try (InputStream in = am.open("dev/codloader/home/icons/" + n + ".png")) {
                Bitmap b = BitmapFactory.decodeStream(in);
                return b == null ? MISSING : b;
            } catch (Exception e) {
                return MISSING;
            }
        });
        return v == MISSING ? null : (Bitmap) v;
    }

    public static boolean available() {
        return typeface("NotoSans-Regular") != null;
    }

    private SystemAssets() {}
}
