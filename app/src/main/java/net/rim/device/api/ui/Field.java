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

/** Base UI element. Coordinates are relative to the containing manager. */
public class Field {
    // style flags — values match the documented RIM constants (apps inline them)
    public static final long FIELD_LEFT = 1L << 32;
    public static final long FIELD_RIGHT = 2L << 32;
    public static final long FIELD_HCENTER = 3L << 32;
    public static final long FIELD_LEADING = (1L << 32) | (1L << 42);
    public static final long FIELD_TRAILING = (2L << 32) | (1L << 42);
    public static final long FIELD_HALIGN_MASK = (3L << 32) | (1L << 42);
    public static final long FIELD_TOP = 4L << 32;
    public static final long FIELD_BOTTOM = 8L << 32;
    public static final long FIELD_VCENTER = 12L << 32;
    public static final long FIELD_VALIGN_MASK = 12L << 32;
    public static final long SPELLCHECKABLE = 1L << 40;
    public static final long NON_SPELLCHECKABLE = 2L << 40;
    public static final long SPELLCHECKABLE_MASK = 3L << 40;
    public static final long EDITABLE = 1L << 52;
    public static final long READONLY = 2L << 52;
    public static final long EDITABLE_MASK = 3L << 52;
    public static final long FOCUSABLE = 1L << 54;
    public static final long NON_FOCUSABLE = 2L << 54;
    public static final long FOCUSABLE_MASK = 3L << 54;
    public static final long USE_ALL_WIDTH = 1L << 60;
    public static final long USE_ALL_HEIGHT = 1L << 61;

    public static final int ACTION_INVOKE = 1;

    public static final int AXIS_SEQUENTIAL = 0;
    public static final int AXIS_HORIZONTAL = 1;
    public static final int AXIS_VERTICAL = 2;

    public static final int HIGHLIGHT_FOCUS = 1;
    public static final int HIGHLIGHT_SELECT = 2;

    public static final int VISUAL_STATE_NORMAL = 0;
    public static final int VISUAL_STATE_ACTIVE = 1;
    public static final int VISUAL_STATE_FOCUS = 2;
    public static final int VISUAL_STATE_DISABLED = 3;
    public static final int VISUAL_STATE_DISABLED_FOCUS = 4;

    // onFocus direction constants
    public static final int STATUS_MOVE_FOCUS_HORIZONTALLY = 1 << 16;
    public static final int STATUS_MOVE_FOCUS_VERTICALLY = 1 << 17;

    protected long style;
    Manager manager;
    int x, y;            // position within manager
    int width, height;   // extent
    private Font font = Font.getDefault();
    private FieldChangeListener changeListener;
    private FocusChangeListener focusListener;
    boolean focused;

    public Field() {
        this(0);
    }

    public Field(long style) {
        this.style = style;
    }

    // ---- geometry ----
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getLeft() { return x; }
    public int getTop() { return y; }
    public XYRect getExtent() { return new XYRect(x, y, width, height); }
    public int getContentWidth() { return width; }
    public int getContentHeight() { return height; }
    public int getContentLeft() { return x; }
    public int getContentTop() { return y; }
    public XYRect getContentRect() { return new XYRect(x, y, width, height); }

    protected void setExtent(int width, int height) {
        this.width = width;
        this.height = height;
    }

    protected void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getPreferredWidth() { return width; }
    public int getPreferredHeight() { return height; }

    // ---- hierarchy ----
    public Manager getManager() { return manager; }

    public Screen getScreen() {
        for (Field f = this; f != null; f = f.manager) {
            if (f instanceof Screen s) return s;
        }
        return null;
    }

    public long getStyle() { return style; }

    public boolean isStyle(long s) { return (style & s) == s; }

    // ---- layout & paint hooks (overridden by app subclasses) ----
    protected void layout(int width, int height) {
        int w = isStyle(USE_ALL_WIDTH) ? width
                : Math.min(width, getPreferredWidth() > 0 ? getPreferredWidth() : width);
        int h = isStyle(USE_ALL_HEIGHT) ? height
                : Math.min(height, getPreferredHeight() > 0 ? getPreferredHeight() : height);
        setExtent(w, h);
    }

    protected void paint(Graphics graphics) {}

    protected void paintBackground(Graphics graphics) {
        if (background != null) {
            background.draw(graphics, new XYRect(0, 0, width, height));
        }
        if (border != null) {
            border.paint(graphics, new XYRect(0, 0, width, height));
        }
    }

    public void invalidate() {
        Screen s = getScreen();
        if (s != null) s.requestRepaint();
    }

    public void invalidate(int x, int y, int width, int height) {
        invalidate();
    }

    protected void updateLayout() {
        Screen s = getScreen();
        if (s != null) s.requestRelayout();
        Manager m = manager;
        if (m != null) m.invalidate();
        else invalidate();
    }

    // ---- focus ----
    public boolean isFocusable() { return (style & FOCUSABLE) != 0; }
    public boolean isFocus() { return focused; }

    public void setFocus() {
        Screen s = getScreen();
        if (s != null) s.setFocusField(this);
    }

    protected void onFocus(int direction) {
        focused = true;
        invalidate();
    }

    protected void onUnfocus() {
        focused = false;
        invalidate();
    }

    protected void drawFocus(Graphics graphics, boolean on) {}

    public void setFocusListener(FocusChangeListener listener) { focusListener = listener; }

    // ---- change notification ----
    public void setChangeListener(FieldChangeListener listener) { changeListener = listener; }
    public FieldChangeListener getChangeListener() { return changeListener; }

    protected void fieldChangeNotify(int context) {
        FieldChangeListener l = changeListener;
        if (l != null) l.fieldChanged(this, context);
    }

    // ---- input hooks ----
    protected boolean keyChar(char key, int status, int time) { return false; }
    protected boolean keyDown(int keycode, int time) { return false; }
    protected boolean keyUp(int keycode, int time) { return false; }
    protected boolean keyControl(char ch, int status, int time) { return false; }
    protected boolean keyStatus(int keycode, int time) { return false; }
    protected boolean keyRepeat(int keycode, int time) { return false; }
    public boolean invokeAction(int action) { return false; }
    public boolean trackwheelClick(int status, int time) { return false; }
    protected boolean navigationMovement(int dx, int dy, int status, int time) { return false; }
    protected boolean navigationClick(int status, int time) { return false; }
    protected boolean navigationUnclick(int status, int time) { return false; }
    protected boolean touchEvent(TouchEvent message) { return false; }

    // ---- font ----
    public Font getFont() { return font; }
    public void setFont(Font f) { this.font = f; }

    // ---- misc ----
    int marginTop, marginRight, marginBottom, marginLeft;

    public void setMargin(int top, int right, int bottom, int left) {
        marginTop = top; marginRight = right; marginBottom = bottom; marginLeft = left;
        updateLayout();
    }

    public void setMargin(XYEdges margin) {
        setMargin(margin.top, margin.right, margin.bottom, margin.left);
    }

    /** Text colour for this field's surroundings (white inside popups, black on plain screens). */
    protected int themeForeground() {
        Screen s = getScreen();
        return s != null ? s.themeForegroundColor() : 0x000000;
    }
    public void setMinimalWidth(int width) {}
    public void setPadding(int top, int right, int bottom, int left) {}
    public int getPaddingLeft() { return 0; }
    public int getPaddingRight() { return 0; }
    public int getPaddingTop() { return 0; }
    public int getPaddingBottom() { return 0; }
    public int getMarginLeft() { return marginLeft; }
    public int getMarginRight() { return marginRight; }
    public int getMarginTop() { return marginTop; }
    public int getMarginBottom() { return marginBottom; }
    public net.rim.device.api.ui.decor.Border getBorder() {
        return border != null ? border : new net.rim.device.api.ui.decor.Border(0, 0, 0, 0);
    }

    public void setBorder(net.rim.device.api.ui.decor.Border border) {
        this.border = border;
        updateLayout();
    }

    public void setBorder(net.rim.device.api.ui.decor.Border border, boolean dontLayout) {
        this.border = border;
        if (!dontLayout) updateLayout();
        else invalidate();
    }

    private net.rim.device.api.ui.decor.Border border;
    private net.rim.device.api.ui.decor.Background background;

    public void setBackground(net.rim.device.api.ui.decor.Background background) {
        this.background = background;
        invalidate();
    }

    public net.rim.device.api.ui.decor.Background getBackground() { return background; }
    public boolean isVisible() { return true; }
    public boolean isEditable() { return (style & READONLY) == 0; }
    public void setEditable(boolean editable) {}
    private boolean dirty;

    /** True once the user has changed this field's value (cleared by setDirty(false)). */
    public boolean isDirty() { return dirty; }
    public void setDirty(boolean dirty) { this.dirty = dirty; }

    public void getFocusRect(XYRect rect) {
        rect.set(0, 0, width, height);
    }

    public void getExtent(XYRect rect) {
        rect.set(x, y, width, height);
    }

    /** Convert a field-relative rect to screen coordinates. */
    public void transformToScreen(XYRect rect) {
        for (Field f = this; f != null && !(f instanceof Screen); f = f.manager) {
            rect.translate(f.x, f.y);
        }
    }
}
