package com.assistiveball.touch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

public class AssistiveBallView extends View {
    private final Paint outerFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outerStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float idleAlpha = 0.65f;
    private boolean pressedState = false;

    public AssistiveBallView(Context context) {
        super(context);

        outerFillPaint.setStyle(Paint.Style.FILL);
        outerFillPaint.setColor(Color.rgb(28, 32, 40));

        outerStrokePaint.setStyle(Paint.Style.STROKE);
        outerStrokePaint.setColor(Color.WHITE);

        innerRingPaint.setStyle(Paint.Style.STROKE);
        innerRingPaint.setColor(Color.WHITE);

        innerCorePaint.setStyle(Paint.Style.FILL);
        innerCorePaint.setColor(Color.WHITE);

        setLayerType(LAYER_TYPE_NONE, null);
        applyAlpha();
    }

    public void setIdleOpacityPercent(int percent) {
        int clamped = Math.max(Prefs.MIN_OPACITY, Math.min(Prefs.MAX_OPACITY, percent));
        this.idleAlpha = clamped / 100f;
        applyAlpha();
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

        float strokeW = Math.max(1.5f, radius * 0.065f);
        outerStrokePaint.setStrokeWidth(strokeW);
        outerStrokePaint.setAlpha(155);

        innerRingPaint.setStrokeWidth(Math.max(1.5f, radius * 0.06f));
        innerRingPaint.setAlpha(215);

        // Translucent dark frosted base
        outerFillPaint.setAlpha(185);
        canvas.drawCircle(cx, cy, radius, outerFillPaint);

        // Subtle crisp outer rim
        canvas.drawCircle(cx, cy, radius - strokeW * 0.5f, outerStrokePaint);

        // ColorOS-inspired inner concentric ring + core
        canvas.drawCircle(cx, cy, radius * 0.54f, innerRingPaint);

        innerCorePaint.setAlpha(235);
        canvas.drawCircle(cx, cy, radius * 0.34f, innerCorePaint);
    }
}
