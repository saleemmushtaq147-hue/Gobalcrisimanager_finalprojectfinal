package com.example.globalcrisismanager.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import androidx.annotation.Nullable;

import com.example.globalcrisismanager.R;

/**
 * CircularGaugeView  ──  Native replacement for the SVG circular progress rings.
 *
 * Draws a track arc + a filled progress arc + a centered text label.
 * Animates from 0 → target on first set, then from old → new on updates.
 *
 * Usage (XML):
 *   <com.example.globalcrisismanager.ui.widget.CircularGaugeView
 *       android:id="@+id/gauge_economy"
 *       android:layout_width="72dp"
 *       android:layout_height="72dp" />
 *
 * Usage (Java):
 *   gauge.setProgress(65, Color.parseColor("#0058bc"));
 *   gauge.setProgressWithLabel(78, primaryColor, "78%", "Stable");
 */
public class CircularGaugeView extends View {

    // ── Drawing state ─────────────────────────────────────────────────────────
    private float animatedProgress = 0f;  // 0–100, drives the sweep angle
    private int   targetProgress   = 0;
    private int   arcColor;
    private String centerLabel     = "";
    private String subLabel        = "";

    // ── Paint objects (created once, reused every draw) ───────────────────────
    private final Paint trackPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF oval = new RectF();

    private static final float STROKE_FRACTION = 0.12f;  // stroke = 12% of view width
    private static final float START_ANGLE     = -90f;   // 12 o'clock

    public CircularGaugeView(Context context) {
        super(context);
        init();
    }

    public CircularGaugeView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CircularGaugeView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        arcColor = getContext().getColor(R.color.primary);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(getContext().getColor(R.color.surface_container_highest));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setColor(arcColor);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(getContext().getColor(R.color.on_background));
        textPaint.setFakeBoldText(true);

        subPaint.setTextAlign(Paint.Align.CENTER);
        subPaint.setColor(getContext().getColor(R.color.on_surface_variant));
    }

    // ── Public API ────────────────────────────────────────────────────────────

    /** Set progress (0–100) and arc color, animating from current value. */
    public void setProgress(int progress, int color) {
        setProgressWithLabel(progress, color,
                progress + "%", "");
    }

    /** Set progress with a custom center label and optional sub-label (e.g. "Stable"). */
    public void setProgressWithLabel(int progress, int color,
                                     String label, String sub) {
        this.targetProgress = clamp(progress);
        this.arcColor       = color;
        this.centerLabel    = label != null ? label : progress + "%";
        this.subLabel       = sub  != null ? sub  : "";

        arcPaint.setColor(arcColor);

        // Animate from current → target
        ValueAnimator anim = ValueAnimator.ofFloat(animatedProgress, targetProgress);
        anim.setDuration(700);
        anim.setInterpolator(new AccelerateDecelerateInterpolator());
        anim.addUpdateListener(a -> {
            animatedProgress = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
    }

    // ── Drawing ───────────────────────────────────────────────────────────────

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float w = getWidth();
        float h = getHeight();
        float stroke = w * STROKE_FRACTION;

        trackPaint.setStrokeWidth(stroke);
        arcPaint.setStrokeWidth(stroke);

        float inset = stroke / 2f;
        oval.set(inset, inset, w - inset, h - inset);

        // 1. Track (background ring)
        canvas.drawArc(oval, 0, 360, false, trackPaint);

        // 2. Progress arc
        float sweep = (animatedProgress / 100f) * 360f;
        canvas.drawArc(oval, START_ANGLE, sweep, false, arcPaint);

        // 3. Center percentage text
        float cx = w / 2f;
        float cy = h / 2f;

        if (subLabel.isEmpty()) {
            // Single label: vertically centred
            textPaint.setTextSize(w * 0.22f);
            float textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f;
            canvas.drawText(centerLabel, cx, textY, textPaint);
        } else {
            // Two labels: percentage above, sub-label below
            textPaint.setTextSize(w * 0.20f);
            subPaint.setTextSize(w * 0.12f);
            float gap = w * 0.04f;
            float topY = cy - gap / 2f
                    - (textPaint.descent() + textPaint.ascent());
            float botY = cy + gap / 2f - subPaint.ascent();
            canvas.drawText(centerLabel, cx, topY, textPaint);
            canvas.drawText(subLabel,    cx, botY, subPaint);
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // Stay square
        int size = Math.min(
                MeasureSpec.getSize(widthMeasureSpec),
                MeasureSpec.getSize(heightMeasureSpec));
        setMeasuredDimension(size, size);
    }

    private static int clamp(int v) { return Math.max(0, Math.min(100, v)); }
}
