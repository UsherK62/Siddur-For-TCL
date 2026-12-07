package com.pureflip.siddur;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Our own alarms and the Snooze button. Not exported: nothing outside the app can post a reminder. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        ReminderDue due = ReminderDue.from(intent);
        if (due == null) {
            // An alarm left by an older version: it carries no occurrence, so plan afresh.
            if (Reminders.ACTION.equals(intent.getAction())) {
                Reminders.scheduleAll(context);
            }
            return;
        }
        if (Reminders.ACTION.equals(intent.getAction())) {
            Reminders.onAlarm(context, due, intent.getBooleanExtra("snoozed", false));
        } else if (Reminders.ACTION_SNOOZE.equals(intent.getAction())) {
            Reminders.snooze(context, due);
        }
    }
}
