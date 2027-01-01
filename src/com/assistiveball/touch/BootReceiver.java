package com.assistiveball.touch;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Android automatically rebinds enabled AccessibilityServices immediately on boot
 * (especially with directBootAware=true). This lightweight receiver ensures the app
 * process wakes cleanly on BOOT_COMPLETED / LOCKED_BOOT_COMPLETED / package update
 * without running any persistent background service or draining battery.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // Nothing heavy needed here: keeping this empty avoids spawning wake locks
        // or extra services while letting the OS rebind AssistiveBallService instantly.
    }
}
