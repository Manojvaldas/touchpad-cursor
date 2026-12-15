package com.touchpadcursor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/**
 * Full-screen FLAG_NOT_TOUCHABLE overlay view rendering:
 * 1. Optional thin 1 dp translucent blue rounded border around the touchpad inner area
 * 2. White vector arrow cursor (~14 dp) with dark outline, tip at exact click point
 * 3. Four-way drag cross over a translucent halo when drag mode is active
 * 4. Subtle scroll indicator during fallback non-live gesture scroll
 * 5. Optional blue click confirmation ring animation
 */
public final class CursorOverlayView extends View {

    private static final long CLICK_RING_DURATION_MS = 220L;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clickRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scrollIndicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path arrowPath = new Path();
    private final Path dragCrossPath = new Path();
    private final RectF borderRect = new RectF();
    private final int[] windowLoc = new int[2];

    private float density = 3.0f;
    private float cursorScreenX = 0f;
    private float cursorScreenY = 0f;

    private boolean showBorder = true;
    private float padLeft = 0f;
    private float padTop = 0f;
    private float padRight = 0f;
    private float padBottom = 0f;

    private boolean dragging = false;

    private boolean scrollIndicatorActive = false;
    private float scrollAccumDx = 0f;
    private float scrollAccumDy = 0f;

    private boolean showClickRing = true;
    private boolean clickRingActive = false;
    private float clickRingScreenX = 0f;
    private float clickRingScreenY = 0f;
    private long clickRingStartMs = 0L;

    public CursorOverlayView(Context context) {
        super(context);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);

        density = context.getResources().getDisplayMetrics().density;
        initPaints();
        buildPaths();
    }

    public void updateDensity(float newDensity) {
        if (newDensity > 0f && Math.abs(newDensity - density) > 0.01f) {
            density = newDensity;
            initPaints();
            buildPaths();
            invalidate();
        }
    }

    private void initPaints() {
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Color.WHITE);

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(0xE6111111);
        strokePaint.setStrokeWidth(1.5f * density);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);

        haloFillPaint.setStyle(Paint.Style.FILL);
        haloFillPaint.setColor(0x442196F3);

        haloStrokePaint.setStyle(Paint.Style.STROKE);
        haloStrokePaint.setColor(0xAA2196F3);
        haloStrokePaint.setStrokeWidth(1.2f * density);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(0x882196F3);
        borderPaint.setStrokeWidth(1.0f * density);

        clickRingPaint.setStyle(Paint.Style.STROKE);
        clickRingPaint.setColor(0xCC2196F3);
        clickRingPaint.setStrokeWidth(2.0f * density);

        scrollIndicatorPaint.setStyle(Paint.Style.STROKE);
        scrollIndicatorPaint.setColor(0xBB2196F3);
        scrollIndicatorPaint.setStrokeWidth(2.0f * density);
        scrollIndicatorPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    private void buildPaths() {
        float d = density;

        arrowPath.reset();
        arrowPath.moveTo(0f, 0f);
        arrowPath.lineTo(0f, 14.0f * d);
        arrowPath.lineTo(3.5f * d, 10.6f * d);
        arrowPath.lineTo(6.0f * d, 15.2f * d);
        arrowPath.lineTo(7.9f * d, 14.2f * d);
        arrowPath.lineTo(5.4f * d, 9.6f * d);
        arrowPath.lineTo(10.0f * d, 9.4f * d);
        arrowPath.close();

        float arm = 10.5f * d;
        float headBase = 6.2f * d;
        float headHalfW = 3.2f * d;
        float shaftHalf = 1.25f * d;

        dragCrossPath.reset();
        dragCrossPath.moveTo(0f, -arm);
        dragCrossPath.lineTo(headHalfW, -headBase);
        dragCrossPath.lineTo(shaftHalf, -headBase);
        dragCrossPath.lineTo(shaftHalf, -shaftHalf);
        dragCrossPath.lineTo(headBase, -shaftHalf);
        dragCrossPath.lineTo(headBase, -headHalfW);
        dragCrossPath.lineTo(arm, 0f);
        dragCrossPath.lineTo(headBase, headHalfW);
        dragCrossPath.lineTo(headBase, shaftHalf);
        dragCrossPath.lineTo(shaftHalf, shaftHalf);
        dragCrossPath.lineTo(shaftHalf, headBase);
        dragCrossPath.lineTo(headHalfW, headBase);
        dragCrossPath.lineTo(0f, arm);
        dragCrossPath.lineTo(-headHalfW, headBase);
        dragCrossPath.lineTo(-shaftHalf, headBase);
        dragCrossPath.lineTo(-shaftHalf, shaftHalf);
        dragCrossPath.lineTo(-headBase, shaftHalf);
        dragCrossPath.lineTo(-headBase, headHalfW);
        dragCrossPath.lineTo(-arm, 0f);
        dragCrossPath.lineTo(-headBase, -headHalfW);
        dragCrossPath.lineTo(-headBase, -shaftHalf);
        dragCrossPath.lineTo(-shaftHalf, -shaftHalf);
        dragCrossPath.lineTo(-shaftHalf, -headBase);
        dragCrossPath.lineTo(-headHalfW, -headBase);
        dragCrossPath.close();
    }

    public void setPadBounds(int x, int y, int width, int height) {
        padLeft = x;
        padTop = y;
        padRight = x + width;
        padBottom = y + height;
        invalidate();
    }

    public void setShowBorder(boolean showBorder) {
        if (this.showBorder != showBorder) {
            this.showBorder = showBorder;
            invalidate();
        }
    }

    public void setCursorPosition(float screenX, float screenY) {
        this.cursorScreenX = screenX;
        this.cursorScreenY = screenY;
        invalidate();
    }

    public void setDragging(boolean dragging) {
        if (this.dragging != dragging) {
            this.dragging = dragging;
            invalidate();
        }
    }

    public void setScrollIndicator(boolean active, float accumDx, float accumDy) {
        this.scrollIndicatorActive = active;
        this.scrollAccumDx = accumDx;
        this.scrollAccumDy = accumDy;
        invalidate();
    }

    public void setShowClickRing(boolean showClickRing) {
        this.showClickRing = showClickRing;
        if (!showClickRing && clickRingActive) {
            clickRingActive = false;
            invalidate();
        }
    }

    public void triggerClickRing(float screenX, float screenY) {
        if (!showClickRing) {
            return;
        }
        clickRingScreenX = screenX;
        clickRingScreenY = screenY;
        clickRingStartMs = SystemClock.uptimeMillis();
        clickRingActive = true;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        getLocationOnScreen(windowLoc);
        float winX = windowLoc[0];
        float winY = windowLoc[1];

        // 1. Optional continuous 1 dp translucent blue rounded border
        if (showBorder && (padRight - padLeft) > 2f && (padBottom - padTop) > 2f) {
            float halfStroke = borderPaint.getStrokeWidth() * 0.5f;
            borderRect.set(
                    padLeft - winX + halfStroke,
                    padTop - winY + halfStroke,
                    padRight - winX - halfStroke,
                    padBottom - winY - halfStroke);
            float cornerRadius = 12.0f * density;
            canvas.drawRoundRect(borderRect, cornerRadius, cornerRadius, borderPaint);
        }

        // 2. Optional blue click confirmation ring
        if (clickRingActive && showClickRing) {
            long elapsed = SystemClock.uptimeMillis() - clickRingStartMs;
            if (elapsed < CLICK_RING_DURATION_MS) {
                float t = (float) elapsed / (float) CLICK_RING_DURATION_MS;
                float radius = (4.0f + 15.0f * t) * density;
                int alpha = Math.round(210f * (1f - t));
                clickRingPaint.setAlpha(Math.max(0, Math.min(255, alpha)));
                canvas.drawCircle(clickRingScreenX - winX, clickRingScreenY - winY, radius, clickRingPaint);
                postInvalidateOnAnimation();
            } else {
                clickRingActive = false;
            }
        }

        float localX = cursorScreenX - winX;
        float localY = cursorScreenY - winY;

        // 3. Subtle scroll indicator during fallback gesture scroll
        if (scrollIndicatorActive && !dragging) {
            float offsetX = localX + 14f * density;
            float clampedBar = Math.max(-24f * density, Math.min(24f * density, scrollAccumDy * 0.2f));
            if (Math.abs(clampedBar) >= 2f * density) {
                canvas.drawLine(offsetX, localY, offsetX, localY + clampedBar, scrollIndicatorPaint);
            } else {
                float clampedH = Math.max(-24f * density, Math.min(24f * density, scrollAccumDx * 0.2f));
                if (Math.abs(clampedH) >= 2f * density) {
                    canvas.drawLine(localX, localY + 18f * density,
                            localX + clampedH, localY + 18f * density, scrollIndicatorPaint);
                }
            }
        }

        // 4. Cursor icon (arrow OR 4-way cross over translucent halo when dragging)
        canvas.save();
        canvas.translate(localX, localY);
        if (dragging) {
            float haloRadius = 16.0f * density;
            canvas.drawCircle(0f, 0f, haloRadius, haloFillPaint);
            canvas.drawCircle(0f, 0f, haloRadius, haloStrokePaint);
            canvas.drawPath(dragCrossPath, strokePaint);
            canvas.drawPath(dragCrossPath, fillPaint);
        } else {
            canvas.drawPath(arrowPath, strokePaint);
            canvas.drawPath(arrowPath, fillPaint);
        }
        canvas.restore();
    }
}
