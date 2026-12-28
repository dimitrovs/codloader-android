package dev.codloader.android;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

import dev.codloader.runtime.Device;
import dev.codloader.runtime.InputMapper;

/**
 * Displays the 640x480 BlackBerry framebuffer scaled to fit while preserving
 * the 4:3 aspect ratio. Also supports direct touch dragging on the screen to
 * emit trackpad navigation events (great for BrickBreaker's paddle!).
 */
public final class CodDisplayView extends View {
    private final Paint blitPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect srcRect = new Rect(0, 0, Device.WIDTH, Device.HEIGHT);
    private final Rect dstRect = new Rect();

    private float lastX, lastY;
    private float accumX, accumY;
    private boolean moved;
    private float stepPx;

    public CodDisplayView(Context context) {
        super(context);
        setBackgroundColor(0xFF000000);
        setFocusable(true);
        setFocusableInTouchMode(true);
        stepPx = context.getResources().getDisplayMetrics().density * 14f;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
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
        synchronized (dev.front) {
            canvas.drawBitmap(dev.front, srcRect, dstRect, blitPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                lastX = event.getX();
                lastY = event.getY();
                accumX = 0f;
                accumY = 0f;
                moved = false;
                return true;
            }
            case MotionEvent.ACTION_MOVE -> {
                float dx = event.getX() - lastX;
                float dy = event.getY() - lastY;
                lastX = event.getX();
                lastY = event.getY();
                accumX += dx;
                accumY += dy;
                int sx = (int) (accumX / stepPx);
                int sy = (int) (accumY / stepPx);
                if (sx != 0 || sy != 0) {
                    accumX -= sx * stepPx;
                    accumY -= sy * stepPx;
                    moved = true;
                    InputMapper.injectNavigationMovement(sx, sy);
                }
                return true;
            }
            case MotionEvent.ACTION_UP -> {
                if (!moved) {
                    InputMapper.injectNavigationClick(true);
                    InputMapper.injectNavigationClick(false);
                }
                return true;
            }
        }
        return super.onTouchEvent(event);
    }
}
