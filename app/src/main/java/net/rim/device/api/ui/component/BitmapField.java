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

import net.rim.device.api.system.Bitmap;
import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.FieldChangeListener;
import net.rim.device.api.ui.Graphics;

/** Displays a bitmap. */
public class BitmapField extends Field {

    // value matches the documented RIM constant (apps inline it)
    public static final int STAMP_MONOCHROME = 1 << 16;

    private Bitmap bitmap;
    private int hSpace, vSpace;

    public BitmapField() {
        this(null, 0);
    }

    public BitmapField(Bitmap bitmap) {
        this(bitmap, 0);
    }

    public BitmapField(Bitmap bitmap, long style) {
        super(style);
        this.bitmap = bitmap;
    }

    /** Sets the bitmap; notifies the change listener and triggers relayout (real BB semantics). */
    public void setBitmap(Bitmap bitmap) {
        this.bitmap = bitmap;
        fieldChangeNotify(FieldChangeListener.PROGRAMMATIC);
        updateLayout();
        invalidate();
    }

    public Bitmap getBitmap() {
        return bitmap;
    }

    public int getBitmapWidth() { return bitmap == null ? 0 : bitmap.getWidth(); }

    public int getBitmapHeight() { return bitmap == null ? 0 : bitmap.getHeight(); }

    /** Sets the empty border region around the bitmap. */
    public void setSpace(int hSpace, int vSpace) {
        this.hSpace = Math.max(0, hSpace);
        this.vSpace = Math.max(0, vSpace);
        updateLayout();
        invalidate();
    }

    @Override
    public int getPreferredWidth() { return getBitmapWidth() + 2 * hSpace; }

    @Override
    public int getPreferredHeight() { return getBitmapHeight() + 2 * vSpace; }

    @Override
    protected void layout(int width, int height) {
        setExtent(Math.min(width, getPreferredWidth()),
                  Math.min(height, getPreferredHeight()));
    }

    @Override
    protected void paint(Graphics graphics) {
        if (bitmap != null) {
            graphics.drawBitmap(hSpace, vSpace,
                    Math.max(0, getWidth() - 2 * hSpace),
                    Math.max(0, getHeight() - 2 * vSpace), bitmap, 0, 0);
        }
    }
}
