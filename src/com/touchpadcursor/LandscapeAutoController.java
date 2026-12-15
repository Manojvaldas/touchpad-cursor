package com.touchpadcursor;

/**
 * Pure-Java controller for the "Auto-activate in landscape" behavior.
 *
 * Rules:
 * - If the touchpad was ALREADY enabled manually in portrait, rotating to landscape and back to
 *   portrait MUST keep the touchpad enabled (do NOT turn off what the user turned on in portrait).
 * - If the touchpad was disabled in portrait and auto-landscape is enabled, rotating to landscape
 *   activates it (recording enabledByAutoLandscape = true), and rotating back to portrait
 *   automatically deactivates it.
 * - Any manual toggle (Settings switch, notification Exit, or 3-finger deactivate) clears
 *   enabledByAutoLandscape and takes precedence until the next orientation change.
 */
public final class LandscapeAutoController {

    public static final int ORIENTATION_PORTRAIT = 1;
    public static final int ORIENTATION_LANDSCAPE = 2;

    public enum Decision {
        NO_CHANGE,
        ENABLE,
        DISABLE
    }

    private int lastOrientation = 0;
    private boolean manualOverrideActive = false;
    private boolean enabledByAutoLandscape = false;

    public void initialize(int initialOrientation) {
        this.lastOrientation = initialOrientation;
        this.manualOverrideActive = false;
        this.enabledByAutoLandscape = false;
    }

    public void onManualToggle(boolean enabled) {
        this.manualOverrideActive = true;
        this.enabledByAutoLandscape = false;
    }

    public void onAutoLandscapePrefChanged(boolean autoLandscapeEnabled) {
        if (!autoLandscapeEnabled) {
            this.enabledByAutoLandscape = false;
        }
    }

    public boolean isEnabledByAutoLandscape() {
        return enabledByAutoLandscape;
    }

    public Decision onOrientationEvaluated(
            int currentOrientation,
            boolean autoLandscapeEnabled,
            boolean currentlyEnabled) {

        if (currentOrientation == lastOrientation) {
            return Decision.NO_CHANGE;
        }

        lastOrientation = currentOrientation;
        manualOverrideActive = false;

        if (!autoLandscapeEnabled) {
            enabledByAutoLandscape = false;
            return Decision.NO_CHANGE;
        }

        if (currentOrientation == ORIENTATION_LANDSCAPE) {
            if (!currentlyEnabled) {
                enabledByAutoLandscape = true;
                return Decision.ENABLE;
            }
            // Already enabled manually in portrait -> keep enabledByAutoLandscape = false so
            // returning to portrait preserves the user's portrait touchpad state!
            enabledByAutoLandscape = false;
            return Decision.NO_CHANGE;
        }

        if (currentOrientation == ORIENTATION_PORTRAIT) {
            if (enabledByAutoLandscape && currentlyEnabled) {
                enabledByAutoLandscape = false;
                return Decision.DISABLE;
            }
            enabledByAutoLandscape = false;
            return Decision.NO_CHANGE;
        }

        return Decision.NO_CHANGE;
    }
}
