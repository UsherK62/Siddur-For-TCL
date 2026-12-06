package com.pureflip.siddur;

import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter;
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar;
import com.kosherjava.zmanim.hebrewcalendar.JewishDate;

/**
 * Maps a recorded yahrzeit (Hebrew day/month, optional year of passing) onto a given Jewish year.
 * Adar: a non-leap Adar is observed in Adar II of a leap year. Adar I or II of a leap-year death
 * stays in that Adar in leap years, and falls in the single Adar of a non-leap year.
 * 30 Cheshvan / 30 Kislev, when that month has 29 days, moves to the 1st of the next month.
 */
final class YahrzeitDates {
    private YahrzeitDates() {}

    /** Gematria with geresh/gershayim; 15/16 are ט״ו / ט״ז. Years have no thousands (תשפ״ג, not ה׳תשפ״ג). */
    static String heNum(int n) {
        HebrewDateFormatter f = new HebrewDateFormatter();
        f.setHebrewFormat(true);
        f.setUseGershGershayim(true);
        f.setUseLongHebrewYears(false);
        return f.formatHebrewNumber(n);
    }


    static int[] observed(int jewishYear, int deathMonth, int deathDay, int deathYear) {
        boolean leap = JewishDate.isJewishLeapYear(jewishYear);
        boolean deathLeap = deathYear > 0 && JewishDate.isJewishLeapYear(deathYear);
        int month = deathMonth;
        if (deathMonth == JewishDate.ADAR || deathMonth == JewishDate.ADAR_II) {
            if (deathMonth == JewishDate.ADAR && deathLeap) {
                // Month 12 in a leap death year is Adar I.
                month = leap ? JewishDate.ADAR : JewishDate.ADAR;
            } else if (deathMonth == JewishDate.ADAR && !deathLeap) {
                // Plain Adar (non-leap death, or no year given treated as plain Adar).
                month = leap ? JewishDate.ADAR_II : JewishDate.ADAR;
            } else if (deathMonth == JewishDate.ADAR_II) {
                month = leap ? JewishDate.ADAR_II : JewishDate.ADAR;
            }
        }
        int day = deathDay;
        JewishCalendar probe = new JewishCalendar(jewishYear, month, 1);
        int days = probe.getDaysInJewishMonth();
        if (day > days) {
            if (month == JewishDate.CHESHVAN) {
                return new int[] {JewishDate.KISLEV, 1};
            }
            if (month == JewishDate.KISLEV) {
                return new int[] {JewishDate.TEVES, 1};
            }
            day = days;
        }
        return new int[] {month, day};
    }

    static JewishCalendar observedDate(int jewishYear, int deathMonth, int deathDay, int deathYear) {
        int[] md = observed(jewishYear, deathMonth, deathDay, deathYear);
        return new JewishCalendar(jewishYear, md[0], md[1]);
    }
}
