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

package net.rim.device.api.ui.image;

import net.rim.device.api.system.Bitmap;

public class ImageFactory {

    public static Image createImage(Bitmap bitmap) {
        if (bitmap == null) throw new IllegalArgumentException("bitmap is null");
        return new Image(bitmap);
    }

    /** From a named bitmap resource (missing resources yield a placeholder, not IAE). */
    public static Image createImage(String name) {
        if (name == null) throw new NullPointerException("name is null");
        return new Image(Bitmap.getBitmapResource(name));
    }

    public static Image createImage(String module, String name) {
        if (name == null) throw new NullPointerException("name is null");
        return new Image(Bitmap.getBitmapResource(module, name));
    }
}
