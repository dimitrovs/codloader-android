package net.rim.device.api.system;

import android.graphics.BitmapFactory;

import dev.codloader.runtime.ResourceRegistry;

public class Bitmap {
    // values match the documented RIM constants (apps inline them)
    public static final int COLUMNWISE_MONOCHROME = 1;
    public static final int ROWWISE_MONOCHROME = 129;
    public static final int ROWWISE_16BIT_COLOR = 197;
    public static final int ROWWISE_32BIT_XRGB8888 = 5120;
    public static final int ROWWISE_32BIT_ARGB8888 = 7168;
    public static final int ROWWISE_32BIT_ARGB8888PRE = 9216;

    public static final int ALPHA_BITDEPTH_MONO = 1;
    public static final int ALPHA_BITDEPTH_8BPP = 2;

    public static final int TRUE_BLACK = 0x000000;
    public static final int TRUE_WHITE = 0xFFFFFF;

    public static final int SCALE_STRETCH = 0;
    public static final int SCALE_TO_FIT = 1;
    public static final int SCALE_TO_FILL = 2;

    public static final int FILTER_LANCZOS = 0;
    public static final int FILTER_BOX = 1;
    public static final int FILTER_BILINEAR = 2;

    public static final int INFORMATION = 0;
    public static final int QUESTION = 1;
    public static final int EXCLAMATION = 2;
    public static final int HOURGLASS = 3;

    private final android.graphics.Bitmap img;

    public Bitmap(int width, int height) {
        this(ROWWISE_16BIT_COLOR, width, height);
    }

    public Bitmap(int type, int width, int height) {
        img = android.graphics.Bitmap.createBitmap(
                Math.max(1, width), Math.max(1, height), android.graphics.Bitmap.Config.ARGB_8888);
    }

    public Bitmap(android.graphics.Bitmap img) {
        if (img.isMutable() && img.getConfig() == android.graphics.Bitmap.Config.ARGB_8888) {
            this.img = img;
        } else {
            this.img = img.copy(android.graphics.Bitmap.Config.ARGB_8888, true);
        }
    }

    public android.graphics.Bitmap androidBitmap() {
        return img;
    }

    public int getWidth() { return img.getWidth(); }
    public int getHeight() { return img.getHeight(); }
    public int getType() { return ROWWISE_16BIT_COLOR; }
    public boolean hasAlpha() { return img.hasAlpha(); }

    public void getARGB(int[] argbData, int offset, int scanLength, int x, int y, int width, int height) {
        img.getPixels(argbData, offset, scanLength, x, y, width, height);
    }

    public void setARGB(int[] argbData, int offset, int scanLength, int x, int y, int width, int height) {
        img.setPixels(argbData, offset, scanLength, x, y, width, height);
    }

    public static Bitmap getBitmapResource(String name) {
        byte[] data = ResourceRegistry.get().find(name);
        if (data == null) {
            android.util.Log.w("CodLoader", "missing bitmap resource: " + name);
            return new Bitmap(1, 1);
        }
        return createBitmapFromBytes(data, 0, data.length, 1);
    }

    public static Bitmap getBitmapResource(String module, String name) {
        if (module != null && name != null) {
            net.rim.device.resources.Resource r = net.rim.device.resources.Resource.Internal.getResourceClass(module);
            byte[] data = r == null ? null : r.getResource(name);
            if (data != null) return createBitmapFromBytes(data, 0, data.length, 1);
        }
        return getBitmapResource(name);
    }

    public static Bitmap createBitmapFromBytes(byte[] data, int offset, int length, int scale) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inMutable = true;
        opts.inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888;
        opts.inScaled = false;
        android.graphics.Bitmap b = BitmapFactory.decodeByteArray(data, offset, length, opts);
        if (b == null) {
            throw new IllegalArgumentException("bad image data (len=" + length + ")");
        }
        return new Bitmap(b);
    }

    public static Bitmap getPredefinedBitmap(int id) {
        String name = null;
        if (id == INFORMATION) name = "dialog-information";
        else if (id == QUESTION) name = "dialog-question";
        if (name != null) {
            Bitmap icon = net.rim.device.api.ui.Theme.dialogIcon(name);
            if (icon != null) return icon;
        }
        return new Bitmap(16, 16);
    }
}
