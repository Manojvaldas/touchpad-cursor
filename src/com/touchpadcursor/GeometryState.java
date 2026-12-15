package com.touchpadcursor;

/**
 * Pure-Java screen & touchpad geometry state, 4-panel split-hole calculator,
 * coordinate conversions, and safe scroll segment geometry.
 */
public final class GeometryState {

    /** Minimum edge inset in dp to avoid triggering system gesture navigation (~24 dp + buffer). */
    public static final float SYSTEM_GESTURE_GUARD_DP = 28f;

    /**
     * Half-size of the physical hole carved around the cursor by the 4 overlay panels.
     * 4 dp (~12 px at 3x density -> 24x24 px / ~1.3 mm square): plenty of margin for
     * dispatchGesture hit-testing, tiny enough (~0.02% of screen) that user taps stay on panels.
     */
    public static final float HOLE_HALF_SIZE_DP = 4.0f;
    public static final int HOLE_MIN_HALF_SIZE_PX = 8;

    /** Scroll duration scaling: ~2.2 ms per pixel, clamped to [140, 650] ms. */
    public static final float SCROLL_MS_PER_PX = 2.2f;
    public static final long SCROLL_MIN_DURATION_MS = 140L;
    public static final long SCROLL_MAX_DURATION_MS = 650L;

    public static final class PanelRect {
        public final int x;
        public final int y;
        public final int width;
        public final int height;

        public PanelRect(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = Math.max(0, width);
            this.height = Math.max(0, height);
        }

        public boolean isEmpty() {
            return width <= 0 || height <= 0;
        }

        public boolean contains(float screenX, float screenY) {
            return !isEmpty()
                    && screenX >= x && screenX < (x + width)
                    && screenY >= y && screenY < (y + height);
        }
    }

    public static final class SplitLayout {
        public final PanelRect top;
        public final PanelRect bottom;
        public final PanelRect left;
        public final PanelRect right;
        public final int holeLeft;
        public final int holeTop;
        public final int holeRight;
        public final int holeBottom;
        public final float targetX;
        public final float targetY;

        public SplitLayout(
                PanelRect top,
                PanelRect bottom,
                PanelRect left,
                PanelRect right,
                int holeLeft,
                int holeTop,
                int holeRight,
                int holeBottom,
                float targetX,
                float targetY) {
            this.top = top;
            this.bottom = bottom;
            this.left = left;
            this.right = right;
            this.holeLeft = holeLeft;
            this.holeTop = holeTop;
            this.holeRight = holeRight;
            this.holeBottom = holeBottom;
            this.targetX = targetX;
            this.targetY = targetY;
        }

        /**
         * Returns true if (x, y) is guaranteed NOT to be covered by any of the 4 panels
         * (either inside the physical hole with safety margin, or outside the pad area).
         */
        public boolean isClearForInjection(float x, float y, int safetyMarginPx) {
            if (top.contains(x, y) || bottom.contains(x, y)
                    || left.contains(x, y) || right.contains(x, y)) {
                return false;
            }
            // Check 4 neighbors within safetyMarginPx to avoid sub-pixel edge hits
            if (safetyMarginPx <= 0) {
                return true;
            }
            float m = safetyMarginPx;
            return !coversAny(x - m, y) && !coversAny(x + m, y)
                    && !coversAny(x, y - m) && !coversAny(x, y + m);
        }

        private boolean coversAny(float x, float y) {
            return top.contains(x, y) || bottom.contains(x, y)
                    || left.contains(x, y) || right.contains(x, y);
        }
    }

    public static final class ScrollSegment {
        public final float startX;
        public final float startY;
        public final float endX;
        public final float endY;
        public final long durationMs;

        public ScrollSegment(float startX, float startY, float endX, float endY, long durationMs) {
            this.startX = startX;
            this.startY = startY;
            this.endX = endX;
            this.endY = endY;
            this.durationMs = durationMs;
        }
    }

    private int screenWidth = 1080;
    private int screenHeight = 1920;
    private float density = 3.0f;
    private int marginDp = TouchpadPrefs.DEFAULT_MARGIN_DP;

    private int marginPx;
    private int padX;
    private int padY;
    private int padWidth;
    private int padHeight;

    private float cursorScreenX = 540f;
    private float cursorScreenY = 960f;
    private boolean cursorInitialized = false;

    public GeometryState() {
        recompute();
    }

    public void updateMetrics(int realWidth, int realHeight, float density, int marginDp) {
        if (realWidth > 0) {
            this.screenWidth = realWidth;
        }
        if (realHeight > 0) {
            this.screenHeight = realHeight;
        }
        if (density > 0f) {
            this.density = density;
        }
        this.marginDp = Math.max(TouchpadPrefs.MIN_MARGIN_DP,
                Math.min(TouchpadPrefs.MAX_MARGIN_DP, marginDp));
        recompute();
        if (!cursorInitialized) {
            cursorScreenX = screenWidth * 0.5f;
            cursorScreenY = screenHeight * 0.5f;
            cursorInitialized = true;
        } else {
            clampCursor();
        }
    }

    public void updateMarginDp(int marginDp) {
        this.marginDp = Math.max(TouchpadPrefs.MIN_MARGIN_DP,
                Math.min(TouchpadPrefs.MAX_MARGIN_DP, marginDp));
        recompute();
    }

    private void recompute() {
        int rawMargin = Math.round(marginDp * density);
        int maxAllowed = Math.max(0, (Math.min(screenWidth, screenHeight) / 2) - 4);
        marginPx = Math.max(0, Math.min(rawMargin, maxAllowed));
        padX = marginPx;
        padY = marginPx;
        padWidth = Math.max(1, screenWidth - 2 * marginPx);
        padHeight = Math.max(1, screenHeight - 2 * marginPx);
    }

    public float dpToPx(float dp) {
        return dp * density;
    }

    public int getHoleHalfSizePx() {
        return Math.max(HOLE_MIN_HALF_SIZE_PX, Math.round(HOLE_HALF_SIZE_DP * density));
    }

    public int getScreenWidth() {
        return screenWidth;
    }

    public int getScreenHeight() {
        return screenHeight;
    }

    public float getDensity() {
        return density;
    }

    public int getMarginDp() {
        return marginDp;
    }

    public int getMarginPx() {
        return marginPx;
    }

    public int getPadX() {
        return padX;
    }

    public int getPadY() {
        return padY;
    }

    public int getPadWidth() {
        return padWidth;
    }

    public int getPadHeight() {
        return padHeight;
    }

    public float getCursorScreenX() {
        return cursorScreenX;
    }

    public float getCursorScreenY() {
        return cursorScreenY;
    }

    public void setCursorScreen(float x, float y) {
        cursorScreenX = x;
        cursorScreenY = y;
        cursorInitialized = true;
        clampCursor();
    }

    public void moveCursorBy(float dx, float dy) {
        cursorScreenX += dx;
        cursorScreenY += dy;
        cursorInitialized = true;
        clampCursor();
    }

    public void clampCursor() {
        float maxX = Math.max(0f, screenWidth - 1f);
        float maxY = Math.max(0f, screenHeight - 1f);
        cursorScreenX = clamp(cursorScreenX, 0f, maxX);
        cursorScreenY = clamp(cursorScreenY, 0f, maxY);
    }

    /** Convert window-local coordinates to absolute screen coordinates. */
    public float localToScreenX(float localX, int windowOriginX) {
        return windowOriginX + localX;
    }

    public float localToScreenY(float localY, int windowOriginY) {
        return windowOriginY + localY;
    }

    /** Convert absolute screen coordinates to window-local coordinates. */
    public float screenToWindowLocalX(float screenX, int windowOriginX) {
        return screenX - windowOriginX;
    }

    public float screenToWindowLocalY(float screenY, int windowOriginY) {
        return screenY - windowOriginY;
    }

    /**
     * Partitions the inner touchpad rectangle [padX..padRight, padY..padBottom] into
     * 4 disjoint panels (TOP, BOTTOM, LEFT, RIGHT) leaving a physical hole around
     * (holeCenterX, holeCenterY) so dispatchGesture passes straight through to the app below.
     */
    public SplitLayout computeSplitLayout(float holeCenterX, float holeCenterY) {
        int pLeft = padX;
        int pTop = padY;
        int pRight = padX + padWidth;
        int pBottom = padY + padHeight;

        int half = getHoleHalfSizePx();
        int rawLeft = Math.round(holeCenterX) - half;
        int rawRight = Math.round(holeCenterX) + half;
        int rawTop = Math.round(holeCenterY) - half;
        int rawBottom = Math.round(holeCenterY) + half;

        // If hole does not overlap the pad rectangle at all, cover the full pad with TOP panel
        if (rawRight <= pLeft || rawLeft >= pRight || rawBottom <= pTop || rawTop >= pBottom) {
            return new SplitLayout(
                    new PanelRect(pLeft, pTop, padWidth, padHeight),
                    new PanelRect(0, 0, 0, 0),
                    new PanelRect(0, 0, 0, 0),
                    new PanelRect(0, 0, 0, 0),
                    0, 0, 0, 0,
                    holeCenterX, holeCenterY);
        }

        int hLeft = Math.max(pLeft, Math.min(pRight, rawLeft));
        int hRight = Math.max(hLeft, Math.min(pRight, rawRight));
        int hTop = Math.max(pTop, Math.min(pBottom, rawTop));
        int hBottom = Math.max(hTop, Math.min(pBottom, rawBottom));

        PanelRect top = new PanelRect(pLeft, pTop, pRight - pLeft, hTop - pTop);
        PanelRect bottom = new PanelRect(pLeft, hBottom, pRight - pLeft, pBottom - hBottom);
        PanelRect left = new PanelRect(pLeft, hTop, hLeft - pLeft, hBottom - hTop);
        PanelRect right = new PanelRect(hRight, hTop, pRight - hRight, hBottom - hTop);

        return new SplitLayout(
                top, bottom, left, right,
                hLeft, hTop, hRight, hBottom,
                holeCenterX, holeCenterY);
    }

    /**
     * Computes a safe vertical/horizontal scroll segment anchored near the cursor
     * (clamped away from system gesture margins) that preserves exact travel distance
     * with proportional duration (2.2 ms/px, 140..650 ms).
     */
    public ScrollSegment computeScrollSegment(
            float anchorScreenX, float anchorScreenY, float deltaX, float deltaY) {
        float safeInset = Math.max(marginPx, dpToPx(SYSTEM_GESTURE_GUARD_DP));
        float maxInsetX = Math.max(0f, (screenWidth * 0.5f) - 2f);
        float maxInsetY = Math.max(0f, (screenHeight * 0.5f) - 2f);
        float insetX = Math.min(safeInset, maxInsetX);
        float insetY = Math.min(safeInset, maxInsetY);

        float safeLeft = insetX;
        float safeRight = Math.max(safeLeft, screenWidth - insetX);
        float safeTop = insetY;
        float safeBottom = Math.max(safeTop, screenHeight - insetY);

        float maxSpanX = Math.max(1f, safeRight - safeLeft);
        float maxSpanY = Math.max(1f, safeBottom - safeTop);

        float clampedDx = clamp(deltaX, -maxSpanX, maxSpanX);
        float clampedDy = clamp(deltaY, -maxSpanY, maxSpanY);

        float startX = clamp(anchorScreenX, safeLeft, safeRight);
        float endX = startX + clampedDx;
        if (endX < safeLeft) {
            float shift = safeLeft - endX;
            startX = Math.min(safeRight, startX + shift);
            endX = startX + clampedDx;
        } else if (endX > safeRight) {
            float shift = endX - safeRight;
            startX = Math.max(safeLeft, startX - shift);
            endX = startX + clampedDx;
        }

        float startY = clamp(anchorScreenY, safeTop, safeBottom);
        float endY = startY + clampedDy;
        if (endY < safeTop) {
            float shift = safeTop - endY;
            startY = Math.min(safeBottom, startY + shift);
            endY = startY + clampedDy;
        } else if (endY > safeBottom) {
            float shift = endY - safeBottom;
            startY = Math.max(safeTop, startY - shift);
            endY = startY + clampedDy;
        }

        startX = clamp(startX, safeLeft, safeRight);
        endX = clamp(endX, safeLeft, safeRight);
        startY = clamp(startY, safeTop, safeBottom);
        endY = clamp(endY, safeTop, safeBottom);

        float dist = (float) Math.hypot(endX - startX, endY - startY);
        long durationMs = computeScrollDurationMs(dist);
        return new ScrollSegment(startX, startY, endX, endY, durationMs);
    }

    public ScrollSegment computeVerticalScrollSegment(float anchorScreenX, float anchorScreenY, float deltaY) {
        return computeScrollSegment(anchorScreenX, anchorScreenY, 0f, deltaY);
    }

    public static long computeScrollDurationMs(float distancePx) {
        long raw = Math.round(Math.abs(distancePx) * SCROLL_MS_PER_PX);
        return Math.max(SCROLL_MIN_DURATION_MS, Math.min(SCROLL_MAX_DURATION_MS, raw));
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
