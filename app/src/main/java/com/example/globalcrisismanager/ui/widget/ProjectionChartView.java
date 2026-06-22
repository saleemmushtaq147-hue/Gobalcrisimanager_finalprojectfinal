package com.example.globalcrisismanager.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.example.globalcrisismanager.R;

/**
 * ProjectionChartView  ──  Native canvas line chart.
 *
 * Draws a 10-year trend for two series:
 *   • CO₂ output (red line)
 *   • Global resilience / support (blue line)
 *
 * Each series is a smooth cubic bezier through its data points.
 * A gradient fill is drawn under each line.
 *
 * Call {@link #setCurrentState(int, int, int)} to feed live data,
 * then call {@link #invalidate()} to redraw.
 * Call {@link #setMode(Mode)} to switch which dataset is highlighted.
 */
public class ProjectionChartView extends View {

    public enum Mode { ENVIRONMENT, ECONOMY, STABILITY, RESOURCES }

    // ── State ──────────────────────────────────────────────────────────────────
    private int co2Ppm        = 400;
    private int economyIndex  = 65;
    private int resilienceScore = 60;
    private Mode mode         = Mode.ENVIRONMENT;

    // ── Paint ──────────────────────────────────────────────────────────────────
    private final Paint linePaintRed  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaintBlue = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaintRed  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaintBlue = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint      = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path redPath  = new Path();
    private final Path bluePath = new Path();
    private final Path redFill  = new Path();
    private final Path blueFill = new Path();

    // ── Synthetic data generation ──────────────────────────────────────────────
    // 11 points = year 0 (now) through year 10
    private final float[] redSeries  = new float[11];
    private final float[] blueSeries = new float[11];

    public ProjectionChartView(Context context) {
        super(context); init();
    }
    public ProjectionChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs); init();
    }
    public ProjectionChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr); init();
    }

    private void init() {
        int red    = getContext().getColor(R.color.error);
        int blue   = getContext().getColor(R.color.primary);
        int grid   = getContext().getColor(R.color.outline_variant);
        int label  = getContext().getColor(R.color.on_surface_variant);

        linePaintRed.setColor(red);
        linePaintRed.setStyle(Paint.Style.STROKE);
        linePaintRed.setStrokeWidth(3f);
        linePaintRed.setStrokeCap(Paint.Cap.ROUND);
        linePaintRed.setStrokeJoin(Paint.Join.ROUND);

        linePaintBlue.setColor(blue);
        linePaintBlue.setStyle(Paint.Style.STROKE);
        linePaintBlue.setStrokeWidth(3f);
        linePaintBlue.setStrokeCap(Paint.Cap.ROUND);
        linePaintBlue.setStrokeJoin(Paint.Join.ROUND);

        fillPaintRed.setStyle(Paint.Style.FILL);
        fillPaintBlue.setStyle(Paint.Style.FILL);

        gridPaint.setColor(grid);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f);
        gridPaint.setPathEffect(new DashPathEffect(new float[]{8, 8}, 0));

        labelPaint.setColor(label);
        labelPaint.setTextSize(28f);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        dotPaint.setStyle(Paint.Style.FILL);
    }

    // ── Public API ─────────────────────────────────────────────────────────────

    public void setCurrentState(int co2Ppm, int economyIndex, int resilienceScore) {
        this.co2Ppm         = co2Ppm;
        this.economyIndex   = economyIndex;
        this.resilienceScore= resilienceScore;
        buildSeries();
    }

    public void setMode(Mode mode) {
        this.mode = mode;
        buildSeries();
    }

    // ── Series Generation ──────────────────────────────────────────────────────

    /**
     * Generates plausible 10-year projections from current game state.
     *
     * redSeries  = CO₂ normalised 0-100 (higher = worse)
     * blueSeries = support/resilience 0-100 (higher = better)
     *
     * Both series trend based on current game indicator health.
     */
    private void buildSeries() {
        // Normalise CO2: 350 = 0%, 500 = 100%
        float co2Norm = Math.max(0, Math.min(100, (co2Ppm - 350f) / 1.5f));

        // Year 0 anchor values
        redSeries[0]  = co2Norm;
        blueSeries[0] = resilienceScore;

        // Slope: CO2 worsens unless ecology is strong
        float co2Slope  = (100f - economyIndex) / 300f;   // roughly +0.1–0.3 /yr
        float blueSlope = (resilienceScore - 50f) / 200f; // converges toward 50

        for (int i = 1; i <= 10; i++) {
            redSeries[i]  = clamp(redSeries[i-1]  + co2Slope  * 8f + noise(2f));
            blueSeries[i] = clamp(blueSeries[i-1] + blueSlope * 4f + noise(3f));
        }
    }

    private float noise(float amplitude) {
        return (float)(Math.random() * amplitude * 2 - amplitude);
    }

    // ── Drawing ────────────────────────────────────────────────────────────────

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float w = getWidth();
        float h = getHeight();
        float padL = 8f, padR = 8f, padT = 12f, padB = 20f;

        float chartW = w - padL - padR;
        float chartH = h - padT - padB;

        buildSeries(); // refresh projections each draw

        // ── Grid lines ──────────────────────────────────────────────────────────
        for (int level = 0; level <= 4; level++) {
            float y = padT + chartH * (1f - level / 4f);
            canvas.drawLine(padL, y, w - padR, y, gridPaint);
        }

        // ── Compute screen coordinates ──────────────────────────────────────────
        float[] rx = new float[11], ry = new float[11];
        float[] bx = new float[11], by = new float[11];

        for (int i = 0; i <= 10; i++) {
            rx[i] = padL + (i / 10f) * chartW;
            ry[i] = padT + chartH * (1f - redSeries[i]  / 100f);
            bx[i] = padL + (i / 10f) * chartW;
            by[i] = padT + chartH * (1f - blueSeries[i] / 100f);
        }

        // ── Rebuild gradient fills (height-dependent) ───────────────────────────
        int redColor  = getContext().getColor(R.color.error);
        int blueColor = getContext().getColor(R.color.primary);

        fillPaintRed.setShader(new LinearGradient(
                0, padT, 0, padT + chartH,
                withAlpha(redColor, 0.25f), withAlpha(redColor, 0f),
                Shader.TileMode.CLAMP));

        fillPaintBlue.setShader(new LinearGradient(
                0, padT, 0, padT + chartH,
                withAlpha(blueColor, 0.20f), withAlpha(blueColor, 0f),
                Shader.TileMode.CLAMP));

        // ── Build bezier paths ──────────────────────────────────────────────────
        buildBezier(redPath,  rx, ry);
        buildBezier(bluePath, bx, by);

        buildFill(redFill,  rx, ry,  padT + chartH);
        buildFill(blueFill, bx, by,  padT + chartH);

        // ── Draw fills ──────────────────────────────────────────────────────────
        canvas.drawPath(redFill,  fillPaintRed);
        canvas.drawPath(blueFill, fillPaintBlue);

        // ── Draw lines ──────────────────────────────────────────────────────────
        canvas.drawPath(redPath,  linePaintRed);
        canvas.drawPath(bluePath, linePaintBlue);

        // ── Endpoint dots ───────────────────────────────────────────────────────
        dotPaint.setColor(redColor);
        canvas.drawCircle(rx[10], ry[10], 5f, dotPaint);
        dotPaint.setColor(blueColor);
        canvas.drawCircle(bx[10], by[10], 5f, dotPaint);

        // ── Year labels at x-axis ───────────────────────────────────────────────
        for (int i = 0; i <= 10; i += 5) {
            float x = padL + (i / 10f) * chartW;
            canvas.drawText("'" + String.format("%02d", (24 + i) % 100),
                    x, h - 2f, labelPaint);
        }
    }

    // ── Path Helpers ───────────────────────────────────────────────────────────

    /** Smooth cubic bezier through all points */
    private void buildBezier(Path path, float[] xs, float[] ys) {
        path.reset();
        if (xs.length < 2) return;
        path.moveTo(xs[0], ys[0]);
        for (int i = 0; i < xs.length - 1; i++) {
            float cp1x = (xs[i] + xs[i+1]) / 2f;
            float cp2x = (xs[i] + xs[i+1]) / 2f;
            path.cubicTo(cp1x, ys[i], cp2x, ys[i+1], xs[i+1], ys[i+1]);
        }
    }

    /** Filled area under the bezier curve */
    private void buildFill(Path fill, float[] xs, float[] ys, float baseline) {
        fill.reset();
        if (xs.length < 2) return;
        fill.moveTo(xs[0], baseline);
        fill.lineTo(xs[0], ys[0]);
        for (int i = 0; i < xs.length - 1; i++) {
            float cp1x = (xs[i] + xs[i+1]) / 2f;
            float cp2x = (xs[i] + xs[i+1]) / 2f;
            fill.cubicTo(cp1x, ys[i], cp2x, ys[i+1], xs[i+1], ys[i+1]);
        }
        fill.lineTo(xs[xs.length - 1], baseline);
        fill.close();
    }

    private int withAlpha(int color, float alpha) {
        int a = (int)(alpha * 255);
        return (color & 0x00FFFFFF) | (a << 24);
    }

    private float clamp(float v) { return Math.max(0f, Math.min(100f, v)); }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY
                ? MeasureSpec.getSize(heightSpec)
                : (int)(w * 0.45f);  // aspect ratio ~2.2:1
        setMeasuredDimension(w, h);
    }
}
