package com.pureflip.siddur;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Boot, app update, clock and time zone changes all lose or shift the alarms: plan them again. */
public class ReminderSystemReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        switch (intent.getAction()) {
            case Intent.ACTION_BOOT_COMPLETED:
            case "android.intent.action.QUICKBOOT_POWERON":
            case Intent.ACTION_MY_PACKAGE_REPLACED:
            case Intent.ACTION_TIME_CHANGED:
            case Intent.ACTION_TIMEZONE_CHANGED:
                Reminders.scheduleAll(context);
                break;
            default:
                break;
        }
    }
}
