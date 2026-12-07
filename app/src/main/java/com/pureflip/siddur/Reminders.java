package com.pureflip.siddur;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.TaskStackBuilder;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Reminder alarms and notifications.
 *
 * <ul>
 *   <li>One alarm per reminder type (and per yahrzeit), planned by {@link ReminderPlans}.</li>
 *   <li>The alarm carries ids and numbers only; the wording is built when it fires ({@link ReminderText}).</li>
 *   <li>One notification per reminder type, replaced rather than stacked; each yahrzeit has its own.</li>
 *   <li>The alarm chain renews itself after every fire, and after boot, app update, a time or time zone
 *       change, and any change to the settings that feed it (see {@link #ensureScheduled}).</li>
 * </ul>
 */
final class Reminders {
    /** The channel every reminder used before 0.2.6. Removed; see {@link #ensureChannels}. */
    static final String LEGACY_CHANNEL = "siddur_zman";
    static final String ACTION = "com.pureflip.siddur.REMIND";
    static final String ACTION_SNOOZE = "com.pureflip.siddur.REMIND_SNOOZE";
    static final String KIND_SHEMA = "shema";
    static final String KIND_MINCHA = "mincha";
    static final String KIND_OMER = "omer";
    static final String KIND_LEVANA = "levana";
    static final String KIND_YAHRZEIT_EVE = "yahrzeit_eve";
    static final String KIND_YAHRZEIT_DAY = "yahrzeit_day";
    static final long SNOOZE_MS = 10L * 60 * 1000;
    /** App accent (forest green), used to tint the small icon in the shade. */
    static final int ACCENT = 0xFF0A5A35;
    private static final int SNOOZE_ALARM_OFFSET = 3_000_000;
    private static final int YAHRZEIT_BASE = 1000;

    private Reminders() {}

    // ---------------------------------------------------------------- ids and channels

    static String channelId(String kind) {
        switch (kind) {
            case KIND_SHEMA: return "remind_shema";
            case KIND_MINCHA: return "remind_mincha";
            case KIND_OMER: return "remind_omer";
            case KIND_LEVANA: return "remind_levana";
            default: return "remind_yahrzeit";
        }
    }

    /** Time-critical zmanim get a heads-up; the rest are an ordinary sound. */
    static int importance(String kind) {
        boolean urgent = KIND_SHEMA.equals(kind) || KIND_MINCHA.equals(kind);
        return urgent ? NotificationManager.IMPORTANCE_HIGH : NotificationManager.IMPORTANCE_DEFAULT;
    }

    /** Alarm request code and notification id. Fixed per type; per yahrzeit and eve/day for yahrzeits. */
    static int notifId(String kind, String yid) {
        switch (kind) {
            case KIND_SHEMA: return 1;
            case KIND_MINCHA: return 2;
            case KIND_OMER: return 3;
            case KIND_LEVANA: return 4;
            default:
                int h = Math.floorMod(yid == null ? 0 : yid.hashCode(), 200000);
                return YAHRZEIT_BASE + h * 2 + (KIND_YAHRZEIT_DAY.equals(kind) ? 1 : 0);
        }
    }

    private static final String[] KINDS = {KIND_SHEMA, KIND_MINCHA, KIND_OMER, KIND_LEVANA, KIND_YAHRZEIT_EVE};

    /** Creates the five channels, or renames them if the language changed. Removes the old single channel. */
    static void ensureChannels(Context ctx, String lang) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        nm.deleteNotificationChannel(LEGACY_CHANNEL);
        for (String kind : KINDS) {
            NotificationChannel ch = new NotificationChannel(channelId(kind),
                    ReminderText.channelName(lang, kind), importance(kind));
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
    }

    // ---------------------------------------------------------------- scheduling

    /** Reschedules only if a setting that feeds the plan changed, the day changed, or an alarm is gone. */
    static void ensureScheduled(Context ctx) {
        Prefs prefs = new Prefs(ctx);
        Luach luach = Luach.current(prefs);
        if (signature(prefs, luach).equals(prefs.remSignature()) && alarmsPresent(ctx, prefs)) {
            return;
        }
        scheduleAll(ctx);
    }

    private static String signature(Prefs prefs, Luach luach) {
        return prefs.lang() + "|" + prefs.city() + "|" + prefs.israel() + "|" + prefs.nusach() + "|"
                + prefs.remindShema() + prefs.shemaLeadMin() + "|" + prefs.remindMincha() + prefs.minchaLeadMin()
                + "|" + prefs.remindOmer() + prefs.omerAfterMin() + "|" + prefs.remindLevana() + prefs.levanaAfterMin()
                + "|" + prefs.yahrzeitEve() + prefs.yahrzeitDay() + "|" + prefs.yahrzeitsRaw().hashCode()
                + "|" + prefs.omerOpenedDay() + "|" + luach.now.toLocalDate();
    }

    private static boolean alarmsPresent(Context ctx, Prefs prefs) {
        for (int code : codes(prefs.remAlarmCodes())) {
            if (alarmIntent(ctx, code, null, true) == null) {
                return false;
            }
        }
        return true;
    }

    static void scheduleAll(Context ctx) {
        Prefs prefs = new Prefs(ctx);
        Luach luach = Luach.current(prefs);
        Instant now = luach.now.toInstant();
        ZoneId zone = luach.now.getZone();
        ensureChannels(ctx, prefs.lang());
        clearLegacy(ctx, prefs);
        Set<String> fired = prefs.firedKeys();
        List<ReminderDue> plan = new ArrayList<>();
        if (prefs.remindShema()) {
            add(plan, ReminderPlans.shema(luach, prefs.shemaLeadMin(), now, zone, fired));
        }
        if (prefs.remindMincha()) {
            add(plan, ReminderPlans.mincha(luach, prefs.minchaLeadMin(), now, zone, fired));
        }
        if (prefs.remindOmer()) {
            add(plan, ReminderPlans.omer(luach, now, zone, prefs.omerOpenedDay(), prefs.omerAfterMin(), fired));
        }
        if (prefs.remindLevana()) {
            add(plan, ReminderPlans.levana(luach, prefs.nusach(), now, zone, prefs.levanaAfterMin(), fired));
        }
        if (prefs.yahrzeitEve() || prefs.yahrzeitDay()) {
            for (Yahrzeit y : Yahrzeit.load(prefs)) {
                plan.addAll(ReminderPlans.yahrzeit(luach, y, prefs.yahrzeitEve(), prefs.yahrzeitDay(), now, fired));
            }
        }
        // Cancel every alarm we scheduled last time that is not in the new plan (deleted yahrzeit, reminder off).
        Set<Integer> keep = new HashSet<>();
        for (ReminderDue d : plan) {
            keep.add(notifId(d.kind, d.yid));
        }
        for (int code : codes(prefs.remAlarmCodes())) {
            if (!keep.contains(code)) {
                cancelAlarm(ctx, code);
            }
        }
        StringBuilder csv = new StringBuilder();
        for (ReminderDue d : plan) {
            setAlarm(ctx, notifId(d.kind, d.yid), d, false, d.fireMs);
            csv.append(csv.length() == 0 ? "" : ",").append(notifId(d.kind, d.yid));
        }
        prefs.remAlarmCodes(csv.toString());
        prefs.remSignature(signature(prefs, luach));
    }

    private static void add(List<ReminderDue> plan, ReminderDue d) {
        if (d != null) {
            plan.add(d);
        }
    }

    private static int[] codes(String csv) {
        if (csv == null || csv.isEmpty()) {
            return new int[0];
        }
        String[] p = csv.split(",");
        int[] out = new int[p.length];
        int n = 0;
        for (String s : p) {
            try {
                out[n++] = Integer.parseInt(s.trim());
            } catch (NumberFormatException e) {
                // skip
            }
        }
        return java.util.Arrays.copyOf(out, n);
    }

    /** Before 0.2.6 alarms used index-based codes 100.. and notifications used kind.hashCode(). Clear them once. */
    private static void clearLegacy(Context ctx, Prefs prefs) {
        if (prefs.remLegacyCleared()) {
            return;
        }
        for (int code = 100; code < 160; code++) {
            cancelAlarm(ctx, code);
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            for (String kind : new String[] {KIND_SHEMA, KIND_MINCHA, KIND_OMER, KIND_LEVANA, KIND_YAHRZEIT_EVE,
                KIND_YAHRZEIT_DAY}) {
                nm.cancel(kind.hashCode());
            }
        }
        prefs.remLegacyCleared(true);
    }

    /** Now, on the same clock the planner uses (tests move it). */
    static long nowMs(Context ctx) {
        return Luach.current(new Prefs(ctx)).now.toInstant().toEpochMilli();
    }

    private static int piFlags() {
        return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    }

    /** The alarm's PendingIntent: created/updated when {@code due} is given, looked up (or null) otherwise. */
    private static PendingIntent alarmIntent(Context ctx, int code, ReminderDue due, boolean lookupOnly) {
        Intent i = new Intent(ctx, ReminderReceiver.class).setAction(ACTION);
        if (due != null) {
            due.put(i);
        }
        int flags = piFlags() | (lookupOnly ? PendingIntent.FLAG_NO_CREATE : PendingIntent.FLAG_UPDATE_CURRENT);
        return PendingIntent.getBroadcast(ctx, code, i, flags);
    }

    static void setAlarm(Context ctx, int code, ReminderDue due, boolean snoozed, long atMs) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        Intent i = new Intent(ctx, ReminderReceiver.class).setAction(ACTION);
        due.put(i);
        if (snoozed) {
            i.putExtra("snoozed", true);
        }
        PendingIntent pi = PendingIntent.getBroadcast(ctx, code, i, piFlags() | PendingIntent.FLAG_UPDATE_CURRENT);
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, atMs, pi);
            }
        } catch (Exception e) {
            am.set(AlarmManager.RTC_WAKEUP, atMs, pi);
        }
    }

    static void cancelAlarm(Context ctx, int code) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        PendingIntent pi = alarmIntent(ctx, code, null, true);
        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    // ---------------------------------------------------------------- firing

    /**
     * An alarm went off (or a snooze ran out). Shows the notification unless the reminder was turned off,
     * its yahrzeit deleted, tonight's Omer already counted, or it is stale; then plans the next one.
     */
    static void onAlarm(Context ctx, ReminderDue due, boolean snoozed) {
        Prefs prefs = new Prefs(ctx);
        long nowMs = nowMs(ctx);
        if (!snoozed) {
            prefs.markFired(due.key, nowMs);
        }
        Yahrzeit y = due.isYahrzeit() ? Yahrzeit.find(Yahrzeit.load(prefs), due.yid) : null;
        boolean stale = nowMs > due.untilMs;
        boolean counted = KIND_OMER.equals(due.kind) && due.key.equals("omer:" + prefs.omerOpenedDay());
        if (enabled(prefs, due) && !stale && !counted && (!due.isYahrzeit() || y != null)) {
            show(ctx, due, prefs, y);
        }
        if (!snoozed) {
            scheduleAll(ctx);
        }
    }

    static boolean enabled(Prefs prefs, ReminderDue due) {
        switch (due.kind) {
            case KIND_SHEMA: return prefs.remindShema();
            case KIND_MINCHA: return prefs.remindMincha();
            case KIND_OMER: return prefs.remindOmer();
            case KIND_LEVANA: return prefs.remindLevana();
            case KIND_YAHRZEIT_EVE: return prefs.yahrzeitEve();
            default: return prefs.yahrzeitDay();
        }
    }

    /** Snooze: drop the notification and ring again in ten minutes, if that is still before the zman ends. */
    static void snooze(Context ctx, ReminderDue due) {
        int id = notifId(due.kind, due.yid);
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(id);
        }
        long at = nowMs(ctx) + SNOOZE_MS;
        if (at < due.untilMs) {
            setAlarm(ctx, id + SNOOZE_ALARM_OFFSET, due, true, at);
        }
    }

    /** The user opened tonight's Omer count: its notification is no longer needed. */
    static void omerCounted(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(notifId(KIND_OMER, null));
        }
        cancelAlarm(ctx, notifId(KIND_OMER, null) + SNOOZE_ALARM_OFFSET);
        ensureScheduled(ctx);
    }

    // ---------------------------------------------------------------- notification

    static void show(Context ctx, ReminderDue due, Prefs prefs, Yahrzeit y) {
        ensureChannels(ctx, prefs.lang());
        Notification n = build(ctx, due, prefs, y, nowMs(ctx));
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(notifId(due.kind, due.yid), n);
        }
    }

    static Notification build(Context ctx, ReminderDue due, Prefs prefs, Yahrzeit y, long nowMs) {
        return builder(ctx, due, prefs, y, nowMs).build();
    }

    static Notification.Builder builder(Context ctx, ReminderDue due, Prefs prefs, Yahrzeit y, long nowMs) {
        String lang = prefs.lang();
        Luach luach = Luach.current(prefs);
        ReminderText.Words w = ReminderText.words(lang, due, y,
                android.text.format.DateFormat.is24HourFormat(ctx), luach.now.getZone(), luach.city.name(lang));
        int id = notifId(due.kind, due.yid);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, channelId(due.kind)) : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_stat_siddur)
                .setColor(ACCENT)
                .setContentTitle(w.title)
                .setContentText(w.text)
                .setStyle(new Notification.BigTextStyle().bigText(w.big))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(contentIntent(ctx, due, id));
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(importance(due.kind) == NotificationManager.IMPORTANCE_HIGH
                    ? Notification.PRIORITY_HIGH : Notification.PRIORITY_DEFAULT);
        } else {
            // A reminder nobody opened vanishes by itself when it is no longer true.
            b.setTimeoutAfter(Math.max(60_000L, due.untilMs - nowMs));
        }
        if (snoozeOffered(due, nowMs)) {
            Intent s = new Intent(ctx, ReminderReceiver.class).setAction(ACTION_SNOOZE);
            due.put(s);
            PendingIntent pi = PendingIntent.getBroadcast(ctx, id, s, piFlags() | PendingIntent.FLAG_UPDATE_CURRENT);
            b.addAction(0, ReminderText.snoozeLabel(lang), pi);
        }
        return b;
    }

    /** Snooze only where it is useful: not for yahrzeits, and not if ten minutes later it would be stale. */
    static boolean snoozeOffered(ReminderDue due, long nowMs) {
        return !due.isYahrzeit() && nowMs + SNOOZE_MS < due.untilMs - 60_000L;
    }

    // ---------------------------------------------------------------- where a tap goes

    /**
     * The screens a tap opens, bottom first, so Back walks out through the app instead of leaving it:
     * Shema opens Shacharis, Mincha opens Mincha, the Omer opens Maariv at Sefiras HaOmer, Levana opens
     * Maariv at Kiddush Levana, and a yahrzeit opens that yahrzeit's page.
     */
    static Intent[] stackFor(Context ctx, ReminderDue due) {
        Intent home = new Intent(ctx, HomeActivity.class);
        switch (due.kind) {
            case KIND_SHEMA:
                return new Intent[] {home, reader(ctx, "shacharis", null, -1)};
            case KIND_MINCHA:
                return new Intent[] {home, reader(ctx, "mincha", null, -1)};
            case KIND_OMER:
                return new Intent[] {home, reader(ctx, "maariv", "omer", Names.OMER)};
            case KIND_LEVANA:
                return new Intent[] {home, reader(ctx, "maariv", "levana", Names.LEVANA)};
            default:
                return new Intent[] {home, new Intent(ctx, YahrzeitListActivity.class),
                    new Intent(ctx, YahrzeitDetailActivity.class).putExtra("id", due.yid)};
        }
    }

    private static Intent reader(Context ctx, String doc, String section, int homeIndex) {
        Intent i = new Intent(ctx, ReaderActivity.class).putExtra("doc", doc);
        if (section != null) {
            i.putExtra("section", section);
            i.putExtra("he", Names.HOME_HE[homeIndex]);
            i.putExtra("en", Names.HOME_EN[homeIndex]);
        }
        return i;
    }

    private static PendingIntent contentIntent(Context ctx, ReminderDue due, int id) {
        TaskStackBuilder tsb = TaskStackBuilder.create(ctx);
        for (Intent i : stackFor(ctx, due)) {
            tsb.addNextIntent(i);
        }
        return tsb.getPendingIntent(id, piFlags() | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
