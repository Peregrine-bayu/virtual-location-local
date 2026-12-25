package com.hopefactory2021.fakegpslocation;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import java.util.Locale;

final class JoystickOverlay extends View {
    interface Callback {
        void onMove(double dx, double dy, double power);

        void onSpeedChanged(double speedMps);

        void onClose();
    }

    private static final double[] SPEEDS = {1.4, 4.5, 18.0};
    private static final String[] SPEED_LABELS = {"WALK", "RUN", "DRIVE"};

    private final Callback callback;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF panel = new RectF();
    private final RectF dragHandle = new RectF();
    private final RectF speedPill = new RectF();
    private final RectF closeButton = new RectF();
    private final float density;
    private final int viewWidth;
    private final int viewHeight;
    private WindowManager windowManager;
    private WindowManager.LayoutParams layoutParams;

    private float baseCenterX;
    private float baseCenterY;
    private float baseRadius;
    private float thumbRadius;
    private float thumbX;
    private float thumbY;
    private int gesture = Gesture.NONE;
    private float dragOffsetX;
    private float dragOffsetY;
    private float downRawX;
    private float downRawY;
    private int speedIndex = 0;
    private boolean shown;

    JoystickOverlay(Context context, Callback callback) {
        super(context);
        this.callback = callback;
        density = context.getResources().getDisplayMetrics().density;
        viewWidth = dp(168);
        viewHeight = dp(206);
        setClickable(true);
        setFocusable(false);
        setContentDescription("Virtual location joystick");
        setBackgroundColor(Color.TRANSPARENT);
    }

    void show() {
        if (shown) {
            return;
        }
        windowManager = (WindowManager) getContext().getSystemService(Context.WINDOW_SERVICE);
        if (windowManager == null) {
            return;
        }
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int x = Math.max(dp(8), metrics.widthPixels - viewWidth - dp(8));
        int y = Math.max(dp(80), (int) (metrics.heightPixels * 0.34f));
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        layoutParams = new WindowManager.LayoutParams(
                viewWidth,
                viewHeight,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        layoutParams.gravity = Gravity.TOP | Gravity.START;
        layoutParams.x = x;
        layoutParams.y = y;
        try {
            windowManager.addView(this, layoutParams);
            shown = true;
        } catch (RuntimeException ignored) {
            shown = false;
        }
    }

    void hide() {
        if (!shown || windowManager == null) {
            return;
        }
        shown = false;
        try {
            windowManager.removeViewImmediate(this);
        } catch (RuntimeException ignored) {
        }
    }

    boolean isOverlayShown() {
        return shown;
    }

    double getSpeedMps() {
        return SPEEDS[speedIndex];
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(viewWidth, viewHeight);
        int w = getMeasuredWidth();
        int h = getMeasuredHeight();
        panel.set(dp(4), dp(4), w - dp(4), h - dp(4));
        dragHandle.set(dp(58), dp(9), w - dp(58), dp(27));
        speedPill.set(dp(40), dp(45), w - dp(40), dp(70));
        closeButton.set(w - dp(40), dp(40), w - dp(12), dp(68));
        baseCenterX = w / 2.0f;
        baseCenterY = dp(139);
        baseRadius = dp(48);
        thumbRadius = dp(20);
        if (thumbX == 0.0f && thumbY == 0.0f) {
            thumbX = baseCenterX;
            thumbY = baseCenterY;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawPanel(canvas);
        drawDragHandle(canvas);
        drawSpeedPill(canvas);
        drawCloseButton(canvas);
        drawJoystick(canvas);
    }

    private void drawPanel(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xF7F2F2F7);
        canvas.drawRoundRect(panel, dp(26), dp(26), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(0.8f));
        paint.setColor(0x24000000);
        canvas.drawRoundRect(panel, dp(26), dp(26), paint);
    }

    private void drawDragHandle(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(0x6676767A);
        float cy = dragHandle.centerY();
        for (int i = -1; i <= 1; i++) {
            float x = dragHandle.centerX() + i * dp(14);
            canvas.drawPoint(x, cy, paint);
        }
    }

    private void drawSpeedPill(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFE5E5EA);
        canvas.drawRoundRect(speedPill, dp(13), dp(13), paint);
        paint.setColor(0xFF1C1C1E);
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTextSize(dp(11));
        String value = String.format(Locale.US, "%.1f m/s", SPEEDS[speedIndex]);
        canvas.drawText(value, speedPill.left + dp(11), speedPill.centerY() + dp(4), paint);
        paint.setTextAlign(Paint.Align.RIGHT);
        paint.setTextSize(dp(9));
        paint.setColor(0xFF007AFF);
        canvas.drawText(SPEED_LABELS[speedIndex], speedPill.right - dp(11), speedPill.centerY() + dp(4), paint);
    }

    private void drawCloseButton(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFE5E5EA);
        canvas.drawCircle(closeButton.centerX(), closeButton.centerY(), dp(14), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(0xFF3A3A3C);
        float half = dp(4.5f);
        float cx = closeButton.centerX();
        float cy = closeButton.centerY();
        canvas.drawLine(cx - half, cy - half, cx + half, cy + half, paint);
        canvas.drawLine(cx + half, cy - half, cx - half, cy + half, paint);
    }

    private void drawJoystick(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(baseCenterX, baseCenterY, baseRadius, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(0x1F000000);
        canvas.drawCircle(baseCenterX, baseCenterY, baseRadius, paint);

        paint.setStrokeWidth(dp(1));
        paint.setColor(0x2476767A);
        canvas.drawLine(baseCenterX - baseRadius + dp(11), baseCenterY,
                baseCenterX + baseRadius - dp(11), baseCenterY, paint);
        canvas.drawLine(baseCenterX, baseCenterY - baseRadius + dp(11),
                baseCenterX, baseCenterY + baseRadius - dp(11), paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x22007AFF);
        canvas.drawCircle(thumbX, thumbY, thumbRadius + dp(4), paint);
        paint.setColor(0xFF007AFF);
        canvas.drawCircle(thumbX, thumbY, thumbRadius, paint);
        paint.setColor(0xE6FFFFFF);
        canvas.drawCircle(thumbX - thumbRadius * 0.28f, thumbY - thumbRadius * 0.28f, dp(3), paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (closeButton.contains(x, y)) {
                    gesture = Gesture.CLOSE;
                } else if (speedPill.contains(x, y)) {
                    gesture = Gesture.SPEED;
                } else if (dragHandle.contains(x, y)) {
                    gesture = Gesture.DRAG;
                    downRawX = event.getRawX();
                    downRawY = event.getRawY();
                    dragOffsetX = layoutParams.x - downRawX;
                    dragOffsetY = layoutParams.y - downRawY;
                } else if (distance(x, y, baseCenterX, baseCenterY) <= baseRadius + dp(12)) {
                    gesture = Gesture.JOYSTICK;
                    updateJoystick(x, y);
                } else {
                    gesture = Gesture.NONE;
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (gesture == Gesture.DRAG) {
                    dragWindow(event.getRawX(), event.getRawY());
                } else if (gesture == Gesture.JOYSTICK) {
                    updateJoystick(x, y);
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (gesture == Gesture.CLOSE) {
                    callback.onClose();
                } else if (gesture == Gesture.SPEED) {
                    speedIndex = (speedIndex + 1) % SPEEDS.length;
                    callback.onSpeedChanged(SPEEDS[speedIndex]);
                    invalidate();
                } else if (gesture == Gesture.JOYSTICK) {
                    resetJoystick();
                }
                gesture = Gesture.NONE;
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (gesture == Gesture.JOYSTICK) {
                    resetJoystick();
                }
                gesture = Gesture.NONE;
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    private void updateJoystick(float x, float y) {
        double dx = x - baseCenterX;
        double dy = y - baseCenterY;
        double distance = Math.hypot(dx, dy);
        double max = baseRadius - dp(5);
        double clamped = Math.min(distance, max);
        double nx = distance > 0.0 ? dx / distance : 0.0;
        double ny = distance > 0.0 ? dy / distance : 0.0;
        thumbX = (float) (baseCenterX + nx * clamped);
        thumbY = (float) (baseCenterY + ny * clamped);
        callback.onMove(nx, ny, clamped / max);
        invalidate();
    }

    private void resetJoystick() {
        thumbX = baseCenterX;
        thumbY = baseCenterY;
        callback.onMove(0.0, 0.0, 0.0);
        invalidate();
    }

    private void dragWindow(float rawX, float rawY) {
        if (windowManager == null || layoutParams == null) {
            return;
        }
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int nextX = (int) (rawX + dragOffsetX);
        int nextY = (int) (rawY + dragOffsetY);
        int maxX = Math.max(0, metrics.widthPixels - viewWidth);
        int maxY = Math.max(0, metrics.heightPixels - viewHeight);
        layoutParams.x = Math.max(0, Math.min(maxX, nextX));
        layoutParams.y = Math.max(dp(24), Math.min(maxY, nextY));
        try {
            windowManager.updateViewLayout(this, layoutParams);
        } catch (RuntimeException ignored) {
        }
    }

    private static double distance(float x1, float y1, float x2, float y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }

    private int dp(float value) {
        return Math.round(value * density);
    }

    private static final class Gesture {
        static final int NONE = 0;
        static final int DRAG = 1;
        static final int JOYSTICK = 2;
        static final int SPEED = 3;
        static final int CLOSE = 4;

        private Gesture() {
        }
    }
}
