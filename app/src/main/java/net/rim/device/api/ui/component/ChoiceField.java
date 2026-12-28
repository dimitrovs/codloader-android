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

package net.rim.device.api.ui.component;

import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.FieldChangeListener;

/** Base class for fields that present a list of choices. */
public class ChoiceField extends Field {

    // value matches the documented RIM constant (apps inline it)
    public static final int CONTEXT_CHANGE_OPTION = 2;

    private String label = "";
    private int numChoices;
    private int selectedIndex;

    public ChoiceField() {
        this(0);
    }

    public ChoiceField(long style) {
        super(style | FOCUSABLE);
    }

    protected ChoiceField(String label, int numChoices, int index) {
        this(label, numChoices, index, 0);
    }

    protected ChoiceField(String label, int numChoices, int index, long style) {
        this(style);
        this.label = label == null ? "" : label;
        this.numChoices = numChoices;
        this.selectedIndex = numChoices > 0 ? index : 0;
    }

    public String getLabel() { return label; }

    public void setLabel(String label) {
        this.label = label == null ? "" : label;
        updateLayout();
        invalidate();
    }

    public int getSize() {
        return numChoices;
    }

    /** Resets the number of choices; selection returns to index 0. */
    protected void setSize(int size) {
        numChoices = size;
        selectedIndex = 0;
        updateLayout();
        invalidate();
    }

    protected void setNumberOfChoices(int numChoices) {
        setSize(numChoices);
    }

    public Object getChoice(int index) {
        return null;
    }

    /** Index of the current choice, or -1 if the field is empty. */
    public int getSelectedIndex() {
        return getSize() == 0 ? -1 : selectedIndex;
    }

    public void setSelectedIndex(int index) {
        setSelectedIndex(index, FieldChangeListener.PROGRAMMATIC);
    }

    protected void setSelectedIndex(int index, int context) {
        if (context != FieldChangeListener.PROGRAMMATIC && index != selectedIndex) setDirty(true);
        selectedIndex = index;
        fieldChangeNotify(context);
        invalidate();
    }

    /** Selects the first choice equal to the given object; no match leaves the selection. */
    public void setSelectedIndex(Object object) {
        for (int i = 0, n = getSize(); i < n; i++) {
            if (object.equals(getChoice(i))) {
                setSelectedIndex(i);
                return;
            }
        }
    }

    protected int getWidthOfChoice(int index) {
        Object c = getChoice(index);
        return c == null ? 0 : getFont().getAdvance(c.toString());
    }

    protected int getHeightOfChoices() {
        return getFont().getHeight();
    }

    @Override
    public int getPreferredWidth() {
        int max = 0;
        for (int i = 0, n = getSize(); i < n; i++) {
            max = Math.max(max, getWidthOfChoice(i));
        }
        return getFont().getAdvance(label) + 8 + max + 24;
    }

    @Override
    public int getPreferredHeight() {
        return getHeightOfChoices() + 4;
    }

    @Override
    protected void layout(int width, int height) {
        setExtent(Math.min(width, getPreferredWidth()),
                  Math.min(height, getPreferredHeight()));
    }

    /** SPACE advances (with wrap); a letter seeks the next choice starting with it. */
    @Override
    protected boolean keyChar(char key, int status, int time) {
        int n = getSize();
        if (!isEditable() || n == 0) return false;
        int sel = getSelectedIndex();
        if (key == ' ') {
            setSelectedIndex((sel + 1) % n, CONTEXT_CHANGE_OPTION);
            return true;
        }
        if (Character.isLetterOrDigit(key)) {
            for (int step = 1; step <= n; step++) {
                int i = (sel + step) % n;
                Object c = getChoice(i);
                String s = c == null ? "" : c.toString();
                if (!s.isEmpty()
                        && Character.toLowerCase(s.charAt(0)) == Character.toLowerCase(key)) {
                    setSelectedIndex(i, CONTEXT_CHANGE_OPTION);
                    break;
                }
            }
            return true; // consumed even without a match
        }
        return false;
    }
}
