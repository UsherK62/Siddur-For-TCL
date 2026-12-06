package com.pureflip.siddur;

import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Next reminder instants from the app's existing KosherJava zmanim. */
final class ReminderTimes {
    private ReminderTimes() {}

    /** Sof zman krias Shema: the GRA opinion (the app does not yet show this zman on screen). */
    static Instant sofZmanShma(Luach luach, LocalDate civil) {
        return luach.zmanimFor(civil).getSofZmanShmaGRA();
    }

    static Instant sunset(Luach luach, LocalDate civil) {
        return luach.zmanimFor(civil).getSunset();
    }

    static Instant tzeis(Luach luach, LocalDate civil) {
        return luach.zmanimFor(civil).getTzaisGeonim8Point5Degrees();
    }

    static Instant alos(Luach luach, LocalDate civil) {
        return luach.zmanimFor(civil).getAlos72Minutes();
    }

    static Instant nextBefore(Instant zman, int leadMin, Instant now) {
        if (zman == null) {
            return null;
        }
        Instant at = zman.minusSeconds(leadMin * 60L);
        return !at.isAfter(now) ? null : at;
    }

    static Instant nextShema(Luach luach, int leadMin, Instant now, ZoneId zone) {
        LocalDate d = now.atZone(zone).toLocalDate();
        Instant today = nextBefore(sofZmanShma(luach, d), leadMin, now);
        if (today != null) {
            return today;
        }
        return nextBefore(sofZmanShma(luach, d.plusDays(1)), leadMin, now);
    }

    static Instant nextMincha(Luach luach, int leadMin, Instant now, ZoneId zone) {
        LocalDate d = now.atZone(zone).toLocalDate();
        Instant today = nextBefore(sunset(luach, d), leadMin, now);
        if (today != null) {
            return today;
        }
        return nextBefore(sunset(luach, d.plusDays(1)), leadMin, now);
    }

    /**
     * Tzeis on an Omer night. Null if not Omer, or if tonight's count was already opened
     * ({@code openedHeDay} matches the Hebrew date that begins at that tzeis).
     */
    static Instant nextOmerTzeis(Luach luach, Instant now, ZoneId zone, String openedHeDay) {
        return nextOmerTzeis(luach, now, zone, openedHeDay, 0);
    }

    /** {@code afterMin} minutes after tzeis (0 = at tzeis). */
    static Instant nextOmerTzeis(Luach luach, Instant now, ZoneId zone, String openedHeDay, int afterMin) {
        if (afterMin < 0) {
            afterMin = 0;
        }
        LocalDate d = now.atZone(zone).toLocalDate();
        for (int i = 0; i < 3; i++) {
            LocalDate day = d.plusDays(i);
            Instant tz = tzeis(luach, day);
            if (tz == null) {
                continue;
            }
            Instant at = tz.plusSeconds(afterMin * 60L);
            if (!at.isAfter(now)) {
                continue;
            }
            JewishCalendar atNight = luach.hebrewOn(tz);
            if (atNight.getDayOfOmer() <= 0) {
                continue;
            }
            String key = heKey(atNight);
            if (key.equals(openedHeDay)) {
                continue;
            }
            return at;
        }
        return null;
    }

    /** True if this tzeis begins the last night still inside the nusach's Levana window. */
    static boolean isLastLevanaNight(Luach luach, String nusach, Instant tzeisAt, ZoneId zone) {
        if (!Names.hasLavana(nusach) || tzeisAt == null || !luach.isLavanaAt(tzeisAt, nusach)) {
            return false;
        }
        Instant next = tzeis(luach, tzeisAt.atZone(zone).toLocalDate().plusDays(1));
        return next == null || !luach.isLavanaAt(next, nusach);
    }

    /** Next tzeis that begins the last night of the window. Not used for Ari. */
    static Instant lastLevanaNight(Luach luach, String nusach, Instant now, ZoneId zone) {
        return lastLevanaNight(luach, nusach, now, zone, 0);
    }

    /** Last-night reminder, {@code afterMin} minutes after tzeis (0 = at tzeis). */
    static Instant lastLevanaNight(Luach luach, String nusach, Instant now, ZoneId zone, int afterMin) {
        if (!Names.hasLavana(nusach)) {
            return null;
        }
        if (afterMin < 0) {
            afterMin = 0;
        }
        LocalDate d = now.atZone(zone).toLocalDate();
        Instant bestTz = null;
        for (int i = 0; i < 32; i++) {
            Instant tz = tzeis(luach, d.plusDays(i));
            if (tz == null) {
                continue;
            }
            Instant at = tz.plusSeconds(afterMin * 60L);
            if (!at.isAfter(now)) {
                continue;
            }
            if (isLastLevanaNight(luach, nusach, tz, zone)) {
                return at;
            }
            if (luach.isLavanaAt(tz, nusach)) {
                bestTz = tz;
            }
        }
        return bestTz == null ? null : bestTz.plusSeconds(afterMin * 60L);
    }

    /** Picker heading: names the zman. Long titles scroll (Line.always()); they do not clip. */
    static String pickerHeading(String lang, String kind) {
        boolean he = Str.rtl(lang);
        if ("shema".equals(kind)) {
            return he ? "לפני סוף זמן קריאת שמע" : "before sof zman krias Shema";
        }
        if ("mincha".equals(kind)) {
            return he ? "לפני השקיעה" : "before shkiah";
        }
        return he ? "אחר צאת הכוכבים" : "after tzeis";
    }

    /** Picker option: just the amount, or at-tzeis for a zero delay. */
    static String pickerAmount(String lang, int min, boolean after) {
        if (after && min <= 0) {
            return Str.rtl(lang) ? "בצאת הכוכבים" : "at tzeis";
        }
        return Str.rtl(lang) ? (min + " דק׳") : (min + " min");
    }

    /** One-line row subtitle that names the zman. Use with Line.always() if it is long. */
    static String rowLabel(String lang, String kind, int min) {
        boolean he = Str.rtl(lang);
        if ("shema".equals(kind)) {
            return he ? (min + " דק׳ לפני סוף זמן ק״ש") : (min + " min before sof zman Shema");
        }
        if ("mincha".equals(kind)) {
            return he ? (min + " דק׳ לפני השקיעה") : (min + " min before shkiah");
        }
        if (min <= 0) {
            return he ? "בצאת הכוכבים" : "at tzeis";
        }
        return he ? (min + " דק׳ אחר צאת הכוכבים") : (min + " min after tzeis");
    }

    static String heKey(JewishCalendar day) {
        return day.getJewishYear() + "-" + day.getJewishMonth() + "-" + day.getJewishDayOfMonth();
    }
}
