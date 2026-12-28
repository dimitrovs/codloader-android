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

/**
 * Text/draw alignment flags. Values must match the real RIM API because
 * applications inline these interface constants at compile time.
 * HCENTER=4 is verified against BrickBreaker's binaries (menu labels and the
 * FPS counter both center within an explicit width using flag 4).
 *
 * WARNING: the 7.1 javadoc documents different values for most of these
 * (LEFT=6, RIGHT=5, HALIGN_MASK=7, HFULL=7, LEADING=2, TRAILING=1, TOP=48,
 * BOTTOM=40, VCENTER=32, VALIGN_MASK=56, VFULL=56, BASELINE=8 — packed
 * enums, not bit flags). They cannot be corrected here alone: Graphics
 * interprets alignment with single-bit tests ((flags & HCENTER) != 0 etc.)
 * and defaults to TOP | LEFT, so the constants and Graphics.drawText must be
 * switched together to mask-compare form ((flags & HALIGN_MASK) == LEFT).
 * Only HCENTER (4) is identical under both schemes.
 */
public interface DrawStyle {
    int LEFT = 0;
    int HCENTER = 4;
    int RIGHT = 8;
    int HALIGN_MASK = LEFT | HCENTER | RIGHT;
    int HDEFAULT = 0;

    int TOP = 0;
    int BOTTOM = 1;
    int VCENTER = 2;
    int VALIGN_MASK = TOP | BOTTOM | VCENTER;
    int VDEFAULT = 0;

    int BASELINE = 16;
    int ELLIPSIS = 64;
    int HDOTDOTDOT = 128;
    int TRUNCATE_BEGINNING = 128;
    int LEADING = 256;
    int TRAILING = 512;
    int UNDERSCORE = 1024;
    int HFULL = 2048;
    int VFULL = 4096;
}
