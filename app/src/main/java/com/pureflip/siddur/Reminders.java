package com.pureflip.siddur;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** Schedules exact-or-inexact-while-idle alarms and shows short Hebrew reminder notifications. */
final class Reminders {
    static final String CHANNEL = "siddur_zman";
    static final String ACTION = "com.pureflip.siddur.REMIND";
    static final String EXTRA_KIND = "kind";
    static final String EXTRA_TEXT = "text";
    static final String EXTRA_DOC = "doc";
    static final String EXTRA_SECTION = "section";
    static final String KIND_SHEMA = "shema";
    static final String KIND_MINCHA = "mincha";
    static final String KIND_OMER = "omer";
    static final String KIND_LEVANA = "levana";
    static final String KIND_YAHRZEIT_EVE = "yahrzeit_eve";
    static final String KIND_YAHRZEIT_DAY = "yahrzeit_day";

    private Reminders() {}

    static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        NotificationChannel ch = new NotificationChannel(CHANNEL, "תזכורות", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("");
        nm.createNotificationChannel(ch);
    }

    static void scheduleAll(Context ctx) {
        Prefs prefs = new Prefs(ctx);
        Luach luach = Luach.current(prefs);
        Instant now = luach.now.toInstant();
        ZoneId zone = luach.now.getZone();
        cancel(ctx, 1);
        cancel(ctx, 2);
        cancel(ctx, 3);
        cancel(ctx, 4);
        if (prefs.remindShema()) {
            set(ctx, 1, KIND_SHEMA, "זמן קריאת שמע", "shacharis", null,
                    ReminderTimes.nextShema(luach, prefs.shemaLeadMin(), now, zone));
        }
        if (prefs.remindMincha()) {
            set(ctx, 2, KIND_MINCHA, "זמן מנחה", "mincha", null,
                    ReminderTimes.nextMincha(luach, prefs.minchaLeadMin(), now, zone));
        }
        if (prefs.remindOmer()) {
            set(ctx, 3, KIND_OMER, "ספירת העומר", "maariv", "omer",
                    ReminderTimes.nextOmerTzeis(luach, now, zone, prefs.omerOpenedDay(), prefs.omerAfterMin()));
        }
        if (prefs.remindLevana()) {
            set(ctx, 4, KIND_LEVANA, "ברכת הלבנה", "maariv", "levana",
                    ReminderTimes.lastLevanaNight(luach, prefs.nusach(), now, zone, prefs.levanaAfterMin()));
        }
        scheduleYahrzeits(ctx, prefs, luach, now, zone);
    }

    private static void scheduleYahrzeits(Context ctx, Prefs prefs, Luach luach, Instant now, ZoneId zone) {
        List<Yahrzeit> list = Yahrzeit.load(prefs);
        JewishCalendar today = luach.hebrewToday();
        int year = today.getJewishYear();
        for (int i = 0; i < list.size(); i++) {
            Yahrzeit y = list.get(i);
            int idEve = 100 + i * 2;
            int idDay = 101 + i * 2;
            cancel(ctx, idEve);
            cancel(ctx, idDay);
            Instant eve = null;
            Instant morning = null;
            if (!prefs.yahrzeitEve() && !prefs.yahrzeitDay()) {
                continue;
            }
            for (int yoff = 0; yoff <= 1 && (eve == null || morning == null); yoff++) {
                JewishCalendar obs = YahrzeitDates.observedDate(year + yoff, y.month, y.day, y.year);
                // Evening before: shkiah of the civil day that ends as this Hebrew date begins.
                // Morning of the day: alos on the civil morning of that Hebrew date.
                LocalDate civilObs = obs.getLocalDate();
                Instant al = ReminderTimes.alos(luach, civilObs);
                Instant shkiahBefore = ReminderTimes.sunset(luach, civilObs.minusDays(1));
                if (prefs.yahrzeitEve() && eve == null && shkiahBefore != null && !shkiahBefore.isBefore(now)) {
                    eve = shkiahBefore;
                }
                if (prefs.yahrzeitDay() && morning == null && al != null && !al.isBefore(now)) {
                    morning = al;
                }
            }
            String text = y.notifyText();
            if (prefs.yahrzeitEve()) {
                set(ctx, idEve, KIND_YAHRZEIT_EVE, text, null, null, eve);
            }
            if (prefs.yahrzeitDay()) {
                set(ctx, idDay, KIND_YAHRZEIT_DAY, text, null, null, morning);
            }
        }
    }

    static void set(Context ctx, int id, String kind, String text, String doc, String section, Instant when) {
        if (when == null) {
            return;
        }
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        Intent i = new Intent(ctx, ReminderReceiver.class).setAction(ACTION);
        i.putExtra(EXTRA_KIND, kind);
        i.putExtra(EXTRA_TEXT, text);
        if (doc != null) {
            i.putExtra(EXTRA_DOC, doc);
        }
        if (section != null) {
            i.putExtra(EXTRA_SECTION, section);
        }
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getBroadcast(ctx, id, i, flags);
        long at = when.toEpochMilli();
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (Exception e) {
            am.set(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    static void cancel(Context ctx, int id) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        Intent i = new Intent(ctx, ReminderReceiver.class).setAction(ACTION);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getBroadcast(ctx, id, i, flags);
        am.cancel(pi);
    }

    static void show(Context ctx, String kind, String text, String doc, String section) {
        ensureChannel(ctx);
        Intent open = new Intent(ctx, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (doc != null) {
            open = new Intent(ctx, ReaderActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            open.putExtra("doc", doc);
            if (section != null) {
                open.putExtra("section", section);
            }
        }
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getActivity(ctx, kind.hashCode(), open, flags);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(ctx, CHANNEL);
        } else {
            b = new Notification.Builder(ctx);
        }
        b.setContentTitle(text)
                .setContentText("")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setAutoCancel(true)
                .setContentIntent(pi);
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(kind.hashCode(), b.build());
        }
    }
}
