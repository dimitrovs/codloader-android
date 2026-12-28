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

import java.util.ArrayList;
import java.util.List;

/** A field that contains and lays out child fields. */
public abstract class Manager extends Field {

    // values match the documented RIM constants (apps inline them)
    public static final long VERTICAL_SCROLLBAR = 1L << 44;
    public static final long NO_VERTICAL_SCROLLBAR = 2L << 44;
    public static final long VERTICAL_SCROLLBAR_MASK = 3L << 44;
    public static final long HORIZONTAL_SCROLLBAR = 1L << 46;
    public static final long NO_HORIZONTAL_SCROLLBAR = 2L << 46;
    public static final long HORIZONTAL_SCROLLBAR_MASK = 3L << 46;
    public static final long VERTICAL_SCROLL = 1L << 48;
    public static final long NO_VERTICAL_SCROLL = 2L << 48;
    public static final long VERTICAL_SCROLL_MASK = 3L << 48;
    public static final long HORIZONTAL_SCROLL = 1L << 50;
    public static final long NO_HORIZONTAL_SCROLL = 2L << 50;
    public static final long HORIZONTAL_SCROLL_MASK = 3L << 50;
    public static final long NO_SCROLL_RESET = 1L << 57;
    public static final long LEAVE_BLANK_SPACE = 1L << 58;

    public static final int TOPMOST = 1;
    public static final int BOTTOMMOST = 2;
    public static final int LEFTMOST = 4;
    public static final int RIGHTMOST = 8;
    public static final int UPWARD = 1 << 8;
    public static final int DOWNWARD = 1 << 9;
    public static final int LEFTWARD = 1 << 10;
    public static final int RIGHTWARD = 1 << 11;

    final List<Field> fields = new ArrayList<>();

    public Manager(long style) {
        super(style);
    }

    public void add(Field field) {
        if (DEBUG) System.err.println("[ui] add " + field.getClass().getName() + " -> " + getClass().getName());
        if (field.manager != null) throw new IllegalStateException("field already has a manager");
        field.manager = this;
        fields.add(field);
        updateLayout();
    }

    public void insert(Field field, int index) {
        field.manager = this;
        fields.add(index, field);
        updateLayout();
    }

    public void delete(Field field) {
        if (fields.remove(field)) field.manager = null;
        updateLayout();
    }

    public void deleteAll() {
        for (Field f : fields) f.manager = null;
        fields.clear();
        updateLayout();
    }

    public void replace(Field oldField, Field newField) {
        int i = fields.indexOf(oldField);
        if (i >= 0) {
            oldField.manager = null;
            newField.manager = this;
            fields.set(i, newField);
        }
        updateLayout();
    }

    public int getFieldCount() { return fields.size(); }

    /** A manager is dirty when it or any field inside it is. */
    @Override
    public boolean isDirty() {
        if (super.isDirty()) return true;
        for (Field f : fields) if (f.isDirty()) return true;
        return false;
    }

    @Override
    public void setDirty(boolean dirty) {
        super.setDirty(dirty);
        if (!dirty) for (Field f : fields) f.setDirty(false);
    }

    /** Index of the direct child containing (or being) the focused field, -1 if none. */
    public int getFieldWithFocusIndex() {
        for (int i = 0; i < fields.size(); i++) {
            Field f = fields.get(i);
            if (f.isFocus()) return i;
            if (f instanceof Manager m && m.getFieldWithFocusIndex() >= 0) return i;
        }
        return -1;
    }

    public Field getField(int index) { return fields.get(index); }
    public int getFieldIndex(Field f) { return fields.indexOf(f); }

    // ---- layout ----
    protected abstract void sublayout(int width, int height);

    @Override
    protected void layout(int width, int height) {
        sublayout(width, height);
    }

    protected void layoutChild(Field child, int width, int height) {
        child.layout(width, height);
    }

    protected void setPositionChild(Field child, int x, int y) {
        child.setPosition(x, y);
    }

    protected int getScrollX() { return 0; }
    protected int getScrollY() { return 0; }
    public int getVirtualWidth() { return getWidth(); }
    public int getVirtualHeight() { return getHeight(); }
    public void setVirtualExtent(int width, int height) {}
    public void setHorizontalScroll(int x) {}
    public void setVerticalScroll(int y) {}
    public int getVerticalScroll() { return 0; }

    // ---- paint ----
    @Override
    protected void paint(Graphics graphics) {
        if (DEBUG) System.err.println("[ui] Manager.paint " + getClass().getName() + " fields=" + fields.size());
        for (Field f : fields) {
            paintChild(graphics, f);
        }
    }

    private static final boolean DEBUG = Boolean.getBoolean("codloader.debug");

    protected void paintChild(Graphics graphics, Field field) {
        if (DEBUG) System.err.println("[ui]   child " + field.getClass().getName()
                + " " + field.x + "," + field.y + " " + field.width + "x" + field.height
                + " in " + getClass().getSimpleName());
        boolean visible = graphics.pushContext(new XYRect(field.x, field.y, field.width, field.height), field.x, field.y);
        try {
            if (visible) {
                field.paintBackground(graphics);
                field.paint(graphics);
                if (field.isFocus()) field.drawFocus(graphics, true);
            }
        } finally {
            graphics.popContext();
        }
    }

    // ---- input routing: to the focused child first ----
    Field focusedChild() {
        for (Field f : fields) {
            if (f.focused) return f;
            if (f instanceof Manager m) {
                Field c = m.focusedChild();
                if (c != null) return c;
            }
        }
        return null;
    }

    @Override
    protected boolean keyChar(char key, int status, int time) {
        Field f = focusedChild();
        return f != null && f.keyChar(key, status, time);
    }

    @Override
    protected boolean navigationMovement(int dx, int dy, int status, int time) {
        Field f = focusedChild();
        return f != null && f.navigationMovement(dx, dy, status, time);
    }

    @Override
    protected boolean navigationClick(int status, int time) {
        Field f = focusedChild();
        return f != null && f.navigationClick(status, time);
    }
}
