package com.assistiveball.touch;

import android.accessibilityservice.AccessibilityService;
import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.animation.DecelerateInterpolator;

public class AssistiveBallService extends AccessibilityService
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final int DOUBLE_TAP_WINDOW_MS = 230;
    private static final int LONG_PRESS_MS = 420;
    private static final int SNAP_DURATION_MS = 170;

    private static volatile boolean running = false;

    private WindowManager windowManager;
    private WindowManager.LayoutParams params;
    private AssistiveBallView ballView;
    private SharedPreferences prefs;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ValueAnimator snapAnimator;

    private int touchSlop;
    private int screenWidth;
    private int screenHeight;
    private int ballSizePx;

    private float downRawX;
    private float downRawY;
    private int startX;
    private int startY;

    private boolean isDragging = false;
    private boolean longPressTriggered = false;
    private boolean waitingForDoubleTap = false;

    private final Runnable singleTapRunnable = new Runnable() {
        @Override
        public void run() {
            waitingForDoubleTap = false;
            performActionWithHaptic(GLOBAL_ACTION_BACK, false);
        }
    };

    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isDragging) {
                longPressTriggered = true;
                waitingForDoubleTap = false;
                handler.removeCallbacks(singleTapRunnable);
                performActionWithHaptic(GLOBAL_ACTION_HOME, true);
                if (ballView != null) {
                    ballView.setVisualPressed(false);
                }
            }
        }
    };

    public static boolean isRunning() {
        return running;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        running = true;

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = Prefs.get(this);
        prefs.registerOnSharedPreferenceChangeListener(this);

        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        updateScreenBounds();
        createFloatingBall();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Intentionally unused: zero background event processing for minimal battery/RAM.
    }

    @Override
    public void onInterrupt() {
        // Nothing to interrupt.
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateScreenBounds();
        if (ballView != null && params != null) {
            clampPosition();
            safeUpdateLayout();
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (ballView == null || params == null) {
            return;
        }
        if (Prefs.KEY_OPACITY.equals(key)) {
            ballView.setIdleOpacityPercent(Prefs.getOpacity(this));
        } else if (Prefs.KEY_STYLE.equals(key)) {
            ballView.setStyle(Prefs.getStyle(this));
        } else if (Prefs.KEY_EMOJI.equals(key)) {
            ballView.setEmoji(Prefs.getEmoji(this));
            ballView.setStyle(Prefs.getStyle(this));
        } else if (Prefs.KEY_SIZE_DP.equals(key)) {
            ballSizePx = dpToPx(Prefs.getSizeDp(this));
            params.width = ballSizePx;
            params.height = ballSizePx;
            clampPosition();
            safeUpdateLayout();
        } else if (Prefs.KEY_POS_X.equals(key) || Prefs.KEY_POS_Y.equals(key)) {
            int defaultX = Math.max(0, screenWidth - ballSizePx - dpToPx(8));
            int defaultY = Math.max(0, screenHeight / 2 - ballSizePx / 2);
            int targetX = Prefs.getPosX(this, defaultX);
            int targetY = Prefs.getPosY(this, defaultY);
            if (Math.abs(targetX - params.x) > 2 || Math.abs(targetY - params.y) > 2) {
                params.x = targetX;
                params.y = targetY;
                clampPosition();
                safeUpdateLayout();
            }
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        cancelSnapAnimator();
        if (prefs != null) {
            prefs.unregisterOnSharedPreferenceChangeListener(this);
        }
        removeFloatingBall();
        super.onDestroy();
    }

    private void createFloatingBall() {
        removeFloatingBall();

        ballSizePx = dpToPx(Prefs.getSizeDp(this));
        int defaultX = Math.max(0, screenWidth - ballSizePx - dpToPx(8));
        int defaultY = Math.max(0, screenHeight / 2 - ballSizePx / 2);

        params = new WindowManager.LayoutParams(
                ballSizePx,
                ballSizePx,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = Prefs.getPosX(this, defaultX);
        params.y = Prefs.getPosY(this, defaultY);
        clampPosition();

        ballView = new AssistiveBallView(this);
        ballView.setStyle(Prefs.getStyle(this));
        ballView.setEmoji(Prefs.getEmoji(this));
        ballView.setIdleOpacityPercent(Prefs.getOpacity(this));
        ballView.setContentDescription("Assistive Ball");
        ballView.setOnTouchListener((v, event) -> handleTouch(event));

        try {
            windowManager.addView(ballView, params);
        } catch (RuntimeException ignored) {
            ballView = null;
        }
    }

    private void removeFloatingBall() {
        if (windowManager != null && ballView != null) {
            try {
                windowManager.removeView(ballView);
            } catch (RuntimeException ignored) {
            }
            ballView = null;
        }
    }

    private boolean handleTouch(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                cancelSnapAnimator();
                downRawX = event.getRawX();
                downRawY = event.getRawY();
                startX = params.x;
                startY = params.y;
                isDragging = false;
                longPressTriggered = false;
                ballView.setVisualPressed(true);
                handler.removeCallbacks(longPressRunnable);
                handler.postDelayed(longPressRunnable, LONG_PRESS_MS);
                return true;

            case MotionEvent.ACTION_MOVE: {
                float dx = event.getRawX() - downRawX;
                float dy = event.getRawY() - downRawY;
                if (!isDragging && (dx * dx + dy * dy) > (touchSlop * touchSlop)) {
                    isDragging = true;
                    waitingForDoubleTap = false;
                    handler.removeCallbacks(longPressRunnable);
                    handler.removeCallbacks(singleTapRunnable);
                }
                if (isDragging) {
                    params.x = Math.round(startX + dx);
                    params.y = Math.round(startY + dy);
                    clampPosition();
                    safeUpdateLayout();
                }
                return true;
            }

            case MotionEvent.ACTION_UP:
                handler.removeCallbacks(longPressRunnable);
                ballView.setVisualPressed(false);

                if (longPressTriggered) {
                    longPressTriggered = false;
                    return true;
                }

                if (isDragging) {
                    isDragging = false;
                    if (Prefs.isSnapToEdge(this)) {
                        snapToNearestEdge();
                    } else {
                        Prefs.savePosition(this, params.x, params.y);
                    }
                    return true;
                }

                if (waitingForDoubleTap) {
                    waitingForDoubleTap = false;
                    handler.removeCallbacks(singleTapRunnable);
                    performActionWithHaptic(GLOBAL_ACTION_RECENTS, false);
                } else {
                    waitingForDoubleTap = true;
                    handler.postDelayed(singleTapRunnable, DOUBLE_TAP_WINDOW_MS);
                }
                return true;

            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(longPressRunnable);
                ballView.setVisualPressed(false);
                isDragging = false;
                longPressTriggered = false;
                return true;

            default:
                return false;
        }
    }

    private void performActionWithHaptic(int globalAction, boolean strong) {
        if (ballView != null && Prefs.isHapticEnabled(this)) {
            int feedback = strong
                    ? HapticFeedbackConstants.LONG_PRESS
                    : HapticFeedbackConstants.KEYBOARD_TAP;
            ballView.performHapticFeedback(feedback, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
        }
        performGlobalAction(globalAction);
    }

    private void snapToNearestEdge() {
        cancelSnapAnimator();
        int edgeMargin = dpToPx(6);
        int maxRight = Math.max(edgeMargin, screenWidth - ballSizePx - edgeMargin);
        int center = params.x + ballSizePx / 2;
        final int targetX = (center < screenWidth / 2) ? edgeMargin : maxRight;
        final int currentX = params.x;

        if (currentX == targetX) {
            Prefs.savePosition(this, params.x, params.y);
            return;
        }

        snapAnimator = ValueAnimator.ofInt(currentX, targetX);
        snapAnimator.setDuration(SNAP_DURATION_MS);
        snapAnimator.setInterpolator(new DecelerateInterpolator());
        snapAnimator.addUpdateListener(anim -> {
            if (params == null || ballView == null) {
                return;
            }
            params.x = (int) anim.getAnimatedValue();
            safeUpdateLayout();
        });
        snapAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (params != null) {
                    Prefs.savePosition(AssistiveBallService.this, params.x, params.y);
                }
            }
        });
        snapAnimator.start();
    }

    private void cancelSnapAnimator() {
        if (snapAnimator != null) {
            snapAnimator.cancel();
            snapAnimator = null;
        }
    }

    private void updateScreenBounds() {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        screenWidth = metrics.widthPixels;
        screenHeight = metrics.heightPixels;
    }

    private void clampPosition() {
        int maxX = Math.max(0, screenWidth - ballSizePx);
        int minY = dpToPx(24);
        int maxY = Math.max(minY, screenHeight - ballSizePx - dpToPx(24));
        params.x = Math.max(0, Math.min(maxX, params.x));
        params.y = Math.max(minY, Math.min(maxY, params.y));
    }

    private void safeUpdateLayout() {
        if (windowManager != null && ballView != null && params != null) {
            try {
                windowManager.updateViewLayout(ballView, params);
            } catch (RuntimeException ignored) {
            }
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
