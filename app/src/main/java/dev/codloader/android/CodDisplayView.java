package dev.codloader.android;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

import dev.codloader.runtime.Device;
import dev.codloader.runtime.InputMapper;
import net.rim.device.api.ui.TouchEvent;

/**
 * Displays the 480×800 BlackBerry framebuffer scaled to fit while preserving
 * its aspect ratio (800×480 when the phone is landscape). Phones larger than
 * that logical screen scale the bitmap up; smaller ones scale it down. A
 * finger on the picture is a Torch touch at that logical point. The on-screen
 * trackpad stays a trackpad.
 */
public final class CodDisplayView extends View {
    private final Paint blitPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect srcRect = new Rect(0, 0, Device.WIDTH, Device.HEIGHT);
    private final Rect dstRect = new Rect();

    /** Pointer that started inside the picture, or -1. */
    private int pointerId = -1;

    public CodDisplayView(Context context) {
        super(context);
        setBackgroundColor(0xFF000000);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        layoutBitmap(w, h);
    }

    /** Fit the current logical screen in the view, keeping its aspect ratio. */
    private void layoutBitmap(int w, int h) {
        if (w <= 0 || h <= 0) return;
        srcRect.set(0, 0, Device.WIDTH, Device.HEIGHT);
        float scale = Math.min((float) w / Device.WIDTH, (float) h / Device.HEIGHT);
        int dw = Math.round(Device.WIDTH * scale);
        int dh = Math.round(Device.HEIGHT * scale);
        int left = (w - dw) / 2;
        int top = (h - dh) / 2;
        dstRect.set(left, top, left + dw, top + dh);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Device dev = Device.get();
        synchronized (dev.paintLock) {
            layoutBitmap(getWidth(), getHeight());
            canvas.drawBitmap(dev.front, srcRect, dstRect, blitPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        layoutBitmap(getWidth(), getHeight());
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                if (!inside(event.getX(), event.getY())) return false;
                pointerId = event.getPointerId(0);
                inject(TouchEvent.DOWN, event.getX(), event.getY());
                return true;
            }
            case MotionEvent.ACTION_MOVE -> {
                int idx = activeIndex(event);
                if (idx < 0) return false;
                inject(TouchEvent.MOVE, event.getX(idx), event.getY(idx));
                return true;
            }
            case MotionEvent.ACTION_UP -> {
                int idx = activeIndex(event);
                if (idx < 0) return false;
                pointerId = -1;
                inject(TouchEvent.UP, event.getX(idx), event.getY(idx));
                return true;
            }
            case MotionEvent.ACTION_CANCEL -> {
                if (pointerId < 0) return false;
                int idx = activeIndex(event);
                float x = idx >= 0 ? event.getX(idx) : event.getX();
                float y = idx >= 0 ? event.getY(idx) : event.getY();
                pointerId = -1;
                inject(TouchEvent.CANCEL, x, y);
                return true;
            }
        }
        return super.onTouchEvent(event);
    }

    private int activeIndex(MotionEvent event) {
        if (pointerId < 0) return -1;
        return event.findPointerIndex(pointerId);
    }

    private boolean inside(float x, float y) {
        return x >= dstRect.left && x < dstRect.right && y >= dstRect.top && y < dstRect.bottom;
    }

    /** Map a view pixel into the logical screen, ignoring the letterbox. */
    private void inject(int kind, float vx, float vy) {
        InputMapper.injectTouch(kind, map(vx, dstRect.left, dstRect.width(), Device.WIDTH),
                map(vy, dstRect.top, dstRect.height(), Device.HEIGHT));
    }

    private static int map(float v, int origin, int span, int logical) {
        if (span <= 0 || logical <= 0) return 0;
        int c = Math.round((v - origin) * logical / span);
        if (c < 0) return 0;
        if (c >= logical) return logical - 1;
        return c;
    }
}
