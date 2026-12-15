package com.touchpadcursor;

/**
 * Active input injection engine:
 * - MOUSE_BRIDGE: real-time SOURCE_MOUSE injection via local shell daemon (127.0.0.1),
 *   enabling true simultaneous 60/120 FPS drag and smooth continuous scroll!
 * - SPLIT_HOLE: AccessibilityService dispatchGesture through the 4-panel physical hole.
 */
public enum InjectionMode {
    MOUSE_BRIDGE,
    SPLIT_HOLE
}
