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

package net.rim.device.api.system;

public class Alert {
    // values match the documented RIM constants (apps inline them)
    public static final int ALERT_OK = 0;
    public static final int ALERT_ERROR_UNKNOWN = 1;
    public static final int ALERT_ERROR_BAD_DATA = 2;
    public static final int ALERT_ERROR_BAD_STATE = 3;
    public static final int ALERT_ERROR_FILESYSTEM_FULL = 4;

    private static int volume = 100;
    private static int savedVolume = 100;

    private Alert() {}

    public static boolean isAudioSupported() { return false; }

    public static void startAudio(short[] tune, int volume) { checkVolume(volume); }

    public static void stopAudio() {}

    public static boolean isBuzzerSupported() { return false; }

    public static void startBuzzer(short[] tune, int volume) { checkVolume(volume); }

    public static void startBuzzer(short[] tune, int volume, boolean interruptable) { checkVolume(volume); }

    public static void startBuzzer(short[] tune, int volume, int repeat) {}

    /** @deprecated replaced by {@link #startBuzzer(short[], int, boolean)} */
    public static void playBuzzer(short[] tune, int volume) { checkVolume(volume); }

    public static void stopBuzzer() {}

    public static boolean isVibrateSupported() { return false; }

    public static void startVibrate(int duration) {}

    public static void stopVibrate() {}

    public static boolean isMIDISupported() { return false; }

    /** No audio hardware; pretend playback began and completed silently. */
    public static int startMIDI(byte[] tune, boolean interruptable) { return ALERT_OK; }

    public static void stopMIDI() {}

    public static synchronized int getVolume() { return volume; }

    public static synchronized void setVolume(int volume) {
        checkVolume(volume);
        Alert.volume = volume;
    }

    /** Toggles between mute (volume 0) and the persisted volume level. */
    public static synchronized void mute(boolean newMuteState) {
        if (newMuteState) {
            if (volume != 0) savedVolume = volume;
            volume = 0;
        } else if (volume == 0) {
            volume = savedVolume;
        }
    }

    public static void setBuzzerVolume(int volume) { checkVolume(volume); }

    private static void checkVolume(int volume) {
        if (volume < 0 || volume > 100)
            throw new IllegalArgumentException("volume out of range: " + volume);
    }
}
