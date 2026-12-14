package org.schabi.newpipe;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.InputDevice;
import android.widget.FrameLayout;

/** In-app remote pointer. No accessibility or overlay permission required. */
final class TvMouse {
    private final Activity activity;
    private View cursor;
    private float x, y;
    private boolean enabled, pressed;
    private long downTime;
    TvMouse(Activity activity) { this.activity = activity; }
    private ViewGroup root() { return (ViewGroup) activity.getWindow().getDecorView(); }
    private void toggle() {
        if (enabled) { hide(); return; }
        ViewGroup root = root();
        if (root.getWidth() == 0) { return; }
        enabled = true;
        x = root.getWidth() / 2f; y = root.getHeight() / 2f;
        cursor = new View(activity) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c) {
                paint.setColor(Color.BLACK); c.drawCircle(15, 15, 14, paint);
                paint.setColor(Color.WHITE); c.drawCircle(15, 15, 10, paint);
                paint.setColor(Color.RED); c.drawCircle(15, 15, 4, paint);
            }
        };
        cursor.setFocusable(false); cursor.setClickable(false);
        cursor.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(cursor, new FrameLayout.LayoutParams(30, 30));
        position();
    }
    private void position() { cursor.setTranslationX(x - 15); cursor.setTranslationY(y - 15); }
    void hide() {
        if (pressed) { send(MotionEvent.ACTION_CANCEL); pressed = false; }
        enabled = false;
        if (cursor != null) { root().removeView(cursor); cursor = null; }
    }
    private void send(int action) {
        MotionEvent event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0);
        event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        try { activity.dispatchTouchEvent(event); } finally { event.recycle(); }
    }
    boolean handle(KeyEvent event) {
        int key = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        if (key == KeyEvent.KEYCODE_MENU) {
            if (down && event.getRepeatCount() == 0) { toggle(); }
            return true;
        }
        if (!enabled) { return false; }
        if (key == KeyEvent.KEYCODE_BACK) { if (down) { hide(); } return false; }
        if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) {
            if (down && !pressed) { downTime = SystemClock.uptimeMillis(); pressed = true; send(MotionEvent.ACTION_DOWN); }
            else if (!down && pressed) { pressed = false; send(MotionEvent.ACTION_UP); }
            return true;
        }
        float dx = 0, dy = 0;
        float step = Math.min(65, 22 + event.getRepeatCount() * 3);
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_LEFT: dx = -step; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: dx = step; break;
            case KeyEvent.KEYCODE_DPAD_UP: dy = -step; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: dy = step; break;
            default: return false;
        }
        if (down) {
            x = Math.max(1, Math.min(root().getWidth() - 2, x + dx));
            y = Math.max(1, Math.min(root().getHeight() - 2, y + dy));
            position();
            if (pressed) { send(MotionEvent.ACTION_MOVE); }
        }
        return true;
    }
}
