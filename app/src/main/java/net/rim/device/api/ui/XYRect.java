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

public class XYRect {
    public int x, y, width, height;

    public XYRect() {}

    public XYRect(int x, int y, int width, int height) {
        this.x = x; this.y = y; this.width = width; this.height = height;
    }

    public XYRect(XYRect r) { this(r.x, r.y, r.width, r.height); }

    public XYRect(XYPoint topLeft, XYPoint bottomRight) {
        this(topLeft.x, topLeft.y, bottomRight.x - topLeft.x, bottomRight.y - topLeft.y);
    }

    public void set(int x, int y, int width, int height) {
        this.x = x; this.y = y; this.width = width; this.height = height;
    }

    public void set(XYRect r) { set(r.x, r.y, r.width, r.height); }

    public boolean contains(int px, int py) {
        return px >= x && py >= y && px < x + width && py < y + height;
    }

    public boolean contains(XYPoint p) { return contains(p.x, p.y); }

    public boolean contains(int ox, int oy, int owidth, int oheight) {
        return ox >= x && oy >= y && ox + owidth <= x + width && oy + oheight <= y + height;
    }

    public boolean contains(XYRect r) { return contains(r.x, r.y, r.width, r.height); }

    public boolean intersects(XYRect r) {
        return r.x < x + width && r.x + r.width > x && r.y < y + height && r.y + r.height > y;
    }

    public void intersect(XYRect r) {
        int x2 = Math.min(x + width, r.x + r.width);
        int y2 = Math.min(y + height, r.y + r.height);
        x = Math.max(x, r.x);
        y = Math.max(y, r.y);
        width = Math.max(0, x2 - x);
        height = Math.max(0, y2 - y);
    }

    public void union(int ox, int oy, int owidth, int oheight) {
        int x2 = Math.max(x + width, ox + owidth);
        int y2 = Math.max(y + height, oy + oheight);
        x = Math.min(x, ox);
        y = Math.min(y, oy);
        width = x2 - x;
        height = y2 - y;
    }

    public void union(XYRect r) { union(r.x, r.y, r.width, r.height); }

    /** Grow this rect outward by the given edges. */
    public void add(XYEdges e) {
        x -= e.left; y -= e.top;
        width += e.left + e.right;
        height += e.top + e.bottom;
    }

    /** Shrink this rect inward by the given edges. */
    public void subtract(XYEdges e) {
        x += e.left; y += e.top;
        width -= e.left + e.right;
        height -= e.top + e.bottom;
    }

    public void translate(int dx, int dy) { x += dx; y += dy; }
    public void translate(XYPoint p) { translate(p.x, p.y); }

    public void setLocation(int x, int y) { this.x = x; this.y = y; }
    public void setLocation(XYPoint topLeft) { setLocation(topLeft.x, topLeft.y); }

    public void setSize(int width, int height) { this.width = width; this.height = height; }

    public void reset() { x = 0; y = 0; width = 0; height = 0; }

    public boolean isEmpty() { return width <= 0 || height <= 0; }

    public boolean equals(Object obj) {
        return obj instanceof XYRect r
                && r.x == x && r.y == y && r.width == width && r.height == height;
    }

    public int hashCode() {
        return ((x * 31 + y) * 31 + width) * 31 + height;
    }

    public int X2() { return x + width; }
    public int Y2() { return y + height; }

    public String toString() {
        return "XYRect(" + x + "," + y + " " + width + "x" + height + ")";
    }
}
