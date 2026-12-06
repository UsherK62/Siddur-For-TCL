package com.pureflip.siddur;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                || "android.intent.action.QUICKBOOT_POWERON".equals(intent.getAction())) {
            Reminders.scheduleAll(context);
            return;
        }
        if (!Reminders.ACTION.equals(intent.getAction())) {
            return;
        }
        String kind = intent.getStringExtra(Reminders.EXTRA_KIND);
        String text = intent.getStringExtra(Reminders.EXTRA_TEXT);
        if (text == null) {
            text = "";
        }
        Reminders.show(context, kind == null ? "zman" : kind, text,
                intent.getStringExtra(Reminders.EXTRA_DOC),
                intent.getStringExtra(Reminders.EXTRA_SECTION));
        Reminders.scheduleAll(context);
    }
}
