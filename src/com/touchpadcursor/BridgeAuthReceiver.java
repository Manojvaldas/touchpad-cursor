package com.touchpadcursor;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Receives the per-session 256-bit authentication token directly from MouseBridgeDaemon (UID 2000).
 *
 * Protected in AndroidManifest.xml with android:permission="android.permission.DUMP", which is
 * held by shell (ADB) and system components, and NEVER granted to third-party untrusted apps.
 */
public final class BridgeAuthReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        if (!BridgeAuthUtil.ACTION_BRIDGE_TOKEN.equals(intent.getAction())) {
            return;
        }
        String token = intent.getStringExtra(BridgeAuthUtil.EXTRA_TOKEN);
        if (!BridgeAuthUtil.isValidTokenFormat(token)) {
            return;
        }
        new TouchpadPrefs(context).setBridgeAuthToken(token);
        setResultCode(Activity.RESULT_OK);
        TouchpadAccessibilityService.requestBridgeReconnect();
    }
}
