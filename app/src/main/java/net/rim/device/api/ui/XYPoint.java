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

public class XYPoint {
    public int x, y;

    public XYPoint() {}
    public XYPoint(int x, int y) { this.x = x; this.y = y; }
    public XYPoint(XYPoint p) { this(p.x, p.y); }

    public void set(int x, int y) { this.x = x; this.y = y; }
    public void set(XYPoint p) { set(p.x, p.y); }
    public void translate(int dx, int dy) { x += dx; y += dy; }
    public void translate(XYPoint p) { translate(p.x, p.y); }
    public void reset() { x = 0; y = 0; }

    public String toString() { return "XYPoint(" + x + "," + y + ")"; }
}
