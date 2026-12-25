package com.hopefactory2021.fakegpslocation;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;

import org.json.JSONObject;

import java.util.Locale;

final class IslandOverlay extends View {
    interface Callback {
        void onOpenApp();
    }

    private static final int STATUS_RUNNING = 1;
    private static final int STATUS_ROUTE = 2;
    private static final int STATUS_COMPLETE = 3;
    private static final int STATUS_ERROR = 4;

    private final Callback callback;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pill = new RectF();
    private final float density;
    private final int collapsedWidth;
    private final int collapsedHeight;
    private final int expandedWidth;
    private final int expandedHeight;
    private final Runnable autoCollapse = () -> setExpanded(false);

    private WindowManager windowManager;
    private WindowManager.LayoutParams layoutParams;
    private ValueAnimator expansionAnimator;
    private float expansion;
    private boolean expanded;
    private boolean shown;
    private boolean downInside;
    private float downX;
    private float downY;
    private String title = "Location active";
    private String detail = "Virtual Location";
    private String metric = "LIVE";
    private int statusKind = STATUS_RUNNING;
    private int progressPercent;
    private boolean routeMode;

    IslandOverlay(Context context, Callback callback) {
        super(context);
        this.callback = callback;
        density = context.getResources().getDisplayMetrics().density;
        int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
        collapsedWidth = Math.min(dp(238), screenWidth - dp(16));
        collapsedHeight = dp(52);
        expandedWidth = Math.min(dp(336), screenWidth - dp(16));
        expandedHeight = dp(100);
        setClickable(true);
        setFocusable(false);
        setContentDescription("Virtual location island");
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    boolean show() {
        if (shown) {
            return true;
        }
        windowManager = (WindowManager) getContext().getSystemService(Context.WINDOW_SERVICE);
        if (windowManager == null) {
            return false;
        }
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        layoutParams = new WindowManager.LayoutParams(
                collapsedWidth,
                collapsedHeight,
                type,
                flags,
                PixelFormat.TRANSLUCENT);
        layoutParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        layoutParams.x = 0;
        layoutParams.y = statusBarHeight() + dp(6);
        layoutParams.setTitle("Virtual Location Island");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                if (windowManager.isCrossWindowBlurEnabled()) {
                    layoutParams.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
                    layoutParams.setBlurBehindRadius(dp(20));
                }
            } catch (Throwable ignored) {
                // Blur is optional; the capsule remains legible on solid fallback color.
            }
        }
        try {
            windowManager.addView(this, layoutParams);
            shown = true;
            return true;
        } catch (RuntimeException ignored) {
            shown = false;
            return false;
        }
    }

    void hide() {
        mainHandler.removeCallbacks(autoCollapse);
        if (expansionAnimator != null) {
            expansionAnimator.cancel();
            expansionAnimator = null;
        }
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

    void update(JSONObject state) {
        if (state == null) {
            return;
        }
        boolean english = englishUi();
        String status = state.optString("status", "running");
        routeMode = "route".equals(state.optString("mode", "fixed"));
        String lastError = state.optString("lastError", "");
        if ("error".equals(status) || !lastError.isEmpty()) {
            statusKind = STATUS_ERROR;
            title = english ? "Location error" : "定位异常";
            metric = english ? "ERROR" : "异常";
        } else if ("completed".equals(status)) {
            statusKind = STATUS_COMPLETE;
            title = english ? "Route complete" : "路线完成";
            metric = english ? "DONE" : "完成";
        } else if (routeMode) {
            statusKind = STATUS_ROUTE;
            title = english ? "Route active" : "路线运行中";
            metric = progressPercent + "%";
        } else if ("starting".equals(status)) {
            statusKind = STATUS_RUNNING;
            title = english ? "Starting" : "正在启动";
            metric = "LIVE";
        } else {
            statusKind = STATUS_RUNNING;
            title = english ? "Location active" : "定位运行中";
            metric = "verified".equals(state.optString("verification", ""))
                    ? (english ? "VERIFIED" : "已验证")
                    : "LIVE";
        }
        double progress = state.optDouble("progressMeters", 0.0);
        double total = Math.max(0.1, state.optDouble("distanceMeters", 0.0));
        progressPercent = (int) Math.max(0, Math.min(100,
                Math.round(progress / total * 100.0)));
        if (routeMode && statusKind == STATUS_ROUTE) {
            metric = progressPercent + "%";
        }
        String label = state.optString("label", "").trim();
        String address = state.optString("address", "").trim();
        String coordinates = coordinates(state);
        detail = !label.isEmpty() ? label : (!address.isEmpty() ? address : coordinates);
        if (detail.isEmpty()) {
            detail = english ? "Floating capsule fallback" : "跨机型悬浮胶囊";
        }
        setContentDescription(title + ", " + metric + ", " + detail);
        invalidate();
    }

    private void setExpanded(boolean next) {
        mainHandler.removeCallbacks(autoCollapse);
        if (expanded == next && expansionAnimator == null) {
            return;
        }
        expanded = next;
        if (next && shown) {
            updateWindowSize(true);
        }
        float from = expansion;
        float to = next ? 1f : 0f;
        if (expansionAnimator != null) {
            expansionAnimator.cancel();
        }
        expansionAnimator = ValueAnimator.ofFloat(from, to);
        expansionAnimator.setDuration(next ? 230L : 190L);
        expansionAnimator.setInterpolator(new PathInterpolator(0.20f, 0.86f, 0.26f, 1f));
        expansionAnimator.addUpdateListener(animation -> {
            expansion = (float) animation.getAnimatedValue();
            invalidate();
        });
        expansionAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                expansionAnimator = null;
                expansion = expanded ? 1f : 0f;
                if (!expanded && shown) {
                    updateWindowSize(false);
                }
                invalidate();
            }
        });
        expansionAnimator.start();
        if (next) {
            mainHandler.postDelayed(autoCollapse, 5200L);
        }
    }

    private void updateWindowSize(boolean expandedSize) {
        if (!shown || windowManager == null || layoutParams == null) {
            return;
        }
        layoutParams.width = expandedSize ? expandedWidth : collapsedWidth;
        layoutParams.height = expandedSize ? expandedHeight : collapsedHeight;
        try {
            windowManager.updateViewLayout(this, layoutParams);
            requestLayout();
        } catch (RuntimeException ignored) {
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = layoutParams == null ? collapsedWidth : layoutParams.width;
        int height = layoutParams == null ? collapsedHeight : layoutParams.height;
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = lerp(collapsedWidth, expandedWidth, expansion);
        float height = lerp(collapsedHeight, expandedHeight, expansion);
        float left = (getWidth() - width) / 2f;
        float top = dp(2);
        pill.set(left, top, left + width, top + height);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xEC111113);
        float radius = Math.min(dp(28), height / 2f);
        canvas.drawRoundRect(pill, radius, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(0x38FFFFFF);
        canvas.drawRoundRect(pill, radius, radius, paint);

        drawStatusOrb(canvas);
        boolean showExpandedCopy = expansion >= 0.48f;
        if (!showExpandedCopy) {
            drawCollapsedCopy(canvas);
        } else {
            drawExpandedCopy(canvas);
        }
        drawProgress(canvas, showExpandedCopy);
    }

    private void drawStatusOrb(Canvas canvas) {
        float centerX = pill.left + dp(27);
        float centerY = pill.centerY();
        float radius = dp(15);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x290A84FF);
        canvas.drawCircle(centerX, centerY, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.8f));
        paint.setColor(statusColor(0xA8));
        if (routeMode) {
            RectF arc = new RectF(centerX - radius, centerY - radius,
                    centerX + radius, centerY + radius);
            canvas.drawArc(arc, -90f,
                    Math.max(12f, progressPercent * 3.6f), false, paint);
        } else {
            canvas.drawCircle(centerX, centerY, radius, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(statusColor(0xFF));
        canvas.drawCircle(centerX, centerY, dp(statusKind == STATUS_ERROR ? 4.2f : 5.0f), paint);
    }

    private void drawCollapsedCopy(Canvas canvas) {
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        textPaint.setTextSize(sp(13));
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(ellipsize(title, dp(126)), pill.left + dp(50),
                pill.centerY() + dp(4.5f), textPaint);

        textPaint.setTypeface(Typeface.create("sans-serif-semibold", Typeface.NORMAL));
        textPaint.setTextSize(sp(10));
        textPaint.setColor(statusKind == STATUS_ERROR ? 0xFFFF6961 : 0xFF64D2FF);
        textPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(ellipsize(metric, dp(62)), pill.right - dp(17),
                pill.centerY() + dp(3.5f), textPaint);
    }

    private void drawExpandedCopy(Canvas canvas) {
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        textPaint.setTextSize(sp(15));
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(ellipsize(title, pill.width() - dp(160)), pill.left + dp(50),
                pill.top + dp(31), textPaint);

        textPaint.setTypeface(Typeface.create("sans-serif-semibold", Typeface.NORMAL));
        textPaint.setTextSize(sp(10));
        textPaint.setColor(statusKind == STATUS_ERROR ? 0xFFFF6961 : 0xFF64D2FF);
        textPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(ellipsize(metric, dp(70)), pill.right - dp(18),
                pill.top + dp(29), textPaint);

        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        textPaint.setTextSize(sp(11));
        textPaint.setColor(0xFFB8B8BD);
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(ellipsize(detail, pill.width() - dp(69)), pill.left + dp(50),
                pill.top + dp(56), textPaint);

        textPaint.setTextSize(sp(9.5f));
        textPaint.setColor(0xFF8E8E93);
        canvas.drawText("FLOATING ISLAND · LOCAL", pill.left + dp(19),
                pill.top + dp(80), textPaint);
    }

    private void drawProgress(Canvas canvas, boolean expandedCopy) {
        if (!routeMode && !expandedCopy) {
            return;
        }
        float startX = pill.left + dp(expandedCopy ? 19 : 18);
        float endX = pill.right - dp(expandedCopy ? 19 : 18);
        float y = pill.bottom - dp(expandedCopy ? 8 : 6);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp(expandedCopy ? 3 : 2));
        paint.setColor(0x2EFFFFFF);
        canvas.drawLine(startX, y, endX, y, paint);
        paint.setColor(0xFF0A84FF);
        float value = routeMode ? progressPercent / 100f : 1f;
        canvas.drawLine(startX, y, startX + (endX - startX) * value, y, paint);
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downInside = pill.contains(x, y);
                downX = x;
                downY = y;
                return downInside;
            case MotionEvent.ACTION_UP:
                if (!downInside) {
                    return false;
                }
                float moved = (float) Math.hypot(x - downX, y - downY);
                downInside = false;
                if (moved <= dp(12)) {
                    performClick();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                downInside = false;
                return true;
            default:
                return downInside;
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        if (!expanded) {
            setExpanded(true);
        } else {
            setExpanded(false);
            callback.onOpenApp();
        }
        return true;
    }

    private int statusColor(int alpha) {
        int color;
        if (statusKind == STATUS_ERROR) {
            color = Color.rgb(255, 69, 58);
        } else if (statusKind == STATUS_COMPLETE) {
            color = Color.rgb(48, 209, 88);
        } else if (statusKind == STATUS_ROUTE) {
            color = Color.rgb(10, 132, 255);
        } else {
            color = Color.rgb(52, 199, 89);
        }
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private int statusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    private boolean englishUi() {
        JSONObject settings = AppRepository.getData(getContext()).optJSONObject("settings");
        String preference = settings == null
                ? "system" : settings.optString("language", "system");
        if ("en".equals(preference) || "zh".equals(preference)) {
            return "en".equals(preference);
        }
        return "en".equals(AppRepository.systemLanguage(getContext()));
    }

    private String coordinates(JSONObject state) {
        double lat = state.optDouble("lat", Double.NaN);
        double lon = state.optDouble("lon", Double.NaN);
        return GeoMath.valid(lat, lon)
                ? String.format(Locale.US, "%.5f, %.5f", lat, lon) : "";
    }

    private String ellipsize(String value, float width) {
        return TextUtils.ellipsize(
                value == null ? "" : value,
                textPaint,
                Math.max(1f, width),
                TextUtils.TruncateAt.END).toString();
    }

    private float lerp(float from, float to, float amount) {
        return from + (to - from) * amount;
    }

    private int dp(float value) {
        return Math.round(value * density);
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}
