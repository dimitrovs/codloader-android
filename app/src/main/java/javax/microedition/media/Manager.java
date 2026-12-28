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

package javax.microedition.media;

import java.io.InputStream;
import java.util.Vector;

import javax.microedition.media.control.VolumeControl;

import net.rim.device.api.media.control.AudioPathControl;

/** Silent no-op media implementation. */
public final class Manager {
    private Manager() {}

    public static Player createPlayer(InputStream stream, String type) {
        return new SilentPlayer();
    }

    public static Player createPlayer(String locator) {
        return new SilentPlayer();
    }

    /** A do-nothing player with a plausible state machine. */
    static final class SilentPlayer implements Player {
        private int state = UNREALIZED;
        private final Vector listeners = new Vector();
        private final SilentControl control = new SilentControl();

        @Override public synchronized void realize() {
            if (state == UNREALIZED) state = REALIZED;
        }

        @Override public synchronized void prefetch() {
            if (state == UNREALIZED || state == REALIZED) state = PREFETCHED;
        }

        @Override public void start() {
            synchronized (this) {
                if (state == CLOSED) return;
                state = STARTED;
            }
            notifyListeners(PlayerListener.STARTED, Long.valueOf(0L));
            // Immediately report end of media so loops / chained sounds proceed.
            dev.codloader.runtime.Device.get().post(new Runnable() {
                @Override public void run() {
                    synchronized (SilentPlayer.this) {
                        if (state != STARTED) return;
                        state = PREFETCHED;
                    }
                    notifyListeners(PlayerListener.END_OF_MEDIA, Long.valueOf(0L));
                }
            });
        }

        @Override public void stop() {
            boolean wasStarted;
            synchronized (this) {
                wasStarted = state == STARTED;
                if (wasStarted) state = PREFETCHED;
            }
            if (wasStarted) notifyListeners(PlayerListener.STOPPED, Long.valueOf(0L));
        }

        @Override public void close() {
            synchronized (this) {
                if (state == CLOSED) return;
                state = CLOSED;
            }
            notifyListeners(PlayerListener.CLOSED, null);
        }

        @Override public synchronized void deallocate() {
            if (state == STARTED || state == PREFETCHED) state = REALIZED;
        }

        @Override public void setLoopCount(int count) {}

        @Override public synchronized int getState() { return state; }

        @Override public long setMediaTime(long now) { return now; }

        @Override public long getMediaTime() { return 0L; }

        // No media is actually rendered, so playback "completes" instantly.
        @Override public long getDuration() { return 0L; }

        @Override public String getContentType() { return "audio/x-wav"; }

        @Override public Control getControl(String controlType) { return control; }

        @Override public Control[] getControls() { return new Control[] { control }; }

        @Override public void addPlayerListener(PlayerListener listener) {
            if (listener != null && !listeners.contains(listener)) listeners.addElement(listener);
        }

        @Override public void removePlayerListener(PlayerListener listener) {
            listeners.removeElement(listener);
        }

        private void notifyListeners(String event, Object data) {
            Object[] snapshot;
            synchronized (listeners) {
                snapshot = new Object[listeners.size()];
                listeners.copyInto(snapshot);
            }
            for (int i = 0; i < snapshot.length; i++) {
                try {
                    ((PlayerListener) snapshot[i]).playerUpdate(this, event, data);
                } catch (RuntimeException ignored) {}
            }
        }
    }

    /** Answers every control request the games make. */
    static final class SilentControl implements VolumeControl, AudioPathControl {
        private int level = 100;
        private boolean muted;
        private int path = AUDIO_PATH_HANDSFREE;
        private boolean pathExplicitlySet;

        @Override public int setLevel(int level) {
            this.level = Math.max(0, Math.min(100, level));
            return this.level;
        }

        @Override public int getLevel() { return level; }

        @Override public void setMute(boolean mute) { muted = mute; }

        @Override public boolean isMuted() { return muted; }

        @Override public int getAudioPath() { return path; }

        @Override public void setAudioPath(int path) {
            this.path = path;
            this.pathExplicitlySet = true;
        }

        @Override public boolean canSwitchToPath(int path) {
            return path == AUDIO_PATH_HANDSET || path == AUDIO_PATH_HANDSFREE;
        }

        @Override public boolean isPathExplicitlySet() { return pathExplicitlySet; }

        @Override public void resetAudioPath() {
            path = AUDIO_PATH_HANDSFREE;
            pathExplicitlySet = false;
        }

        @Override public void forceActive(boolean active) {}
    }
}
