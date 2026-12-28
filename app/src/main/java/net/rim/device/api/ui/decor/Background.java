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

package net.rim.device.api.ui.decor;

import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.XYRect;

/**
 * Unfocusable decorated region behind a field/screen. Abstract in the real API
 * (instances come from {@link BackgroundFactory} or app subclasses); kept
 * concrete here with neutral defaults.
 */
public class Background {
    // real RIM values (apps inline these)
    public static final int POSITION_X_INHERIT = 0;
    public static final int POSITION_X_LEFT = 1;
    public static final int POSITION_X_RIGHT = 2;
    public static final int POSITION_X_CENTER = 3;

    public static final int POSITION_Y_INHERIT = 0;
    public static final int POSITION_Y_TOP = 1;
    public static final int POSITION_Y_BOTTOM = 2;
    public static final int POSITION_Y_CENTER = 3;

    public static final int REPEAT_INHERIT = 0;
    public static final int REPEAT_NONE = 1;
    public static final int REPEAT_HORIZONTAL = 2;
    public static final int REPEAT_VERTICAL = 3;
    public static final int REPEAT_BOTH = 4;
    public static final int REPEAT_SCALE_TO_FIT = 5;

    protected Background() {}

    /** Abstract in the real API; neutral default paints nothing. */
    public void draw(Graphics graphics, XYRect rect) {}

    /** Abstract in the real API; neutral default (nothing was painted). */
    public boolean isTransparent() { return true; }
}
