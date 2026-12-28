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

/** A (non-editable here) styled text field. */
public class RichTextField extends TextField {

    // values match the documented RIM constants (apps inline them);
    // READONLY is inherited from Field
    public static final int TEXT_ALIGN_LEFT = 0;
    public static final int TEXT_ALIGN_HCENTER = 1 << 18;
    public static final int TEXT_ALIGN_RIGHT = 1 << 19;
    public static final int TEXT_JUSTIFY_HCENTER = 1 << 18;
    public static final int TEXT_JUSTIFY_RIGHT = 1 << 19;
    public static final int TEXT_JUSTIFY_LEFT = 1 << 20;
    public static final int USE_TEXT_WIDTH = 1 << 26;

    public RichTextField() {
        this("", 0);
    }

    public RichTextField(String text) {
        this(text, 0);
    }

    public RichTextField(String text, long style) {
        super(style);
        setText(text == null ? "" : text);
    }

    @Override
    public String getText() {
        return super.getText();
    }

    @Override
    public void setText(String text) {
        super.setText(text);
    }
}
