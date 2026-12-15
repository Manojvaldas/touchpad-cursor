package com.touchpadcursor;

import android.content.Context;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;

/**
 * Lightweight transparent touch-capture panel used by SplitTouchpadOverlay.
 * Reads MotionEvent.getRawX/getRawY directly, filters out our own synthetic split-touch
 * pointer ID (15) as defense-in-depth, and forwards deviceId + downTime + coordinates to
 * SplitTouchpadOverlay's multi-panel touch merger.
 */
public final class TouchpadOverlayView extends View {

    public interface PanelTouchSink {
        void onPanelTouchEvent(
                int panelIndex,
                int deviceId,
                long downTimeMs,
                int actionMasked,
                int actionIndex,
                long eventTimeMs,
                int[] pointerIds,
                float[] screenXs,
                float[] screenYs,
                int pointerCount);
    }

    private static final int MAX_POINTERS = 10;

    private final int panelIndex;
    private final int[] pointerIds = new int[MAX_POINTERS];
    private final float[] screenXs = new float[MAX_POINTERS];
    private final float[] screenYs = new float[MAX_POINTERS];

    private PanelTouchSink touchSink;

    public TouchpadOverlayView(Context context, int panelIndex) {
        super(context);
        this.panelIndex = panelIndex;
        setWillNotDraw(true);
        setFocusable(false);
        setFocusableInTouchMode(false);
    }

    public void setTouchSink(PanelTouchSink sink) {
        this.touchSink = sink;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (touchSink == null || event == null) {
            return false;
        }
        int rawCount = Math.min(event.getPointerCount(), MAX_POINTERS);
        if (rawCount <= 0) {
            return true;
        }

        int actionMasked = event.getActionMasked();
        int rawActionIndex = event.getActionIndex();
        if (rawActionIndex >= 0 && rawActionIndex < rawCount
                && event.getPointerId(rawActionIndex) == MouseBridgeDaemon.SYNTHETIC_POINTER_ID) {
            // Never let our own synthetic split-touch pointer pollute the touchpad state
            return true;
        }

        int outCount = 0;
        int mappedActionIndex = 0;
        if (Build.VERSION.SDK_INT >= 29) {
            for (int i = 0; i < rawCount; i++) {
                int pid = event.getPointerId(i);
                if (pid == MouseBridgeDaemon.SYNTHETIC_POINTER_ID) {
                    continue;
                }
                if (i == rawActionIndex) {
                    mappedActionIndex = outCount;
                }
                pointerIds[outCount] = pid;
                screenXs[outCount] = event.getRawX(i);
                screenYs[outCount] = event.getRawY(i);
                outCount++;
            }
        } else {
            float rawOffsetX = event.getRawX() - event.getX(0);
            float rawOffsetY = event.getRawY() - event.getY(0);
            for (int i = 0; i < rawCount; i++) {
                int pid = event.getPointerId(i);
                if (pid == MouseBridgeDaemon.SYNTHETIC_POINTER_ID) {
                    continue;
                }
                if (i == rawActionIndex) {
                    mappedActionIndex = outCount;
                }
                pointerIds[outCount] = pid;
                screenXs[outCount] = event.getX(i) + rawOffsetX;
                screenYs[outCount] = event.getY(i) + rawOffsetY;
                outCount++;
            }
        }

        if (outCount <= 0 && actionMasked != MotionEvent.ACTION_CANCEL) {
            return true;
        }

        touchSink.onPanelTouchEvent(
                panelIndex,
                event.getDeviceId(),
                event.getDownTime(),
                actionMasked,
                mappedActionIndex,
                event.getEventTime(),
                pointerIds,
                screenXs,
                screenYs,
                outCount);
        return true;
    }
}
