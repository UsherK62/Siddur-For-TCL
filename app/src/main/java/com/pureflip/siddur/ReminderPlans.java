package com.pureflip.siddur;

import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Decides the next occurrence of each reminder. Unlike {@link ReminderTimes#nextOmerTzeis}, an
 * occurrence whose fire time has just passed is still returned (to fire in a few seconds) as long as
 * it is still relevant, so turning a reminder on late, or booting after an alarm was missed, does not
 * lose tonight's Omer. Each occurrence is notified once: its key goes in {@code fired}.
 */
final class ReminderPlans {
    /** Delay before a catch-up reminder fires. */
    static final long CATCH_UP_MS = 3000L;

    private ReminderPlans() {}

    /** First candidate (chronological) that is not yet fired and not stale. Late ones fire in a few seconds. */
    static ReminderDue choose(List<ReminderDue> candidates, Instant now, Set<String> fired) {
        long n = now.toEpochMilli();
        for (ReminderDue c : candidates) {
            if (fired.contains(c.key) || c.untilMs <= n) {
                continue;
            }
            return c.fireMs <= n ? c.firingAt(n + CATCH_UP_MS) : c;
        }
        return null;
    }

    /** Middle of the night: halfway between shkiah and the next sunrise. */
    static Instant nightEnd(Luach luach, LocalDate civil, Instant tzeisFallback) {
        Instant set = ReminderTimes.sunset(luach, civil);
        Instant rise = luach.zmanimFor(civil.plusDays(1)).getSunrise();
        if (set == null || rise == null) {
            return tzeisFallback == null ? null : tzeisFallback.plusSeconds(6 * 3600L);
        }
        return Instant.ofEpochMilli((set.toEpochMilli() + rise.toEpochMilli()) / 2);
    }

    static ReminderDue shema(Luach luach, int leadMin, Instant now, ZoneId zone, Set<String> fired) {
        LocalDate d = now.atZone(zone).toLocalDate();
        List<ReminderDue> c = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Instant zman = ReminderTimes.sofZmanShma(luach, d.plusDays(i));
            if (zman != null) {
                c.add(new ReminderDue(Reminders.KIND_SHEMA, null, "shema:" + d.plusDays(i),
                        zman.minusSeconds(leadMin * 60L).toEpochMilli(), zman.toEpochMilli(),
                        zman.minusSeconds(60).toEpochMilli(), 0, false, 0, 0, 0));
            }
        }
        return choose(c, now, fired);
    }

    static ReminderDue mincha(Luach luach, int leadMin, Instant now, ZoneId zone, Set<String> fired) {
        LocalDate d = now.atZone(zone).toLocalDate();
        List<ReminderDue> c = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Instant zman = ReminderTimes.sunset(luach, d.plusDays(i));
            if (zman != null) {
                c.add(new ReminderDue(Reminders.KIND_MINCHA, null, "mincha:" + d.plusDays(i),
                        zman.minusSeconds(leadMin * 60L).toEpochMilli(), zman.toEpochMilli(),
                        zman.minusSeconds(60).toEpochMilli(), 0, false, 0, 0, 0));
            }
        }
        return choose(c, now, fired);
    }

    /**
     * Tonight's count (from tzeis, relevant until the middle of the night) or the next Omer night.
     * Skips a night whose count was already opened ({@code openedHeDay}).
     */
    static ReminderDue omer(Luach luach, Instant now, ZoneId zone, String openedHeDay, int afterMin,
            Set<String> fired) {
        if (afterMin < 0) {
            afterMin = 0;
        }
        LocalDate d = now.atZone(zone).toLocalDate();
        List<ReminderDue> c = new ArrayList<>();
        for (int i = -1; i < 3; i++) {
            LocalDate day = d.plusDays(i);
            Instant tz = ReminderTimes.tzeis(luach, day);
            if (tz == null) {
                continue;
            }
            JewishCalendar night = luach.hebrewOn(tz);
            int count = night.getDayOfOmer();
            if (count <= 0) {
                continue;
            }
            String he = ReminderTimes.heKey(night);
            if (he.equals(openedHeDay)) {
                continue;
            }
            Instant end = nightEnd(luach, day, tz);
            c.add(new ReminderDue(Reminders.KIND_OMER, null, "omer:" + he,
                    tz.plusSeconds(afterMin * 60L).toEpochMilli(), tz.toEpochMilli(),
                    end == null ? tz.plusSeconds(6 * 3600L).toEpochMilli() : end.toEpochMilli(),
                    count, false, 0, 0, 0));
        }
        return choose(c, now, fired);
    }

    /** The last night of the Levana window, from tzeis until the window's sof zman. Not for Ari. */
    static ReminderDue levana(Luach luach, String nusach, Instant now, ZoneId zone, int afterMin,
            Set<String> fired) {
        if (!Names.hasLavana(nusach)) {
            return null;
        }
        if (afterMin < 0) {
            afterMin = 0;
        }
        LocalDate d = now.atZone(zone).toLocalDate();
        List<ReminderDue> c = new ArrayList<>();
        for (int i = -1; i < 32; i++) {
            Instant tz = ReminderTimes.tzeis(luach, d.plusDays(i));
            if (tz == null || !ReminderTimes.isLastLevanaNight(luach, nusach, tz, zone)) {
                continue;
            }
            JewishCalendar night = luach.hebrewOn(tz);
            Instant end = night.getSofZmanKidushLevanaBetweenMoldos();
            if (end == null) {
                continue;
            }
            ReminderDue due = new ReminderDue(Reminders.KIND_LEVANA, null,
                    "levana:" + ReminderTimes.heKey(night), tz.plusSeconds(afterMin * 60L).toEpochMilli(),
                    end.toEpochMilli(), end.toEpochMilli(), 0, true, 0, 0, 0);
            if (fired.contains(due.key) || due.untilMs <= now.toEpochMilli()) {
                continue;
            }
            c.add(due);
            break;
        }
        return choose(c, now, fired);
    }

    /** Evening before (shkiah) and/or morning of (alos) this yahrzeit's next observance. */
    static List<ReminderDue> yahrzeit(Luach luach, Yahrzeit y, boolean eve, boolean day, Instant now,
            Set<String> fired) {
        List<ReminderDue> out = new ArrayList<>();
        List<ReminderDue> eves = new ArrayList<>();
        List<ReminderDue> days = new ArrayList<>();
        int year = luach.hebrewToday().getJewishYear();
        for (int yoff = 0; yoff <= 1; yoff++) {
            JewishCalendar obs = YahrzeitDates.observedDate(year + yoff, y.month, y.day, y.year);
            String he = ReminderTimes.heKey(obs);
            LocalDate civil = obs.getLocalDate();
            if (eve) {
                Instant shkiah = ReminderTimes.sunset(luach, civil.minusDays(1));
                if (shkiah != null) {
                    Instant end = nightEnd(luach, civil.minusDays(1), shkiah);
                    eves.add(new ReminderDue(Reminders.KIND_YAHRZEIT_EVE, y.id, "yze:" + y.id + ":" + he,
                            shkiah.toEpochMilli(), shkiah.toEpochMilli(), end.toEpochMilli(), 0, false,
                            obs.getJewishDayOfMonth(), obs.getJewishMonth(), obs.getJewishYear()));
                }
            }
            if (day) {
                Instant alos = ReminderTimes.alos(luach, civil);
                Instant set = ReminderTimes.sunset(luach, civil);
                if (alos != null && set != null) {
                    days.add(new ReminderDue(Reminders.KIND_YAHRZEIT_DAY, y.id, "yzd:" + y.id + ":" + he,
                            alos.toEpochMilli(), alos.toEpochMilli(), set.toEpochMilli(), 0, false,
                            obs.getJewishDayOfMonth(), obs.getJewishMonth(), obs.getJewishYear()));
                }
            }
        }
        ReminderDue e = choose(eves, now, fired);
        ReminderDue m = choose(days, now, fired);
        if (e != null) {
            out.add(e);
        }
        if (m != null) {
            out.add(m);
        }
        return out;
    }
}
