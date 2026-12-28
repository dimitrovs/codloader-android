package dev.codloader.runtime;

import java.util.function.Consumer;

/**
 * Android input mapper: delivers navigation, click, and key events to the
 * active BlackBerry UI shim's {@link EventSink} on the device event thread.
 */
public final class InputMapper {

    /** Implemented by the net.rim UI shim layer. */
    public interface EventSink {
        void keyChar(char ch, int status, int time);
        void keyDown(int keycode, int time);
        void keyUp(int keycode, int time);
        void navigationMovement(int dx, int dy, int status, int time);
        void navigationClick(int status, int time);
        void navigationUnclick(int status, int time);
    }

    public static final int KEY_MENU = 4098;
    public static final int KEY_END = 18;
    public static final int STATUS_ALT = 0x01;
    public static final int STATUS_SHIFT = 0x02;

    private static volatile EventSink sink;

    public static void setSink(EventSink s) {
        sink = s;
    }

    public static void clearSink() {
        sink = null;
    }

    private static void deliver(Consumer<EventSink> action) {
        EventSink s = sink;
        if (s != null) Device.get().post(() -> action.accept(s));
    }

    private static int now() {
        return (int) System.currentTimeMillis();
    }

    public static void injectNavigationMovement(int dx, int dy) {
        int t = now();
        deliver(s -> s.navigationMovement(dx, dy, 0, t));
    }

    public static void injectNavigationClick(boolean down) {
        injectNavigationClick(down, 0);
    }

    public static void injectNavigationClick(boolean down, int status) {
        int t = now();
        if (down) deliver(s -> s.navigationClick(status, t));
        else deliver(s -> s.navigationUnclick(status, t));
    }

    public static void injectChar(char c) {
        injectChar(c, 0);
    }

    public static void injectChar(char c, int status) {
        int t = now();
        deliver(s -> s.keyChar(c, status, t));
    }

    public static void injectKey(int key, boolean down) {
        int t = now();
        int packed = key << 16;
        if (down) deliver(s -> s.keyDown(packed, t));
        else deliver(s -> s.keyUp(packed, t));
    }

    public static void perform(String action) {
        int t = now();
        switch (action) {
            case "click" -> deliver(s -> { s.navigationClick(0, t); s.navigationUnclick(0, t); });
            case "left" -> deliver(s -> s.navigationMovement(-1, 0, 0, t));
            case "right" -> deliver(s -> s.navigationMovement(1, 0, 0, t));
            case "up" -> deliver(s -> s.navigationMovement(0, -1, 0, t));
            case "down" -> deliver(s -> s.navigationMovement(0, 1, 0, t));
            case "esc", "back" -> deliver(s -> s.keyChar((char) 27, 0, t));
            case "menu" -> deliver(s -> { s.keyDown(KEY_MENU << 16, t); s.keyUp(KEY_MENU << 16, t); });
            default -> {
                if (action.startsWith("char:") && action.length() > 5) {
                    char c = action.charAt(5);
                    deliver(s -> s.keyChar(c, 0, t));
                }
            }
        }
    }
}
