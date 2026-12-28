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
import net.rim.device.api.ui.XYEdges;
import net.rim.device.api.ui.XYRect;

/**
 * Four-edged border around a field/screen region. Abstract in the real API
 * (instances come from {@link BorderFactory}); kept concrete here because
 * existing shim code instantiates it directly.
 */
public class Border {
    // real RIM values (apps inline these)
    public static final int STYLE_TRANSPARENT = 2;
    public static final int STYLE_SOLID = 4;
    public static final int STYLE_DOTTED = 8;
    public static final int STYLE_DASHED = 16;
    public static final int STYLE_FILLED = 32;

    private final XYEdges edges;
    private final int style;

    /** Real API constructor. */
    protected Border(XYEdges edges, int style) {
        if (edges == null) throw new IllegalArgumentException("edges is null");
        this.edges = new XYEdges(edges.top, edges.right, edges.bottom, edges.left);
        this.style = style;
    }

    /** codloader-only convenience (predates the doc-accurate constructor); solid style. */
    public Border(int top, int right, int bottom, int left) {
        this.edges = new XYEdges(top, right, bottom, left);
        this.style = STYLE_SOLID;
    }

    public final XYEdges getEdges() {
        return new XYEdges(edges.top, edges.right, edges.bottom, edges.left);
    }

    public final void getEdges(XYEdges out) {
        out.set(edges.top, edges.right, edges.bottom, edges.left);
    }

    public final int getStyle() { return style; }
    public final int getTop() { return edges.top; }
    public final int getRight() { return edges.right; }
    public final int getBottom() { return edges.bottom; }
    public final int getLeft() { return edges.left; }

    /** Doc contract: transparency is determined by the set style. */
    public final boolean isTransparent() { return style == STYLE_TRANSPARENT; }

    /** Real API: border's background, if any. Override in subclasses. */
    public Background getBackground() { return null; }

    /**
     * Abstract in the real API. Default here: fill the four edge strips with
     * the current drawing color (no-op for transparent style / zero edges).
     */
    public void paint(Graphics graphics, XYRect rect) {
        if (style == STYLE_TRANSPARENT) return;
        fillEdges(graphics, rect, edges.top, edges.right, edges.bottom, edges.left);
    }

    /** Fills the four edge strips of rect in the current color. */
    static void fillEdges(Graphics g, XYRect r, int top, int right, int bottom, int left) {
        if (top > 0) g.fillRect(r.x, r.y, r.width, top);
        if (bottom > 0) g.fillRect(r.x, r.y + r.height - bottom, r.width, bottom);
        int midY = r.y + top, midH = r.height - top - bottom;
        if (left > 0 && midH > 0) g.fillRect(r.x, midY, left, midH);
        if (right > 0 && midH > 0) g.fillRect(r.x + r.width - right, midY, right, midH);
    }
}
