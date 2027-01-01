package com.assistiveball.touch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class AssistiveBallView extends View {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private float idleAlpha = 0.65f;
    private boolean pressedState = false;
    private int style = Prefs.STYLE_CLASSIC;
    private String emoji = Prefs.DEFAULT_EMOJI;

    public AssistiveBallView(Context context) {
        super(context);
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStyle(Paint.Style.STROKE);
        corePaint.setStyle(Paint.Style.FILL);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(Color.WHITE);

        setLayerType(LAYER_TYPE_NONE, null);
        applyAlpha();
    }

    public void setIdleOpacityPercent(int percent) {
        int clamped = Math.max(Prefs.MIN_OPACITY, Math.min(Prefs.MAX_OPACITY, percent));
        this.idleAlpha = clamped / 100f;
        applyAlpha();
    }

    public void setStyle(int style) {
        this.style = style;
        invalidate();
    }

    public void setEmoji(String emoji) {
        this.emoji = (emoji == null || emoji.isEmpty()) ? Prefs.DEFAULT_EMOJI : emoji;
        invalidate();
    }

    public void setVisualPressed(boolean pressed) {
        if (this.pressedState == pressed) {
            return;
        }
        this.pressedState = pressed;
        float targetScale = pressed ? 0.88f : 1.0f;
        animate()
                .scaleX(targetScale)
                .scaleY(targetScale)
                .setDuration(pressed ? 70 : 120)
                .start();
        applyAlpha();
    }

    private void applyAlpha() {
        float targetAlpha = pressedState ? Math.min(1.0f, idleAlpha + 0.25f) : idleAlpha;
        setAlpha(targetAlpha);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float radius = Math.min(w, h) * 0.44f;

        if (radius <= 0f) {
            return;
        }

        switch (style) {
            case Prefs.STYLE_IPHONE:
                drawIPhoneStyle(canvas, cx, cy, radius);
                break;
            case Prefs.STYLE_ANDROID:
                drawAndroidStyle(canvas, cx, cy, radius);
                break;
            case Prefs.STYLE_NEON:
                drawNeonStyle(canvas, cx, cy, radius);
                break;
            case Prefs.STYLE_MINIMAL:
                drawMinimalStyle(canvas, cx, cy, radius);
                break;
            case Prefs.STYLE_EMOJI:
                drawEmojiStyle(canvas, cx, cy, radius);
                break;
            case Prefs.STYLE_CLASSIC:
            default:
                drawClassicStyle(canvas, cx, cy, radius);
                break;
        }
    }

    private void drawClassicStyle(Canvas canvas, float cx, float cy, float radius) {
        float strokeW = Math.max(1.5f, radius * 0.065f);

        fillPaint.setColor(Color.rgb(28, 32, 40));
        fillPaint.setAlpha(185);
        canvas.drawCircle(cx, cy, radius, fillPaint);

        strokePaint.setColor(Color.WHITE);
        strokePaint.setStrokeWidth(strokeW);
        strokePaint.setAlpha(155);
        canvas.drawCircle(cx, cy, radius - strokeW * 0.5f, strokePaint);

        ringPaint.setColor(Color.WHITE);
        ringPaint.setStrokeWidth(Math.max(1.5f, radius * 0.06f));
        ringPaint.setAlpha(215);
        canvas.drawCircle(cx, cy, radius * 0.54f, ringPaint);

        corePaint.setColor(Color.WHITE);
        corePaint.setAlpha(235);
        canvas.drawCircle(cx, cy, radius * 0.34f, corePaint);
    }

    private void drawIPhoneStyle(Canvas canvas, float cx, float cy, float radius) {
        // Iconic iOS AssistiveTouch rounded squircle with 3 concentric frosted white rings
        float half = radius * 0.98f;
        float corner = radius * 0.44f;
        rect.set(cx - half, cy - half, cx + half, cy + half);

        fillPaint.setColor(Color.rgb(20, 20, 24));
        fillPaint.setAlpha(215);
        canvas.drawRoundRect(rect, corner, corner, fillPaint);

        float borderW = Math.max(1.2f, radius * 0.045f);
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStrokeWidth(borderW);
        strokePaint.setAlpha(65);
        canvas.drawRoundRect(rect, corner, corner, strokePaint);

        // Outer translucent ring
        corePaint.setColor(Color.WHITE);
        corePaint.setAlpha(72);
        canvas.drawCircle(cx, cy, radius * 0.68f, corePaint);

        // Middle translucent ring
        corePaint.setAlpha(128);
        canvas.drawCircle(cx, cy, radius * 0.51f, corePaint);

        // Crisp inner iOS circle
        corePaint.setAlpha(245);
        canvas.drawCircle(cx, cy, radius * 0.35f, corePaint);
    }

    private void drawAndroidStyle(Canvas canvas, float cx, float cy, float radius) {
        // Clean Material You / Pixel-inspired circle with blue accent ring
        fillPaint.setColor(Color.rgb(23, 28, 38));
        fillPaint.setAlpha(225);
        canvas.drawCircle(cx, cy, radius, fillPaint);

        float strokeW = Math.max(2f, radius * 0.09f);
        strokePaint.setColor(Color.rgb(79, 140, 255));
        strokePaint.setStrokeWidth(strokeW);
        strokePaint.setAlpha(230);
        canvas.drawCircle(cx, cy, radius - strokeW * 0.6f, strokePaint);

        // Soft inner white dot (like a navigation home pill circle)
        corePaint.setColor(Color.WHITE);
        corePaint.setAlpha(240);
        canvas.drawCircle(cx, cy, radius * 0.34f, corePaint);

        ringPaint.setColor(Color.rgb(168, 199, 250));
        ringPaint.setStrokeWidth(Math.max(1.5f, radius * 0.055f));
        ringPaint.setAlpha(200);
        canvas.drawCircle(cx, cy, radius * 0.56f, ringPaint);
    }

    private void drawNeonStyle(Canvas canvas, float cx, float cy, float radius) {
        fillPaint.setColor(Color.rgb(10, 14, 24));
        fillPaint.setAlpha(220);
        canvas.drawCircle(cx, cy, radius, fillPaint);

        // Soft outer cyan halo stroke
        strokePaint.setColor(Color.rgb(34, 211, 238));
        strokePaint.setStrokeWidth(Math.max(2.5f, radius * 0.14f));
        strokePaint.setAlpha(85);
        canvas.drawCircle(cx, cy, radius * 0.88f, strokePaint);

        // Crisp neon inner ring
        ringPaint.setColor(Color.rgb(56, 189, 248));
        ringPaint.setStrokeWidth(Math.max(1.8f, radius * 0.075f));
        ringPaint.setAlpha(255);
        canvas.drawCircle(cx, cy, radius * 0.72f, ringPaint);

        // Glowing center core
        corePaint.setColor(Color.rgb(165, 243, 252));
        corePaint.setAlpha(240);
        canvas.drawCircle(cx, cy, radius * 0.28f, corePaint);
    }

    private void drawMinimalStyle(Canvas canvas, float cx, float cy, float radius) {
        fillPaint.setColor(Color.WHITE);
        fillPaint.setAlpha(115);
        canvas.drawCircle(cx, cy, radius * 0.78f, fillPaint);

        float strokeW = Math.max(1.5f, radius * 0.08f);
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStrokeWidth(strokeW);
        strokePaint.setAlpha(220);
        canvas.drawCircle(cx, cy, radius * 0.78f - strokeW * 0.5f, strokePaint);

        corePaint.setColor(Color.WHITE);
        corePaint.setAlpha(245);
        canvas.drawCircle(cx, cy, radius * 0.26f, corePaint);
    }

    private void drawEmojiStyle(Canvas canvas, float cx, float cy, float radius) {
        fillPaint.setColor(Color.rgb(24, 28, 36));
        fillPaint.setAlpha(165);
        canvas.drawCircle(cx, cy, radius, fillPaint);

        float strokeW = Math.max(1.2f, radius * 0.05f);
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStrokeWidth(strokeW);
        strokePaint.setAlpha(120);
        canvas.drawCircle(cx, cy, radius - strokeW * 0.5f, strokePaint);

        textPaint.setTextSize(radius * 1.15f);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = cy - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(emoji, cx, textY, textPaint);
    }
}
