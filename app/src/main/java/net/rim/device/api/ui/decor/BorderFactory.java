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

import net.rim.device.api.system.Bitmap;
import net.rim.device.api.ui.Graphics;
import net.rim.device.api.ui.XYEdges;
import net.rim.device.api.ui.XYRect;

public class BorderFactory {

    // net.rim.device.api.ui.Color.LIGHTGRAY / DARKGRAY (bevel defaults per docs)
    private static final int LIGHTGRAY = 0xD3D3D3, DARKGRAY = 0xA9A9A9;

    private static XYEdges req(XYEdges edges) {
        if (edges == null) throw new IllegalArgumentException("edges is null");
        return edges;
    }

    // ---- simple borders ----

    public static Border createSimpleBorder(XYEdges edges) {
        return createSimpleBorder(edges, Border.STYLE_SOLID);
    }

    public static Border createSimpleBorder(XYEdges edges, int style) {
        return new SimpleBorder(req(edges), null, null, style);
    }

    /** codloader-only legacy overload (real API takes an int style). */
    public static Border createSimpleBorder(XYEdges edges, long style) {
        return createSimpleBorder(edges, (int) style);
    }

    public static Border createSimpleBorder(XYEdges edges, XYEdges colors, int style) {
        return new SimpleBorder(req(edges), colors, null, style);
    }

    public static Border createSimpleBorder(XYEdges edges, XYEdges colors, XYEdges alphas, int style) {
        return new SimpleBorder(req(edges), colors, alphas, style);
    }

    /** Per-side styles: approximated with the uniform top style. */
    public static Border createSimpleBorder(XYEdges edges, XYEdges colors, XYEdges styles) {
        return new SimpleBorder(req(edges), colors, null, styles == null ? Border.STYLE_SOLID : styles.top);
    }

    public static Border createSimpleBorder(XYEdges edges, XYEdges colors, XYEdges alphas, XYEdges styles) {
        return new SimpleBorder(req(edges), colors, alphas, styles == null ? Border.STYLE_SOLID : styles.top);
    }

    // ---- rounded borders ----

    public static Border createRoundedBorder(XYEdges edges) {
        return createRoundedBorder(edges, 0x000000, 255, Border.STYLE_SOLID);
    }

    public static Border createRoundedBorder(XYEdges edges, int style) {
        return createRoundedBorder(edges, 0x000000, 255, style);
    }

    public static Border createRoundedBorder(XYEdges edges, int color, int style) {
        return createRoundedBorder(edges, color, 255, style);
    }

    public static Border createRoundedBorder(XYEdges edges, int color, int alpha, int style) {
        return new RoundedBorder(req(edges), color, alpha, style);
    }

    // ---- bevel borders ----

    public static Border createBevelBorder(XYEdges edges) {
        return createBevelBorder(edges,
                new XYEdges(LIGHTGRAY, DARKGRAY, DARKGRAY, LIGHTGRAY),
                new XYEdges(DARKGRAY, LIGHTGRAY, LIGHTGRAY, DARKGRAY));
    }

    public static Border createBevelBorder(XYEdges edges, XYEdges colorsOuter, XYEdges colorsInner) {
        return new BevelBorder(req(edges), colorsOuter, colorsInner);
    }

    // ---- bitmap borders ----

    public static Border createBitmapBorder(XYEdges edges, Bitmap bitmap) {
        return createBitmapBorder(req(edges), edges, bitmap);
    }

    public static Border createBitmapBorder(XYEdges edges, XYEdges corners, Bitmap bitmap) {
        if (bitmap == null || corners == null) throw new IllegalArgumentException("null argument");
        return new BitmapBorder(req(edges), corners, bitmap);
    }

    /** Approximation: draws the grey bitmap untinted, overlay ignored. */
    public static Border createColoredBitmapBorder(XYEdges edges, Bitmap greyBitmap, int color, Bitmap overlayBitmap) {
        return createBitmapBorder(edges, greyBitmap);
    }

    public static Border createColoredBitmapBorder(XYEdges edges, XYEdges corners, Bitmap greyBitmap, int color, Bitmap overlayBitmap) {
        return createBitmapBorder(edges, corners, greyBitmap);
    }

    // ---- implementations ----

    /** Single-line border; per-edge colors/alphas. Dotted/dashed drawn solid. */
    private static final class SimpleBorder extends Border {
        private final XYEdges colors, alphas;

        SimpleBorder(XYEdges edges, XYEdges colors, XYEdges alphas, int style) {
            super(edges, style);
            this.colors = colors;
            this.alphas = alphas;
        }

        @Override
        public void paint(Graphics g, XYRect r) {
            if (getStyle() == Border.STYLE_TRANSPARENT) return;
            int oldColor = g.getColor(), oldAlpha = g.getGlobalAlpha();
            try {
                edge(g, r.x, r.y, r.width, getTop(), colors == null ? 0 : colors.top, alphas == null ? 255 : alphas.top);
                edge(g, r.x, r.y + r.height - getBottom(), r.width, getBottom(),
                        colors == null ? 0 : colors.bottom, alphas == null ? 255 : alphas.bottom);
                int midY = r.y + getTop(), midH = r.height - getTop() - getBottom();
                if (midH > 0) {
                    edge(g, r.x, midY, getLeft(), midH, colors == null ? 0 : colors.left, alphas == null ? 255 : alphas.left);
                    edge(g, r.x + r.width - getRight(), midY, getRight(), midH,
                            colors == null ? 0 : colors.right, alphas == null ? 255 : alphas.right);
                }
            } finally {
                g.setColor(oldColor);
                g.setGlobalAlpha(oldAlpha);
            }
        }

        private static void edge(Graphics g, int x, int y, int w, int h, int color, int alpha) {
            if (w <= 0 || h <= 0 || alpha <= 0) return;
            g.setColor(color);
            g.setGlobalAlpha(alpha);
            g.fillRect(x, y, w, h);
        }
    }

    private static final class RoundedBorder extends Border {
        private final int color, alpha;

        RoundedBorder(XYEdges edges, int color, int alpha, int style) {
            super(edges, style);
            this.color = color;
            this.alpha = Math.max(0, Math.min(255, alpha));
        }

        @Override
        public void paint(Graphics g, XYRect r) {
            if (getStyle() == Border.STYLE_TRANSPARENT || alpha == 0) return;
            int oldColor = g.getColor(), oldAlpha = g.getGlobalAlpha();
            g.setColor(color);
            g.setGlobalAlpha(alpha);
            try {
                int t = Math.max(Math.max(getTop(), getBottom()), Math.max(getLeft(), getRight()));
                int arc = Math.max(6, 2 * t);
                if (getStyle() == Border.STYLE_FILLED) {
                    g.fillRoundRect(r.x, r.y, r.width, r.height, arc, arc);
                } else {
                    for (int i = 0; i < t && 2 * i < Math.min(r.width, r.height); i++) {
                        g.drawRoundRect(r.x + i, r.y + i, r.width - 2 * i, r.height - 2 * i, arc, arc);
                    }
                }
            } finally {
                g.setColor(oldColor);
                g.setGlobalAlpha(oldAlpha);
            }
        }
    }

    /** 3D bevel: outer half of each edge in colorsOuter, inner half in colorsInner. */
    private static final class BevelBorder extends Border {
        private final XYEdges outer, inner;

        BevelBorder(XYEdges edges, XYEdges outer, XYEdges inner) {
            super(edges, Border.STYLE_SOLID);
            this.outer = outer == null ? new XYEdges(LIGHTGRAY, DARKGRAY, DARKGRAY, LIGHTGRAY) : outer;
            this.inner = inner == null ? new XYEdges(DARKGRAY, LIGHTGRAY, LIGHTGRAY, DARKGRAY) : inner;
        }

        @Override
        public void paint(Graphics g, XYRect r) {
            int old = g.getColor();
            try {
                // outer full strips first, then inner halves drawn inset on top
                g.setColor(outer.top); g.fillRect(r.x, r.y, r.width, getTop());
                g.setColor(outer.bottom); g.fillRect(r.x, r.y + r.height - getBottom(), r.width, getBottom());
                int midY = r.y + getTop(), midH = r.height - getTop() - getBottom();
                if (midH > 0) {
                    g.setColor(outer.left); g.fillRect(r.x, midY, getLeft(), midH);
                    g.setColor(outer.right); g.fillRect(r.x + r.width - getRight(), midY, getRight(), midH);
                }
                int it = getTop() / 2, ib = getBottom() / 2, il = getLeft() / 2, ir = getRight() / 2;
                g.setColor(inner.top); g.fillRect(r.x + il, r.y + getTop() - it, r.width - il - ir, it);
                g.setColor(inner.bottom); g.fillRect(r.x + il, r.y + r.height - getBottom(), r.width - il - ir, ib);
                int iy = r.y + getTop(), ih = r.height - getTop() - getBottom();
                if (ih > 0) {
                    g.setColor(inner.left); g.fillRect(r.x + getLeft() - il, iy, il, ih);
                    g.setColor(inner.right); g.fillRect(r.x + r.width - getRight(), iy, ir, ih);
                }
            } finally {
                g.setColor(old);
            }
        }
    }

    /** 9-slice bitmap border: fixed corners, tiled edge strips (no scaling). */
    private static final class BitmapBorder extends Border {
        private final XYEdges corners;
        private final Bitmap bitmap;

        BitmapBorder(XYEdges edges, XYEdges corners, Bitmap bitmap) {
            super(edges, Border.STYLE_SOLID);
            this.corners = corners;
            this.bitmap = bitmap;
        }

        @Override
        public void paint(Graphics g, XYRect r) {
            int bw = bitmap.getWidth(), bh = bitmap.getHeight();
            int cl = Math.min(corners.left, bw), cr = Math.min(corners.right, bw - cl);
            int ct = Math.min(corners.top, bh), cb = Math.min(corners.bottom, bh - ct);
            // corners
            g.drawBitmap(r.x, r.y, cl, ct, bitmap, 0, 0);
            g.drawBitmap(r.x + r.width - cr, r.y, cr, ct, bitmap, bw - cr, 0);
            g.drawBitmap(r.x, r.y + r.height - cb, cl, cb, bitmap, 0, bh - cb);
            g.drawBitmap(r.x + r.width - cr, r.y + r.height - cb, cr, cb, bitmap, bw - cr, bh - cb);
            // edge strips, tiled
            int sw = bw - cl - cr, sh = bh - ct - cb;
            if (sw > 0) {
                tileH(g, r.x + cl, r.y, r.width - cl - cr, getTop(), cl, 0, sw);                              // top
                tileH(g, r.x + cl, r.y + r.height - getBottom(), r.width - cl - cr, getBottom(), cl, bh - getBottom(), sw); // bottom
            }
            if (sh > 0) {
                tileV(g, r.x, r.y + ct, getLeft(), r.height - ct - cb, 0, ct, sh);                            // left
                tileV(g, r.x + r.width - getRight(), r.y + ct, getRight(), r.height - ct - cb, bw - getRight(), ct, sh);    // right
            }
        }

        private void tileH(Graphics g, int x, int y, int w, int h, int srcX, int srcY, int srcW) {
            if (w <= 0 || h <= 0) return;
            boolean visible = g.pushContext(x, y, w, h, 0, 0);   // pushes even when empty
            try {
                if (visible) {
                    for (int dx = 0; dx < w; dx += srcW) {
                        g.drawBitmap(x + dx, y, Math.min(srcW, w - dx), h, bitmap, srcX, srcY);
                    }
                }
            } finally {
                g.popContext();
            }
        }

        private void tileV(Graphics g, int x, int y, int w, int h, int srcX, int srcY, int srcH) {
            if (w <= 0 || h <= 0) return;
            boolean visible = g.pushContext(x, y, w, h, 0, 0);   // pushes even when empty
            try {
                if (visible) {
                    for (int dy = 0; dy < h; dy += srcH) {
                        g.drawBitmap(x, y + dy, w, Math.min(srcH, h - dy), bitmap, srcX, srcY);
                    }
                }
            } finally {
                g.popContext();
            }
        }
    }
}
