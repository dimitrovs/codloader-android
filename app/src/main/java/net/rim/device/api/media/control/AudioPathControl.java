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

package net.rim.device.api.media.control;

import javax.microedition.media.Control;

public interface AudioPathControl extends Control {
    // values match the documented RIM constants (apps inline them)
    int AUDIO_PATH_HANDSET = 0;
    int AUDIO_PATH_HANDSFREE = 1;
    int AUDIO_PATH_BLUETOOTH = 2;
    int AUDIO_PATH_HEADSET = 3;
    int AUDIO_PATH_HEADSET_HANDSFREE = 4;
    int AUDIO_PATH_BLUETOOTH_A2DP = 5;
    /** Not a real RIM constant (shim legacy alias for the speakerphone path). */
    int AUDIO_PATH_SPEAKER = AUDIO_PATH_HANDSFREE;

    int getAudioPath();

    void setAudioPath(int path);

    boolean canSwitchToPath(int path);

    boolean isPathExplicitlySet();

    void resetAudioPath();

    void forceActive(boolean active);
}
