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

package net.rim.device.api.games.graphics;

import net.rim.device.api.system.Bitmap;
import net.rim.device.api.ui.Graphics;

/**
 * Frame-strip sprite. The source bitmap holds equally sized frames laid out
 * horizontally (or vertically when the strip is taller than wide).
 */
public class Sprite {
    private final Bitmap bitmap;
    private final int frameWidth;
    private final int frameHeight;
    private final int frameCount;
    private final boolean horizontal;
    private final int frameDurationMs;

    private boolean playing;
    private boolean loop;
    private int currentFrame;
    private long lastAdvance;

    public Sprite(Bitmap bitmap, int frameWidth, int frameHeight, int duration) {
        this.bitmap = bitmap;
        this.frameWidth = frameWidth > 0 ? frameWidth : (bitmap != null ? bitmap.getWidth() : 1);
        this.frameHeight = frameHeight > 0 ? frameHeight : (bitmap != null ? bitmap.getHeight() : 1);
        int across = bitmap != null ? Math.max(1, bitmap.getWidth() / this.frameWidth) : 1;
        int down = bitmap != null ? Math.max(1, bitmap.getHeight() / this.frameHeight) : 1;
        this.horizontal = across >= down;
        this.frameCount = Math.max(1, horizontal ? across : down);
        int total = duration > 0 ? duration : 400;
        this.frameDurationMs = Math.max(1, total / frameCount);
    }

    public int getFrameWidth() { return frameWidth; }

    public int getFrameHeight() { return frameHeight; }

    public void setTimeSource(int source) {}

    public void play(int mode, boolean loop) {
        this.playing = true;
        this.loop = loop;
        this.currentFrame = 0;
        this.lastAdvance = System.currentTimeMillis();
    }

    public void stop() {
        playing = false;
        currentFrame = 0;
    }

    public void update() {
        if (!playing) return;
        long now = System.currentTimeMillis();
        while (now - lastAdvance >= frameDurationMs) {
            lastAdvance += frameDurationMs;
            currentFrame++;
            if (currentFrame >= frameCount) {
                if (loop) {
                    currentFrame = 0;
                } else {
                    currentFrame = frameCount - 1;
                    playing = false;
                    break;
                }
            }
        }
    }

    public void render(Graphics g, int x, int y) {
        if (bitmap == null) return;
        int sx = horizontal ? currentFrame * frameWidth : 0;
        int sy = horizontal ? 0 : currentFrame * frameHeight;
        g.drawBitmap(x, y, frameWidth, frameHeight, bitmap, sx, sy);
    }
}
