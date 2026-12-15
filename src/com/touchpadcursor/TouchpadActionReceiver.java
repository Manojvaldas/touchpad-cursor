package com.touchpadcursor;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Handles persistent notification actions: Pause/Resume, Open Settings, and Exit.
 */
public final class TouchpadActionReceiver extends BroadcastReceiver {

    public static final String ACTION_TOGGLE_PAUSE = "com.touchpadcursor.ACTION_TOGGLE_PAUSE";
    public static final String ACTION_OPEN_SETTINGS = "com.touchpadcursor.ACTION_OPEN_SETTINGS";
    public static final String ACTION_EXIT = "com.touchpadcursor.ACTION_EXIT";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || intent.getAction() == null) {
            return;
        }
        String action = intent.getAction();
        TouchpadAccessibilityService service = TouchpadAccessibilityService.getInstance();

        if (ACTION_TOGGLE_PAUSE.equals(action)) {
            if (service != null) {
                service.onNotificationTogglePause();
            }
        } else if (ACTION_OPEN_SETTINGS.equals(action)) {
            if (service != null) {
                service.onNotificationOpenSettings();
            } else {
                Intent settingsIntent = new Intent(context, SettingsActivity.class);
                settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                context.startActivity(settingsIntent);
            }
        } else if (ACTION_EXIT.equals(action)) {
            if (service != null) {
                service.onNotificationExit();
            } else {
                new TouchpadPrefs(context).setEnabled(false);
                new TouchpadNotificationHelper(context).cancel();
            }
        }
    }
}
