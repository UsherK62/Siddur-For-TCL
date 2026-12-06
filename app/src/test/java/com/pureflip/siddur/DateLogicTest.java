package com.pureflip.siddur;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar;
import com.kosherjava.zmanim.hebrewcalendar.JewishDate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.Test;

/** Resume window, yahrzeit leap-year mapping, Levana last night, and Omer reminder days. */
public class DateLogicTest {
    private static final ZoneId NY = ZoneId.of("America/New_York");
    private static final long MIN = 60_000L;

    private static Luach brooklyn(int y, int m, int d, int hour, int min) {
        return new Luach(Cities.of("brooklyn"), false, ZonedDateTime.of(y, m, d, hour, min, 0, 0, NY));
    }

    @Test
    public void resumeSameTefillahWithinThirtyMinutesSameDayAndSlot() {
        long t0 = 1_000_000L;
        assertTrue(PlaceMemory.canResume("shacharis", "shacharis", 10, "5787-1-1", "5787-1-1",
                t0, t0 + 29 * MIN, 0, 0));
        assertFalse("expired after 30 minutes", PlaceMemory.canResume("shacharis", "shacharis", 10,
                "5787-1-1", "5787-1-1", t0, t0 + 30 * MIN + 1, 0, 0));
        assertFalse("new Hebrew day", PlaceMemory.canResume("shacharis", "shacharis", 10,
                "5787-1-1", "5787-1-2", t0, t0 + 5 * MIN, 0, 0));
        assertFalse("different tefillah", PlaceMemory.canResume("shacharis", "mincha", 10,
                "5787-1-1", "5787-1-1", t0, t0 + 5 * MIN, 0, 1));
        assertFalse("Shacharis after Mincha time has started", PlaceMemory.canResume(
                "shacharis", "shacharis", 10, "5787-1-1", "5787-1-1", t0, t0 + 5 * MIN, 0, 1));
        assertTrue("other docs ignore slot", PlaceMemory.canResume("tehillim", "tehillim", 3,
                "5787-1-1", "5787-1-1", t0, t0 + 5 * MIN, 0, 2));
        assertFalse("no para", PlaceMemory.canResume("mincha", "mincha", -1,
                "5787-1-1", "5787-1-1", t0, t0 + 5 * MIN, 1, 1));
    }

    @Test
    public void yahrzeitAdarFollowsLeapYearRule() {
        // 5783 is not a leap year; 5784 and 5787 are.
        assertFalse(JewishDate.isJewishLeapYear(5783));
        assertTrue(JewishDate.isJewishLeapYear(5784));
        assertFalse(JewishDate.isJewishLeapYear(5785));
        assertTrue(JewishDate.isJewishLeapYear(5787));

        // Plain Adar (non-leap death, or no year): Adar II in a leap year, Adar otherwise.
        assertArrayEquals(new int[] {JewishDate.ADAR_II, 14},
                YahrzeitDates.observed(5784, JewishDate.ADAR, 14, 5783));
        assertArrayEquals(new int[] {JewishDate.ADAR, 14},
                YahrzeitDates.observed(5785, JewishDate.ADAR, 14, 5783));
        assertArrayEquals(new int[] {JewishDate.ADAR_II, 14},
                YahrzeitDates.observed(5784, JewishDate.ADAR, 14, 0));

        // Adar I of a leap-year death stays Adar I in leap years, single Adar otherwise.
        assertArrayEquals(new int[] {JewishDate.ADAR, 14},
                YahrzeitDates.observed(5784, JewishDate.ADAR, 14, 5784));
        assertArrayEquals(new int[] {JewishDate.ADAR, 14},
                YahrzeitDates.observed(5785, JewishDate.ADAR, 14, 5784));
        assertArrayEquals(new int[] {JewishDate.ADAR, 14},
                YahrzeitDates.observed(5787, JewishDate.ADAR, 14, 5784));

        // Adar II of a leap-year death: Adar II in leap years, single Adar otherwise.
        assertArrayEquals(new int[] {JewishDate.ADAR_II, 14},
                YahrzeitDates.observed(5784, JewishDate.ADAR_II, 14, 5784));
        assertArrayEquals(new int[] {JewishDate.ADAR, 14},
                YahrzeitDates.observed(5785, JewishDate.ADAR_II, 14, 5784));
        assertArrayEquals(new int[] {JewishDate.ADAR_II, 14},
                YahrzeitDates.observed(5787, JewishDate.ADAR_II, 14, 5784));
    }

    @Test
    public void yahrzeitMovesOffMissingThirtieth() {
        int shortCheshvan = 0;
        int longCheshvan = 0;
        int shortKislev = 0;
        for (int y = 5780; y <= 5795; y++) {
            JewishCalendar c = new JewishCalendar(y, JewishDate.CHESHVAN, 1);
            if (c.getDaysInJewishMonth() == 29 && shortCheshvan == 0) {
                shortCheshvan = y;
            }
            if (c.getDaysInJewishMonth() == 30 && longCheshvan == 0) {
                longCheshvan = y;
            }
            JewishCalendar k = new JewishCalendar(y, JewishDate.KISLEV, 1);
            if (k.getDaysInJewishMonth() == 29 && shortKislev == 0) {
                shortKislev = y;
            }
        }
        assertTrue(shortCheshvan > 0 && longCheshvan > 0 && shortKislev > 0);
        assertArrayEquals(new int[] {JewishDate.KISLEV, 1},
                YahrzeitDates.observed(shortCheshvan, JewishDate.CHESHVAN, 30, 0));
        assertArrayEquals(new int[] {JewishDate.CHESHVAN, 30},
                YahrzeitDates.observed(longCheshvan, JewishDate.CHESHVAN, 30, 0));
        assertArrayEquals(new int[] {JewishDate.TEVES, 1},
                YahrzeitDates.observed(shortKislev, JewishDate.KISLEV, 30, 0));
    }

    @Test
    public void omerReminderOnlyOnOmerNightsAndSkipsAnOpenedCount() {
        // 5 Apr 2026 is during the Omer (existing app tests use this date).
        Luach during = brooklyn(2026, 4, 5, 16, 0);
        Instant now = during.now.toInstant();
        Instant tz = ReminderTimes.nextOmerTzeis(during, now, NY, "");
        assertNotNull(tz);
        JewishCalendar night = during.hebrewOn(tz);
        assertTrue(night.getDayOfOmer() > 0);
        Instant next = ReminderTimes.nextOmerTzeis(during, now, NY, ReminderTimes.heKey(night));
        assertNotNull("skips the opened night and schedules the next", next);
        assertTrue(next.isAfter(tz));
        assertTrue(during.hebrewOn(next).getDayOfOmer() > 0);
        assertFalse(ReminderTimes.heKey(night).equals(ReminderTimes.heKey(during.hebrewOn(next))));

        Luach winter = brooklyn(2026, 1, 12, 16, 0);
        assertNull(ReminderTimes.nextOmerTzeis(winter, winter.now.toInstant(), NY, ""));
    }

    @Test
    public void levanaLastNightDependsOnNusachAndIsNotForAri() {
        assertFalse(Names.hasLavana("ari"));
        assertTrue(Names.hasLavana("ashkenaz"));
        assertTrue(Names.hasLavana("sefard"));
        assertTrue(Names.hasLavana("edot"));

        // Mid-month in a typical window: 2 Jan 2026 was used in the 0.2.2 levana tests.
        Luach luach = brooklyn(2026, 1, 2, 12, 0);
        Instant now = luach.now.toInstant();
        Instant ash = ReminderTimes.lastLevanaNight(luach, "ashkenaz", now, NY);
        Instant edot = ReminderTimes.lastLevanaNight(luach, "edot", now, NY);
        Instant sef = ReminderTimes.lastLevanaNight(luach, "sefard", now, NY);
        assertNotNull(ash);
        assertNotNull(edot);
        assertEquals(ash, edot);
        assertNotNull(sef);
        assertTrue("Sefard (7 days) last night is not before Ashkenaz (3 days)",
                !sef.isBefore(ash));
        assertTrue(ReminderTimes.isLastLevanaNight(luach, "ashkenaz", ash, NY));
        assertTrue(ReminderTimes.isLastLevanaNight(luach, "sefard", sef, NY));
        assertNull(ReminderTimes.lastLevanaNight(luach, "ari", now, NY));
        // The following tzeis should be outside the window.
        Instant nextAsh = ReminderTimes.tzeis(luach, ash.atZone(NY).toLocalDate().plusDays(1));
        if (nextAsh != null) {
            assertFalse(ReminderTimes.isLastLevanaNight(luach, "ashkenaz", nextAsh, NY));
            assertFalse(luach.isLavanaAt(nextAsh, "ashkenaz"));
        }
    }

    @Test
    public void shemaUsesGraAndMinchaUsesSunset() {
        Luach luach = brooklyn(2026, 12, 6, 6, 0);
        Instant now = luach.now.toInstant();
        Instant shema = ReminderTimes.nextShema(luach, 15, now, NY);
        Instant gra = ReminderTimes.sofZmanShma(luach, LocalDate.of(2026, 12, 6));
        assertNotNull(shema);
        assertNotNull(gra);
        assertEquals(gra.minusSeconds(15 * 60), shema);
        Instant mincha = ReminderTimes.nextMincha(luach, 20, now, NY);
        Instant set = ReminderTimes.sunset(luach, LocalDate.of(2026, 12, 6));
        assertEquals(set.minusSeconds(20 * 60), mincha);
        assertEquals(gra.minusSeconds(5 * 60), ReminderTimes.nextShema(luach, 5, now, NY));
        assertEquals(gra.minusSeconds(60 * 60), ReminderTimes.nextShema(luach, 60, now, NY));
        assertEquals(set.minusSeconds(10 * 60), ReminderTimes.nextMincha(luach, 10, now, NY));
        assertEquals(set.minusSeconds(60 * 60), ReminderTimes.nextMincha(luach, 60, now, NY));
    }

    @Test
    public void omerAndLevanaHonorMinutesAfterTzeis() {
        Luach during = brooklyn(2026, 4, 5, 16, 0);
        Instant now = during.now.toInstant();
        Instant atTzeis = ReminderTimes.nextOmerTzeis(during, now, NY, "", 0);
        Instant after30 = ReminderTimes.nextOmerTzeis(during, now, NY, "", 30);
        assertNotNull(atTzeis);
        assertEquals(atTzeis.plusSeconds(30 * 60), after30);

        Luach luach = brooklyn(2026, 1, 2, 12, 0);
        Instant n = luach.now.toInstant();
        Instant last = ReminderTimes.lastLevanaNight(luach, "ashkenaz", n, NY, 0);
        Instant last15 = ReminderTimes.lastLevanaNight(luach, "ashkenaz", n, NY, 15);
        assertNotNull(last);
        assertEquals(last.plusSeconds(15 * 60), last15);
    }

    @Test
    public void yahrzeitMigratesOldFiveFieldLinesAndBuildsBenName() {
        Yahrzeit old = Yahrzeit.dec("abc-id\t14\t12\t5783\tר׳ משה");
        assertNotNull(old);
        assertEquals("abc-id", old.id);
        assertEquals("ר׳ משה", old.name);
        assertEquals(14, old.day);
        assertEquals(12, old.month);
        assertEquals(5783, old.year);
        assertEquals("", old.father);
        assertFalse(old.kaddish);
        assertEquals("ר׳ משה", old.displayName());

        old.benBas = "בן";
        old.father = "יעקב";
        old.relation = "father";
        old.place = "בית עולם קראון הייטס";
        old.notes = "אמר תהלים כל יום";
        old.kaddish = true;
        Yahrzeit y = Yahrzeit.dec(old.enc());
        assertEquals("ר׳ משה בן יעקב", y.displayName());
        assertEquals("יארצייט · ר׳ משה בן יעקב", y.notifyText());
        assertEquals("father", y.relation);
        assertEquals("בית עולם קראון הייטס", y.place);
        assertEquals("אמר תהלים כל יום", y.notes);
        assertTrue(y.kaddish);

        Yahrzeit unset = Yahrzeit.create("שרה", 7, 7, 0);
        unset.father = "אברהם";
        unset.benBas = "";
        assertEquals("שרה בן אברהם", unset.displayName()); // default בן when father is set
        unset.benBas = "בת";
        assertEquals("שרה בת אברהם", unset.displayName());
    }

    @Test
    public void heNumUsesStandardFifteenAndSixteenAndShortYears() {
        assertEquals("י״ד", YahrzeitDates.heNum(14));
        assertEquals("ט״ו", YahrzeitDates.heNum(15));
        assertEquals("ט״ז", YahrzeitDates.heNum(16));
        assertEquals("ז׳", YahrzeitDates.heNum(7));
        String y = YahrzeitDates.heNum(5783);
        assertEquals("תשפ״ג", y);
        assertFalse("no thousands letter", y.startsWith("ה"));
    }
}
