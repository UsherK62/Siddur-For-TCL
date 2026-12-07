package com.pureflip.siddur;

import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Notification wording. English UI is English and transliteration only. Hebrew UI is plain Hebrew,
 * all of it: no English words, no inline mixing. The only foreign text that can appear is a
 * yahrzeit's own name, which is wrapped so it cannot reorder the words around it.
 */
final class ReminderText {
    private static final String FSI = "\u2068";
    private static final String PDI = "\u2069";
    private static final String[] MONTHS_EN = {"", "Nisan", "Iyar", "Sivan", "Tammuz", "Av", "Elul", "Tishrei",
        "Cheshvan", "Kislev", "Teves", "Shevat", "Adar", "Adar Beis"};

    private ReminderText() {}

    /** Collapsed title, collapsed text, expanded text. */
    static final class Words {
        final String title;
        final String text;
        final String big;

        Words(String title, String text, String big) {
            this.title = title;
            this.text = text;
            this.big = big;
        }
    }

    static String time(long ms, ZoneId zone, boolean h24, boolean he) {
        DateTimeFormatter f = DateTimeFormatter.ofPattern(h24 || he ? "H:mm" : "h:mm a", Locale.US);
        return f.format(Instant.ofEpochMilli(ms).atZone(zone));
    }

    static String hebNum(int n) {
        HebrewDateFormatter f = new HebrewDateFormatter();
        f.setHebrewFormat(true);
        f.setUseGershGershayim(true);
        return f.formatHebrewNumber(n);
    }

    private static String monthEn(int month, int year) {
        if (month == 12 && year > 0 && com.kosherjava.zmanim.hebrewcalendar.JewishDate.isJewishLeapYear(year)) {
            return "Adar Aleph";
        }
        return month >= 1 && month < MONTHS_EN.length ? MONTHS_EN[month] : "";
    }

    /** "26 Kislev" in English UI, "כ״ו כסלו" in Hebrew UI. */
    static String date(String lang, ReminderDue d) {
        if (Str.rtl(lang)) {
            return hebNum(d.hd) + " " + YahrzeitListActivity.monthName(d.hm, d.hy);
        }
        return d.hd + " " + monthEn(d.hm, d.hy);
    }

    static String wrap(String s) {
        return FSI + s + PDI;
    }

    static String channelName(String lang, String kind) {
        switch (kind) {
            case Reminders.KIND_SHEMA: return Str.get(lang, "remindShema");
            case Reminders.KIND_MINCHA: return Str.get(lang, "remindMincha");
            case Reminders.KIND_OMER: return Str.get(lang, "remindOmer");
            case Reminders.KIND_LEVANA: return Str.get(lang, "remindLevana");
            default: return Str.get(lang, "yahrzeit");
        }
    }

    static String snoozeLabel(String lang) {
        return Str.rtl(lang) ? "דחה 10 דק׳" : "Snooze 10 min";
    }

    /** {@code y} is only needed for the yahrzeit kinds. */
    static Words words(String lang, ReminderDue d, Yahrzeit y, boolean h24, ZoneId zone, String city) {
        boolean he = Str.rtl(lang);
        String t = time(d.zmanMs, zone, h24, he);
        switch (d.kind) {
            case Reminders.KIND_SHEMA: {
                String text = he ? "סוף זמן: " + t : "Sof zman at " + t;
                return new Words(Str.get(lang, "remindShema"), text, text + "\n" + (he ? city : "GRA, " + city));
            }
            case Reminders.KIND_MINCHA: {
                String text = he ? "שקיעה: " + t : "Shkiah at " + t;
                return new Words(Str.get(lang, "remindMincha"), text, text + "\n" + city);
            }
            case Reminders.KIND_OMER: {
                String text = he ? "הלילה סופרים " + hebNum(d.count) : "Tonight's count: " + d.count;
                String tz = he ? "צאת הכוכבים: " + t : "Tzeis at " + t;
                return new Words(Str.get(lang, "remindOmer"), text, text + "\n" + tz + (he ? "\n" : ", ") + city);
            }
            case Reminders.KIND_LEVANA: {
                String text = he ? (d.last ? "לילה אחרון, סוף זמן " : "הלילה, סוף זמן ") + t
                        : (d.last ? "Last night, sof zman " : "Tonight, sof zman ") + t;
                return new Words(Str.get(lang, "remindLevana"), text, text + "\n" + city);
            }
            default: {
                boolean eve = Reminders.KIND_YAHRZEIT_EVE.equals(d.kind);
                String word = Str.get(lang, "yahrzeit");
                String title = he ? word + (eve ? " הלילה" : " היום") : word + (eve ? " tonight" : " today");
                // In English the name is isolated from the words around it; in Hebrew it is already in its own script.
                String name = y == null ? "" : he ? y.displayName() : wrap(y.displayName());
                String second = date(lang, d);
                if (y != null && y.relation != null && !y.relation.isEmpty()) {
                    second = second + ", " + Yahrzeit.relLabel(lang, y.relation);
                }
                return new Words(title, name, name + "\n" + second);
            }
        }
    }
}
