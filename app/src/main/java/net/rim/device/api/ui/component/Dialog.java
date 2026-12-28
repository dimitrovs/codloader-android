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

import dev.codloader.runtime.Device;
import net.rim.device.api.system.Bitmap;
import net.rim.device.api.ui.Field;
import net.rim.device.api.ui.FieldChangeListener;
import net.rim.device.api.ui.Theme;
import net.rim.device.api.ui.UiApplication;
import net.rim.device.api.ui.container.HorizontalFieldManager;
import net.rim.device.api.ui.container.PopupScreen;
import net.rim.device.api.ui.container.VerticalFieldManager;
import net.rim.device.api.ui.image.Image;

import java.util.ArrayList;
import java.util.List;

/**
 * A modal popup with a message and choice buttons. Modality is implemented by
 * running a nested event pump ({@link Device#pumpOne()}) until the dialog is
 * popped off the screen stack.
 */
public class Dialog extends PopupScreen implements FieldChangeListener {

    // documented RIM constants (apps inline them at compile time)
    public static final int D_OK = 0;
    public static final int D_SAVE = 1;
    public static final int D_DELETE = 2;
    public static final int D_YES_NO = 3;
    public static final int D_OK_CANCEL = 4;
    public static final int CANCEL = -1;
    public static final int OK = 0;
    public static final int SAVE = 1;
    public static final int DISCARD = 2;
    public static final int DELETE = 3;
    public static final int YES = 4;
    public static final int NO = -1;
    public static final int LIST = 1;
    public static final int GLOBAL_STATUS = 33554432;
    public static final int RESULT_NOT_SET = Integer.MIN_VALUE;

    private final VerticalFieldManager content;
    private final HorizontalFieldManager buttonRow;   // plain look only
    private final HorizontalFieldManager header;      // themed look only
    private final List<ButtonField> buttons = new ArrayList<>();
    private final int[] values;
    private final int defaultResult;
    private int result = RESULT_NOT_SET;
    private int selected;
    private BitmapField iconField;
    private boolean escapeEnabled = true;

    public Dialog(int type, String message, int defaultChoice, Bitmap icon, long style) {
        this(message, getResourceChoices(type), getResourceValues(type), defaultChoice,
                icon != null ? icon : themeIcon(type == D_OK ? "dialog-information" : "dialog-question"), style);
    }

    public Dialog(String message, Object[] choices, int[] values, int defaultChoice, Bitmap icon) {
        this(message, choices, values, defaultChoice, icon, 0);
    }

    public Dialog(String message, Object[] choices, int[] values, Object defaultObject, Bitmap icon) {
        this(message, choices, values, defaultObject, icon, 0);
    }

    public Dialog(String message, Object[] choices, int[] values, Object defaultObject, Bitmap icon, long style) {
        this(message, choices, values, defaultValueFor(choices, values, defaultObject), icon, style);
    }

    private static int defaultValueFor(Object[] choices, int[] values, Object defaultObject) {
        if (choices != null && defaultObject != null) {
            for (int i = 0; i < choices.length; i++) {
                if (defaultObject.equals(choices[i])) {
                    return values != null && i < values.length ? values[i] : i;
                }
            }
        }
        return 0;
    }

    public Dialog(String message, Object[] choices, int[] values, int defaultChoice, Bitmap icon, long style) {
        super(new DialogManager(), style);
        content = (VerticalFieldManager) getDelegate();

        if (choices == null) choices = new Object[0];
        if (values == null || values.length != choices.length) {
            values = new int[choices.length];
            for (int i = 0; i < values.length; i++) values[i] = i;
        }
        this.values = values;
        this.defaultResult = defaultChoice;

        if (Theme.on()) {
            // device layout: icon and message side by side, buttons stacked and centred below
            header = new HorizontalFieldManager();
            iconField = new BitmapField(icon);
            iconField.setMargin(4, 4, 4, 4);
            header.add(iconField);
            if (icon == null) iconField.setMargin(0, 0, 0, 0);
            LabelField label = new LabelField(message == null ? "" : message, Field.FIELD_VCENTER);
            label.setMargin(4, 4, 4, 4);
            header.add(label);
            content.add(header);
            buttonRow = null;
            for (int i = 0; i < choices.length; i++) {
                // shortcut letters are only marked when there is a choice to make
                ButtonField b = new DialogButton(choices[i] == null ? "" : choices[i].toString(), choices.length > 1);
                b.setMargin(DialogButton.GAP, 0, i == choices.length - 1 ? DialogButton.GAP + 4 : DialogButton.GAP, 0);
                b.setChangeListener(this);
                buttons.add(b);
                content.add(b);
            }
        } else {
            header = null;
            if (icon != null) {
                iconField = new BitmapField(icon);
                content.add(iconField);
            }
            if (message != null) {
                content.add(new LabelField(message));
            }
            content.add(new SeparatorField());

            buttonRow = new HorizontalFieldManager();
            for (Object choice : choices) {
                ButtonField b = new ButtonField(choice == null ? "" : choice.toString());
                b.setChangeListener(this);
                buttons.add(b);
                buttonRow.add(b);
            }
            content.add(buttonRow);
        }

        selected = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] == defaultChoice) { selected = i; break; }
        }
    }

    /** Dialog content: at least half the display wide on the device. */
    private static final class DialogManager extends VerticalFieldManager {
        @Override
        protected void sublayout(int width, int height) {
            super.sublayout(width, height);
            int min = Math.min(width, Device.WIDTH / 2);
            if (Theme.on() && getWidth() < min) {
                // re-centre the children in the wider box
                setExtent(min, getHeight());
                for (int i = 0; i < getFieldCount(); i++) {
                    Field f = getField(i);
                    if ((f.getStyle() & Field.FIELD_HALIGN_MASK) == Field.FIELD_HCENTER) {
                        setPositionChild(f, (min - f.getWidth()) / 2, f.getTop());
                    }
                }
            }
        }
    }

    /** A dialog choice button: fixed minimum width, first letter underlined as its shortcut. */
    private static final class DialogButton extends ButtonField {
        static final int GAP = 17;

        private final boolean shortcut;

        DialogButton(String label, boolean shortcut) {
            super(label, Field.FIELD_HCENTER | ButtonField.CONSUME_CLICK);
            this.shortcut = shortcut;
        }

        @Override
        protected void layout(int width, int height) {
            super.layout(width, height);
            int min = Math.min(width, Device.WIDTH * 30 / 100);
            if (getWidth() < min) setExtent(min, getHeight());
        }

        @Override
        protected void paint(net.rim.device.api.ui.Graphics g) {
            super.paint(g);
            String label = getLabel();
            if (!shortcut || label.isEmpty()) return;
            net.rim.device.api.ui.Font font = getFont();
            int x = (getWidth() - font.getAdvance(label) + 1) / 2;
            int y = Theme.BUTTON_PAD_TOP + font.getAscent() + 2;
            int saved = g.getColor();
            g.setColor(isFocus() ? Theme.BUTTON_TEXT_FOCUS : Theme.BUTTON_TEXT);
            g.fillRect(x + 1, y, font.getAdvance(label.substring(0, 1)) - 2, 2);
            g.setColor(saved);
        }
    }

    /** Standard icon for a dialog type: a bundled open-source icon centred in the 80 px icon box. */
    private static Bitmap themeIcon(String name) {
        return Theme.dialogIcon(name);
    }

    /** Add an extra field to the dialog content. */
    @Override
    public void add(Field field) {
        if (content == null) {
            super.add(field); // delegate manager, added during construction
        } else {
            content.add(field);
        }
    }

    public void setIcon(Image image) {
        Bitmap bmp = image == null ? null : image.getBitmap();
        if (iconField != null) {
            iconField.setBitmap(bmp);
            if (header != null) iconField.setMargin(bmp == null ? 0 : 4, bmp == null ? 0 : 4, bmp == null ? 0 : 4, bmp == null ? 0 : 4);
        } else if (bmp != null) {
            iconField = new BitmapField(bmp);
            content.insert(iconField, 0);
        }
        invalidate();
    }

    /** Value of the selected choice; {@link #RESULT_NOT_SET} until the dialog closes. */
    public int getSelectedValue() {
        return result;
    }

    /** Sets the default (initially selected) choice index. */
    public final void setDefault(int defaultChoice) {
        if (defaultChoice >= 0 && defaultChoice < buttons.size()) {
            selected = defaultChoice;
            if (isDisplayed()) focusSelected();
        }
    }

    /** Activates the choice with the given value (or index if built without values). */
    public void select(int value) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == value) {
                choose(i);
                return;
            }
        }
        result = value;
        close();
    }

    public void setDontAskAgainPrompt(boolean prompt) {}

    public boolean isDontAskAgainChecked() { return false; }

    /** @deprecated use {@link #isDontAskAgainChecked()} */
    public boolean getDontAskAgainValue() { return false; }

    // ---- modality ----

    /** The message field of the dialog (RIM API exposes it for styling). */
    public RichTextField getLabel() {
        for (int i = 0; i < content.getFieldCount(); i++) {
            if (content.getField(i) instanceof RichTextField r) return r;
        }
        RichTextField r = new RichTextField("", 0);
        content.add(r);
        return r;
    }

    public final void setEscapeEnabled(boolean escapeEnabled) {
        this.escapeEnabled = escapeEnabled;
    }

    /** Programmatic cancel: close with the CANCEL result. */
    public void cancel() {
        result = CANCEL;
        close();
    }

    /** Displays this dialog modelessly (does not wait for user input). */
    public void show() {
        UiApplication app = UiApplication.getUiApplication();
        if (app != null && !isDisplayed()) app.pushScreen(this);
    }

    /** Displays this dialog modelessly with the given priority. */
    public void show(int priority) {
        show();
    }

    public int doModal() {
        Device dev = Device.get();
        if (!dev.isDispatchThread()) {
            System.err.println("[codloader] Dialog.doModal() called off the dispatch thread;"
                    + " returning default choice " + defaultResult + " without showing UI");
            return defaultResult;
        }
        UiApplication app = UiApplication.getUiApplication();
        if (app == null) {
            System.err.println("[codloader] Dialog.doModal(): no UiApplication; returning default");
            return defaultResult;
        }
        app.pushScreen(this);
        while (isDisplayed()) {
            if (!dev.pumpOne()) break;
        }
        return result;
    }

    @Override
    protected void onDisplay() {
        super.onDisplay();
        result = RESULT_NOT_SET; // reset on (re)open, per the 7.1 contract
        focusSelected();
    }

    private void focusSelected() {
        if (!buttons.isEmpty()) {
            selected = Math.max(0, Math.min(selected, buttons.size() - 1));
            buttons.get(selected).setFocus();
        }
    }

    private void choose(int index) {
        if (index >= 0 && index < values.length) {
            result = values[index];
        }
        close();
    }

    // ---- input ----

    @Override
    public void fieldChanged(Field field, int context) {
        int i = buttons.indexOf(field);
        if (i >= 0) {
            selected = i;
            choose(i);
        }
    }

    @Override
    public boolean navigationMovement(int dx, int dy, int status, int time) {
        if (buttons.isEmpty()) return false;
        int delta = dx != 0 ? dx : dy;
        if (delta == 0) return true;
        int n = buttons.size();
        selected = ((selected + (delta > 0 ? 1 : -1)) % n + n) % n;
        focusSelected();
        invalidate();
        return true;
    }

    @Override
    public boolean navigationClick(int status, int time) {
        if (super.navigationClick(status, time)) return true;
        choose(selected);
        return true;
    }

    @Override
    public boolean keyChar(char key, int status, int time) {
        if (key == '\n' || key == '\r') {
            choose(selected);
            return true;
        }
        if (key == 27) { // escape: dismiss with CANCEL (if escape handling is enabled)
            if (escapeEnabled) {
                result = CANCEL;
                close();
            }
            return true;
        }
        return super.keyChar(key, status, time);
    }

    // ---- standard dialog resources (D_OK, D_SAVE, D_DELETE, D_YES_NO, D_OK_CANCEL) ----

    protected static String[] getResourceChoices(int type) {
        switch (type) {
            case D_SAVE: return new String[] { "Save", "Discard", "Cancel" };
            case D_DELETE: return new String[] { "Delete", "Cancel" };
            case D_YES_NO: return new String[] { "Yes", "No" };
            case D_OK_CANCEL: return new String[] { "OK", "Cancel" };
            default: return new String[] { "OK" };
        }
    }

    protected static int[] getResourceValues(int type) {
        switch (type) {
            case D_SAVE: return new int[] { SAVE, DISCARD, CANCEL };
            case D_DELETE: return new int[] { DELETE, CANCEL };
            case D_YES_NO: return new int[] { YES, NO };
            case D_OK_CANCEL: return new int[] { OK, CANCEL };
            default: return new int[] { OK };
        }
    }

    protected static String getResourceMessage(int type) {
        switch (type) {
            case D_SAVE: return "Changes made!";
            case D_DELETE: return "Delete?";
            default: return "";
        }
    }

    public static int getResourceDefaultValue(int type) {
        switch (type) {
            case D_SAVE: return SAVE;
            case D_DELETE: return CANCEL;
            case D_YES_NO: return YES;
            default: return OK;
        }
    }

    // ---- static conveniences ----

    public static void alert(String message) {
        new Dialog(D_OK, message, OK, null, 0).doModal();
    }

    public static void inform(String message) {
        new Dialog(D_OK, message, OK, null, 0).doModal();
    }

    public static int ask(int type) {
        return ask(type, getResourceMessage(type), getResourceDefaultValue(type));
    }

    public static int ask(int type, String message) {
        return ask(type, message, getResourceDefaultValue(type));
    }

    public static int ask(int type, String message, int defaultChoice) {
        return new Dialog(type, message, defaultChoice, null, 0).doModal();
    }

    public static int ask(String message, Object[] choices, int defaultChoice) {
        return ask(message, choices, null, defaultChoice);
    }

    public static int ask(String message, Object[] choices, int[] values, int defaultChoice) {
        return new Dialog(message, choices, values, defaultChoice, null, 0).doModal();
    }
}
