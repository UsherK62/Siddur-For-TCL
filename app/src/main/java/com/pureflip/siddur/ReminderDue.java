package com.pureflip.siddur;

import android.content.Intent;

/**
 * One reminder occurrence: what to show and when. It travels in the alarm intent as plain
 * numbers and ids only, never as text, so the notification is worded in whatever language the app
 * is in when it fires.
 */
final class ReminderDue {
    final String kind;
    /** Yahrzeit id for the two yahrzeit kinds, else null. */
    final String yid;
    /** Unique per occurrence, e.g. {@code omer:5786-8-27}. Used to notify each occurrence once. */
    final String key;
    final long fireMs;
    /** The zman the text names (sof zman, shkiah, tzeis, end of the Levana window), epoch ms. */
    final long zmanMs;
    /** After this the reminder is stale and must not be shown. */
    final long untilMs;
    /** Omer: tonight's count. */
    final int count;
    /** Levana: this is the last night of the window. */
    final boolean last;
    /** Yahrzeit: the Hebrew date being observed. */
    final int hd;
    final int hm;
    final int hy;

    ReminderDue(String kind, String yid, String key, long fireMs, long zmanMs, long untilMs,
            int count, boolean last, int hd, int hm, int hy) {
        this.kind = kind;
        this.yid = yid;
        this.key = key;
        this.fireMs = fireMs;
        this.zmanMs = zmanMs;
        this.untilMs = untilMs;
        this.count = count;
        this.last = last;
        this.hd = hd;
        this.hm = hm;
        this.hy = hy;
    }

    ReminderDue firingAt(long ms) {
        return new ReminderDue(kind, yid, key, ms, zmanMs, untilMs, count, last, hd, hm, hy);
    }

    boolean isYahrzeit() {
        return Reminders.KIND_YAHRZEIT_EVE.equals(kind) || Reminders.KIND_YAHRZEIT_DAY.equals(kind);
    }

    void put(Intent i) {
        i.putExtra("kind", kind);
        if (yid != null) {
            i.putExtra("yid", yid);
        }
        i.putExtra("key", key);
        i.putExtra("fire", fireMs);
        i.putExtra("zman", zmanMs);
        i.putExtra("until", untilMs);
        i.putExtra("count", count);
        i.putExtra("last", last);
        i.putExtra("hd", hd);
        i.putExtra("hm", hm);
        i.putExtra("hy", hy);
    }

    /** Null if the intent does not describe a reminder. */
    static ReminderDue from(Intent i) {
        if (i == null) {
            return null;
        }
        String kind = i.getStringExtra("kind");
        String key = i.getStringExtra("key");
        if (kind == null || key == null) {
            return null;
        }
        return new ReminderDue(kind, i.getStringExtra("yid"), key, i.getLongExtra("fire", 0L),
                i.getLongExtra("zman", 0L), i.getLongExtra("until", 0L), i.getIntExtra("count", 0),
                i.getBooleanExtra("last", false), i.getIntExtra("hd", 0), i.getIntExtra("hm", 0),
                i.getIntExtra("hy", 0));
    }
}
