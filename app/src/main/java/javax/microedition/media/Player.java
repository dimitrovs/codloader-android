package javax.microedition.media;

public interface Player {
    int CLOSED = 0;
    int UNREALIZED = 100;
    int REALIZED = 200;
    int PREFETCHED = 300;
    int STARTED = 400;
    long TIME_UNKNOWN = -1L;

    void realize();

    void prefetch();

    void start();

    void stop();

    void close();

    void deallocate();

    void setLoopCount(int count);

    int getState();

    long setMediaTime(long now);

    long getMediaTime();

    long getDuration();

    String getContentType();

    Control getControl(String controlType);

    Control[] getControls();

    void addPlayerListener(PlayerListener listener);

    void removePlayerListener(PlayerListener listener);
}
