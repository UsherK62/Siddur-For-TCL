package com.pureflip.siddur;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowPendingIntent;

/** Reminder planning (late enable, catch-up, once per occurrence), scheduling hygiene, wording and tap routing. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class ReminderNotificationTest {
    private static final ZoneId NY = ZoneId.of("America/New_York");
    private static final Set<String> NONE = Collections.emptySet();
    private Context ctx;
    private Prefs prefs;

    private static ZonedDateTime at(int y, int m, int d, int h, int min) {
        return ZonedDateTime.of(y, m, d, h, min, 0, 0, NY);
    }

    private static Luach brooklyn(ZonedDateTime now) {
        return new Luach(Cities.of("brooklyn"), false, now);
    }

    @Before
    public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        prefs = new Prefs(ctx);
        prefs.setSetupDone();
        prefs.lang("en");
        prefs.city("brooklyn");
        prefs.israel(false);
        Luach.clockOverride = at(2026, 12, 6, 11, 20);
    }

    @After
    public void tearDown() {
        Luach.clockOverride = null;
    }

    private AlarmManager am() {
        return (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
    }

    private NotificationManager nm() {
        return (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private List<ShadowAlarmManager.ScheduledAlarm> alarms() {
        return shadowOf(am()).getScheduledAlarms();
    }

    private static boolean hasHebrew(String s) {
        return s.matches("(?s).*[\\u0590-\\u05FF].*");
    }

    private static boolean hasLatin(String s) {
        return s.matches("(?s).*[A-Za-z].*");
    }

    // ------------------------------------------------------------------ planning

    @Test
    public void omerTurnedOnAfterTzeisFiresTonight() {
        // 5 Apr 2026 is during the Omer. 9:30 PM is long after tzeis and before the middle of the night.
        Luach luach = brooklyn(at(2026, 4, 5, 21, 30));
        Instant now = luach.now.toInstant();
        Instant tz = ReminderTimes.tzeis(luach, LocalDate.of(2026, 4, 5));
        ReminderDue d = ReminderPlans.omer(luach, now, NY, "", 0, NONE);
        assertNotNull(d);
        assertEquals("tonight, not tomorrow", now.toEpochMilli() + ReminderPlans.CATCH_UP_MS, d.fireMs);
        assertEquals(tz.toEpochMilli(), d.zmanMs);
        assertEquals(luach.hebrewOn(tz).getDayOfOmer(), d.count);
        assertTrue(d.count > 0);
        assertTrue(d.untilMs > now.toEpochMilli());
    }

    @Test
    public void omerCatchUpFiresOnceThenMovesToNextNight() {
        Luach luach = brooklyn(at(2026, 4, 5, 21, 30));
        Instant now = luach.now.toInstant();
        ReminderDue tonight = ReminderPlans.omer(luach, now, NY, "", 0, NONE);
        Set<String> fired = new HashSet<>();
        fired.add(tonight.key);
        ReminderDue next = ReminderPlans.omer(luach, now, NY, "", 0, fired);
        assertNotNull(next);
        assertNotEquals(tonight.key, next.key);
        assertEquals(tonight.count + 1, next.count);
        assertEquals(ReminderTimes.tzeis(luach, LocalDate.of(2026, 4, 6)).toEpochMilli(), next.fireMs);
    }

    @Test
    public void omerAfterTheMiddleOfTheNightWaitsForTomorrow() {
        Luach luach = brooklyn(at(2026, 4, 6, 3, 0));
        ReminderDue d = ReminderPlans.omer(luach, luach.now.toInstant(), NY, "", 0, NONE);
        assertEquals(ReminderTimes.tzeis(luach, LocalDate.of(2026, 4, 6)).toEpochMilli(), d.fireMs);
    }

    @Test
    public void omerAlreadyCountedTonightIsSkipped() {
        Luach luach = brooklyn(at(2026, 4, 5, 21, 30));
        Instant now = luach.now.toInstant();
        ReminderDue tonight = ReminderPlans.omer(luach, now, NY, "", 0, NONE);
        String opened = tonight.key.substring("omer:".length());
        ReminderDue d = ReminderPlans.omer(luach, now, NY, opened, 0, NONE);
        assertEquals(tonight.count + 1, d.count);
    }

    @Test
    public void omerBeforeTzeisKeepsTheNormalTime() {
        Luach luach = brooklyn(at(2026, 4, 5, 16, 0));
        Instant tz = ReminderTimes.tzeis(luach, LocalDate.of(2026, 4, 5));
        assertEquals(tz.toEpochMilli(), ReminderPlans.omer(luach, luach.now.toInstant(), NY, "", 0, NONE).fireMs);
        assertEquals(tz.plusSeconds(30 * 60).toEpochMilli(),
                ReminderPlans.omer(luach, luach.now.toInstant(), NY, "", 30, NONE).fireMs);
        assertNull("not during the Omer", ReminderPlans.omer(brooklyn(at(2026, 1, 12, 16, 0)),
                at(2026, 1, 12, 16, 0).toInstant(), NY, "", 0, NONE));
    }

    @Test
    public void shemaAndMinchaStillFireWhenTurnedOnInsideTheLeadTime() {
        Luach luach = brooklyn(at(2026, 12, 6, 6, 0));
        Instant gra = ReminderTimes.sofZmanShma(luach, LocalDate.of(2026, 12, 6));
        Instant inside = gra.minusSeconds(10 * 60);
        ReminderDue d = ReminderPlans.shema(luach, 15, inside, NY, NONE);
        assertEquals(inside.toEpochMilli() + ReminderPlans.CATCH_UP_MS, d.fireMs);
        assertEquals(gra.toEpochMilli(), d.zmanMs);
        ReminderDue after = ReminderPlans.shema(luach, 15, gra.plusSeconds(60), NY, NONE);
        assertEquals("zman passed: tomorrow", LocalDate.of(2026, 12, 7),
                Instant.ofEpochMilli(after.zmanMs).atZone(NY).toLocalDate());
        Instant set = ReminderTimes.sunset(luach, LocalDate.of(2026, 12, 6));
        ReminderDue m = ReminderPlans.mincha(luach, 20, set.minusSeconds(5 * 60), NY, NONE);
        assertEquals(set.minusSeconds(5 * 60).toEpochMilli() + ReminderPlans.CATCH_UP_MS, m.fireMs);
        assertEquals(set.minusSeconds(20 * 60).toEpochMilli(),
                ReminderPlans.mincha(luach, 20, set.minusSeconds(3600), NY, NONE).fireMs);
    }

    @Test
    public void levanaTurnedOnLateOnTheLastNightFiresAtOnce() {
        Luach luach = brooklyn(at(2026, 1, 2, 12, 0));
        Instant last = ReminderTimes.lastLevanaNight(luach, "ashkenaz", luach.now.toInstant(), NY);
        assertNotNull(last);
        Luach later = brooklyn(last.plusSeconds(30 * 60).atZone(NY));
        ReminderDue d = ReminderPlans.levana(later, "ashkenaz", later.now.toInstant(), NY, 0, NONE);
        assertNotNull(d);
        assertTrue(d.last);
        assertEquals(later.now.toInstant().toEpochMilli() + ReminderPlans.CATCH_UP_MS, d.fireMs);
        assertTrue("sof zman is after now", d.zmanMs > later.now.toInstant().toEpochMilli());
        assertNull("not for Ari", ReminderPlans.levana(later, "ari", later.now.toInstant(), NY, 0, NONE));
        Set<String> fired = new HashSet<>();
        fired.add(d.key);
        ReminderDue next = ReminderPlans.levana(later, "ashkenaz", later.now.toInstant(), NY, 0, fired);
        assertTrue("fired once only", next == null || next.fireMs > d.fireMs + 24 * 3600_000L);
    }

    private Yahrzeit yahrzeitOn(LocalDate civilDay, String name) {
        JewishCalendar jc = brooklyn(at(2026, 12, 6, 11, 0)).hebrewOn(
                civilDay.atTime(12, 0).atZone(NY).toInstant());
        return Yahrzeit.create(name, jc.getJewishDayOfMonth(), jc.getJewishMonth(), 0);
    }

    @Test
    public void yahrzeitEveAndMorningPlanAndCatchUp() {
        Luach luach = brooklyn(at(2026, 12, 6, 11, 20));
        Yahrzeit y = yahrzeitOn(LocalDate.of(2026, 12, 7), "ר׳ משה בן יעקב");
        List<ReminderDue> dues = ReminderPlans.yahrzeit(luach, y, true, true, luach.now.toInstant(), NONE);
        assertEquals(2, dues.size());
        ReminderDue eve = dues.get(0);
        ReminderDue day = dues.get(1);
        assertEquals(Reminders.KIND_YAHRZEIT_EVE, eve.kind);
        assertEquals(ReminderTimes.sunset(luach, LocalDate.of(2026, 12, 6)).toEpochMilli(), eve.fireMs);
        assertEquals(ReminderTimes.alos(luach, LocalDate.of(2026, 12, 7)).toEpochMilli(), day.fireMs);
        assertEquals(y.id, eve.yid);
        assertNotEquals(eve.key, day.key);
        assertNotEquals(Reminders.notifId(eve.kind, y.id), Reminders.notifId(day.kind, y.id));

        Luach evening = brooklyn(at(2026, 12, 6, 21, 0));
        List<ReminderDue> late = ReminderPlans.yahrzeit(evening, y, true, true, evening.now.toInstant(), NONE);
        assertEquals("evening reminder still fires at 9 PM", evening.now.toInstant().toEpochMilli()
                + ReminderPlans.CATCH_UP_MS, late.get(0).fireMs);

        Luach noon = brooklyn(at(2026, 12, 7, 12, 0));
        List<ReminderDue> midday = ReminderPlans.yahrzeit(noon, y, true, true, noon.now.toInstant(), NONE);
        assertEquals(2, midday.size());
        assertEquals(Reminders.KIND_YAHRZEIT_EVE, midday.get(0).kind);
        assertTrue("this year's evening is over: next year's", midday.get(0).fireMs > noon.now.toInstant().toEpochMilli() + 300 * 24 * 3600_000L);
        assertEquals("morning reminder still fires at noon of the day", Reminders.KIND_YAHRZEIT_DAY, midday.get(1).kind);
        assertEquals(noon.now.toInstant().toEpochMilli() + ReminderPlans.CATCH_UP_MS, midday.get(1).fireMs);
    }

    @Test
    public void everyYahrzeitHasItsOwnNotificationId() {
        Set<Integer> ids = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            ids.add(Reminders.notifId(Reminders.KIND_YAHRZEIT_EVE, java.util.UUID.randomUUID().toString()));
        }
        assertTrue(ids.size() > 195);
        for (int id : ids) {
            assertTrue("clear of the fixed ids", id >= 1000);
        }
    }

    // ------------------------------------------------------------------ scheduling

    @Test
    public void deletedYahrzeitAlarmsAreCancelled() {
        prefs.yahrzeitEve(true);
        prefs.yahrzeitDay(true);
        List<Yahrzeit> list = new ArrayList<>();
        list.add(yahrzeitOn(LocalDate.of(2026, 12, 9), "א"));
        list.add(yahrzeitOn(LocalDate.of(2026, 12, 10), "ב"));
        list.add(yahrzeitOn(LocalDate.of(2026, 12, 11), "ג"));
        Yahrzeit.save(prefs, list);
        Reminders.scheduleAll(ctx);
        assertEquals(6, alarms().size());
        list.remove(0);
        Yahrzeit.save(prefs, list);
        Reminders.scheduleAll(ctx);
        assertEquals("no stale alarm for the deleted one", 4, alarms().size());
        prefs.yahrzeitEve(false);
        prefs.yahrzeitDay(false);
        Reminders.scheduleAll(ctx);
        assertEquals(0, alarms().size());
    }

    @Test
    public void turningRemindersOffCancelsTheirAlarms() {
        prefs.remindShema(true);
        prefs.remindMincha(true);
        Reminders.scheduleAll(ctx);
        assertEquals(2, alarms().size());
        prefs.remindShema(false);
        Reminders.scheduleAll(ctx);
        assertEquals(1, alarms().size());
    }

    @Test
    public void ensureScheduledReplansAfterSettingsChangeAndLostAlarms() {
        prefs.remindMincha(true);
        Reminders.scheduleAll(ctx);
        long brooklynAt = alarms().get(0).triggerAtTime;
        prefs.city("jerusalem");
        prefs.israel(true);
        Reminders.ensureScheduled(ctx);
        assertEquals(1, alarms().size());
        assertNotEquals("new place, new shkiah", brooklynAt, alarms().get(0).triggerAtTime);
        // Nothing changed: left alone.
        long same = alarms().get(0).triggerAtTime;
        Reminders.ensureScheduled(ctx);
        assertEquals(same, alarms().get(0).triggerAtTime);
        // The system dropped the alarm (force stop): the next ensure brings it back.
        shadowOf(am()).getScheduledAlarms().clear();
        Reminders.cancelAlarm(ctx, Reminders.notifId(Reminders.KIND_MINCHA, null));
        assertEquals(0, alarms().size());
        Reminders.ensureScheduled(ctx);
        assertEquals(1, alarms().size());
    }

    @Test
    public void bootUpdateAndClockChangesReschedule() {
        prefs.remindMincha(true);
        for (String action : new String[] {Intent.ACTION_BOOT_COMPLETED, "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED}) {
            Reminders.cancelAlarm(ctx, Reminders.notifId(Reminders.KIND_MINCHA, null));
            assertEquals(action, 0, alarms().size());
            new ReminderSystemReceiver().onReceive(ctx, new Intent(action));
            assertEquals(action, 1, alarms().size());
        }
        Reminders.cancelAlarm(ctx, Reminders.notifId(Reminders.KIND_MINCHA, null));
        new ReminderSystemReceiver().onReceive(ctx, new Intent("com.example.NOPE"));
        assertEquals(0, alarms().size());
    }

    // ------------------------------------------------------------------ firing

    private Intent alarmIntent(ReminderDue d) {
        Intent i = new Intent(ctx, ReminderReceiver.class).setAction(Reminders.ACTION);
        d.put(i);
        return i;
    }

    private ReminderDue shemaDue() {
        Luach luach = brooklyn(at(2026, 12, 6, 8, 40));
        Luach.clockOverride = at(2026, 12, 6, 8, 45);
        return ReminderPlans.shema(luach, 15, at(2026, 12, 6, 8, 40).toInstant(), NY, NONE);
    }

    @Test
    public void alarmShowsOneNotificationAndMarksTheOccurrence() {
        prefs.remindShema(true);
        ReminderDue d = shemaDue();
        Luach.clockOverride = Instant.ofEpochMilli(d.fireMs).atZone(NY);
        new ReminderReceiver().onReceive(ctx, alarmIntent(d));
        assertEquals(1, shadowOf(nm()).getAllNotifications().size());
        assertTrue(prefs.firedKeys().contains(d.key));
        new ReminderReceiver().onReceive(ctx, alarmIntent(d));
        assertEquals("replaced, not stacked", 1, shadowOf(nm()).getAllNotifications().size());
        // The chain renewed itself with the next day, not the same occurrence.
        assertEquals(1, alarms().size());
        assertTrue(alarms().get(0).triggerAtTime > d.zmanMs);
    }

    @Test
    public void alarmIsIgnoredWhenOffStaleOrForADeletedYahrzeit() {
        ReminderDue d = shemaDue();
        Luach.clockOverride = Instant.ofEpochMilli(d.fireMs).atZone(NY);
        new ReminderReceiver().onReceive(ctx, alarmIntent(d));
        assertEquals("reminder is off", 0, shadowOf(nm()).getAllNotifications().size());

        prefs.remindShema(true);
        Luach.clockOverride = Instant.ofEpochMilli(d.untilMs + 5 * 60_000L).atZone(NY);
        new ReminderReceiver().onReceive(ctx, alarmIntent(d));
        assertEquals("delivered long after the zman", 0, shadowOf(nm()).getAllNotifications().size());

        Luach.clockOverride = at(2026, 12, 6, 11, 20);
        Yahrzeit gone = yahrzeitOn(LocalDate.of(2026, 12, 7), "ד");
        Luach luach = brooklyn(at(2026, 12, 6, 11, 20));
        ReminderDue y = ReminderPlans.yahrzeit(luach, gone, true, false, luach.now.toInstant(), NONE).get(0);
        Luach.clockOverride = Instant.ofEpochMilli(y.fireMs).atZone(NY);
        prefs.yahrzeitEve(true);
        new ReminderReceiver().onReceive(ctx, alarmIntent(y));
        assertEquals("yahrzeit was deleted", 0, shadowOf(nm()).getAllNotifications().size());
    }

    @Test
    public void omerAlreadyCountedWhenTheAlarmFiresShowsNothing() {
        prefs.remindOmer(true);
        Luach.clockOverride = at(2026, 4, 5, 21, 30);
        Luach luach = Luach.current(prefs);
        ReminderDue d = ReminderPlans.omer(luach, luach.now.toInstant(), NY, "", 30, NONE);
        prefs.omerOpenedDay(d.key.substring("omer:".length()));
        Luach.clockOverride = Instant.ofEpochMilli(d.fireMs).atZone(NY);
        new ReminderReceiver().onReceive(ctx, alarmIntent(d));
        assertEquals(0, shadowOf(nm()).getAllNotifications().size());
    }

    @Test
    public void openingTheOmerCountClearsItsNotification() {
        prefs.remindOmer(true);
        Luach.clockOverride = at(2026, 4, 5, 21, 30);
        Luach luach = Luach.current(prefs);
        ReminderDue d = ReminderPlans.omer(luach, luach.now.toInstant(), NY, "", 0, NONE);
        Luach.clockOverride = Instant.ofEpochMilli(d.fireMs).atZone(NY);
        new ReminderReceiver().onReceive(ctx, alarmIntent(d));
        assertEquals(1, shadowOf(nm()).getAllNotifications().size());
        prefs.omerOpenedDay(d.key.substring("omer:".length()));
        Reminders.omerCounted(ctx);
        assertEquals(0, shadowOf(nm()).getAllNotifications().size());
    }

    @Test
    public void snoozeDropsTheNotificationAndRingsAgainInTenMinutes() {
        prefs.remindMincha(true);
        Luach luach = brooklyn(at(2026, 12, 6, 15, 0));
        Instant set = ReminderTimes.sunset(luach, LocalDate.of(2026, 12, 6));
        ReminderDue d = ReminderPlans.mincha(luach, 45, at(2026, 12, 6, 15, 0).toInstant(), NY, NONE);
        Luach.clockOverride = Instant.ofEpochMilli(d.fireMs).atZone(NY);
        new ReminderReceiver().onReceive(ctx, alarmIntent(d));
        Notification n = shadowOf(nm()).getAllNotifications().get(0);
        assertEquals(1, n.actions.length);
        assertEquals("Snooze 10 min", n.actions[0].title.toString());
        assertTrue(Reminders.snoozeOffered(d, d.fireMs));
        assertFalse("too close to shkiah", Reminders.snoozeOffered(d, set.toEpochMilli() - 5 * 60_000L));

        Intent s = new Intent(ctx, ReminderReceiver.class).setAction(Reminders.ACTION_SNOOZE);
        d.put(s);
        int before = alarms().size();
        new ReminderReceiver().onReceive(ctx, s);
        assertEquals(0, shadowOf(nm()).getAllNotifications().size());
        assertEquals(before + 1, alarms().size());
        long ring = 0;
        for (ShadowAlarmManager.ScheduledAlarm a : alarms()) {
            ring = Math.max(ring, a.triggerAtTime == 0 ? 0 : (a.triggerAtTime < d.zmanMs ? a.triggerAtTime : 0));
        }
        assertEquals(d.fireMs + 10 * 60_000L, ring);
        // The snoozed alarm shows again, and does not renew the chain a second time.
        Intent again = alarmIntent(d).putExtra("snoozed", true);
        Luach.clockOverride = Instant.ofEpochMilli(ring).atZone(NY);
        new ReminderReceiver().onReceive(ctx, again);
        assertEquals(1, shadowOf(nm()).getAllNotifications().size());
    }

    // ------------------------------------------------------------------ the notification itself

    private Notification build(ReminderDue d, Yahrzeit y) {
        return Reminders.build(ctx, d, new Prefs(ctx), y, d.fireMs);
    }

    private ReminderDue dueFor(String kind) {
        switch (kind) {
            case Reminders.KIND_SHEMA: {
                Luach l = brooklyn(at(2026, 12, 6, 6, 0));
                return ReminderPlans.shema(l, 15, l.now.toInstant(), NY, NONE);
            }
            case Reminders.KIND_MINCHA: {
                Luach l = brooklyn(at(2026, 12, 6, 6, 0));
                return ReminderPlans.mincha(l, 20, l.now.toInstant(), NY, NONE);
            }
            case Reminders.KIND_OMER: {
                Luach l = brooklyn(at(2026, 4, 5, 16, 0));
                return ReminderPlans.omer(l, l.now.toInstant(), NY, "", 0, NONE);
            }
            default: {
                Luach l = brooklyn(at(2026, 1, 2, 12, 0));
                Instant last = ReminderTimes.lastLevanaNight(l, "ashkenaz", l.now.toInstant(), NY);
                Luach at = brooklyn(last.minusSeconds(3600).atZone(NY));
                return ReminderPlans.levana(at, "ashkenaz", at.now.toInstant(), NY, 0, NONE);
            }
        }
    }

    @Test
    public void notificationHasOwnIconAccentChannelAndAutoCancel() {
        for (String kind : new String[] {Reminders.KIND_SHEMA, Reminders.KIND_MINCHA, Reminders.KIND_OMER,
            Reminders.KIND_LEVANA}) {
            Notification n = build(dueFor(kind), null);
            assertEquals(kind, R.drawable.ic_stat_siddur, n.icon);
            assertEquals(Reminders.ACCENT, n.color);
            assertTrue((n.flags & Notification.FLAG_AUTO_CANCEL) != 0);
            assertEquals(Notification.CATEGORY_REMINDER, n.category);
            assertEquals(Reminders.channelId(kind), n.getChannelId());
            assertTrue("times out by itself", n.getTimeoutAfter() > 0);
        }
    }

    @Test
    public void channelsAreSeparateLocalisedAndTheOldOneIsGone() {
        NotificationManager nm = nm();
        nm.createNotificationChannel(new NotificationChannel(Reminders.LEGACY_CHANNEL, "x",
                NotificationManager.IMPORTANCE_DEFAULT));
        Reminders.ensureChannels(ctx, "en");
        assertNull(nm.getNotificationChannel(Reminders.LEGACY_CHANNEL));
        assertEquals("Krias Shema", nm.getNotificationChannel("remind_shema").getName().toString());
        assertEquals("Kiddush Levana", nm.getNotificationChannel("remind_levana").getName().toString());
        assertEquals("Yahrzeit", nm.getNotificationChannel("remind_yahrzeit").getName().toString());
        assertEquals(NotificationManager.IMPORTANCE_HIGH, nm.getNotificationChannel("remind_shema").getImportance());
        assertEquals(NotificationManager.IMPORTANCE_HIGH, nm.getNotificationChannel("remind_mincha").getImportance());
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, nm.getNotificationChannel("remind_omer").getImportance());
        Reminders.ensureChannels(ctx, "he");
        assertEquals("קריאת שמע", nm.getNotificationChannel("remind_shema").getName().toString());
        assertEquals("יארצייט", nm.getNotificationChannel("remind_yahrzeit").getName().toString());
    }

    @Test
    public void wordingIsEnglishOnlyInEnglishAndHebrewOnlyInHebrew() {
        ZoneId z = NY;
        for (String kind : new String[] {Reminders.KIND_SHEMA, Reminders.KIND_MINCHA, Reminders.KIND_OMER,
            Reminders.KIND_LEVANA}) {
            ReminderDue d = dueFor(kind);
            ReminderText.Words en = ReminderText.words("en", d, null, false, z, "Brooklyn");
            ReminderText.Words he = ReminderText.words("he", d, null, false, z, "ברוקלין");
            for (String s : new String[] {en.title, en.text, en.big}) {
                assertFalse(kind + " English UI has Hebrew: " + s, hasHebrew(s));
            }
            for (String s : new String[] {he.title, he.text, he.big}) {
                assertFalse(kind + " Hebrew UI has Latin letters: " + s, hasLatin(s));
                assertFalse(s.contains("\u05b0"));
            }
            assertTrue(en.big.startsWith(en.text));
            assertTrue(he.big.startsWith(he.text));
        }
    }

    @Test
    public void wordingNamesTheZmanAndTheCount() {
        ZoneId z = NY;
        ReminderDue shema = dueFor(Reminders.KIND_SHEMA);
        String t = ReminderText.time(shema.zmanMs, z, false, false);
        ReminderText.Words w = ReminderText.words("en", shema, null, false, z, "Brooklyn");
        assertEquals("Krias Shema", w.title);
        assertEquals("Sof zman at " + t, w.text);
        assertTrue(t.matches("\\d{1,2}:\\d\\d (AM|PM)"));
        assertEquals("Sof zman: " + ReminderText.time(shema.zmanMs, z, true, true).replace("", ""),
                ReminderText.words("he", shema, null, false, z, "x").text.replace("סוף זמן", "Sof zman"));

        ReminderDue mincha = dueFor(Reminders.KIND_MINCHA);
        assertEquals("Mincha", ReminderText.words("en", mincha, null, false, z, "B").title);
        assertEquals("Shkiah at " + ReminderText.time(mincha.zmanMs, z, false, false),
                ReminderText.words("en", mincha, null, false, z, "B").text);
        assertTrue(ReminderText.words("he", mincha, null, true, z, "B").text.startsWith("שקיעה: "));

        ReminderDue omer = dueFor(Reminders.KIND_OMER);
        assertEquals("Tonight's count: " + omer.count, ReminderText.words("en", omer, null, false, z, "B").text);
        assertEquals("הלילה סופרים " + ReminderText.hebNum(omer.count),
                ReminderText.words("he", omer, null, false, z, "B").text);
        assertEquals("ספירת העומר", ReminderText.words("he", omer, null, false, z, "B").title);
        assertEquals("24-hour clock", "21:05", ReminderText.time(at(2026, 12, 6, 21, 5).toInstant().toEpochMilli(),
                z, true, false));

        ReminderDue levana = dueFor(Reminders.KIND_LEVANA);
        assertTrue(ReminderText.words("en", levana, null, false, z, "B").text.startsWith("Last night, sof zman "));
        assertTrue(ReminderText.words("he", levana, null, false, z, "B").text.startsWith("לילה אחרון, סוף זמן "));
    }

    @Test
    public void yahrzeitWordingHasNameDateAndNoSnooze() {
        Luach luach = brooklyn(at(2026, 12, 6, 11, 20));
        Yahrzeit y = yahrzeitOn(LocalDate.of(2026, 12, 7), "משה");
        y.father = "יעקב";
        y.relation = "father";
        ReminderDue eve = ReminderPlans.yahrzeit(luach, y, true, true, luach.now.toInstant(), NONE).get(0);
        ReminderDue day = ReminderPlans.yahrzeit(luach, y, true, true, luach.now.toInstant(), NONE).get(1);
        ReminderText.Words en = ReminderText.words("en", eve, y, false, NY, "Brooklyn");
        assertEquals("Yahrzeit tonight", en.title);
        assertEquals("Yahrzeit today", ReminderText.words("en", day, y, false, NY, "B").title);
        assertTrue(en.text.contains("משה בן יעקב"));
        assertTrue("name is isolated from the English around it", en.text.startsWith("\u2068")
                && en.text.endsWith("\u2069"));
        assertTrue(en.big, en.big.endsWith("Kislev, Father") || en.big.matches("(?s).*\\n\\d+ [A-Za-z ]+, Father"));
        ReminderText.Words he = ReminderText.words("he", eve, y, false, NY, "ברוקלין");
        assertEquals("יארצייט הלילה", he.title);
        assertEquals("יארצייט היום", ReminderText.words("he", day, y, false, NY, "x").title);
        assertTrue(he.big.endsWith(", אב"));
        assertFalse(hasLatin(he.big));
        Notification n = build(eve, y);
        assertNull("no snooze for a yahrzeit", n.actions);
    }

    // ------------------------------------------------------------------ where a tap goes

    private static ComponentName[] components(Intent[] stack) {
        ComponentName[] c = new ComponentName[stack.length];
        for (int i = 0; i < stack.length; i++) {
            c[i] = stack[i].getComponent();
        }
        return c;
    }

    private ComponentName cn(Class<?> c) {
        return new ComponentName(ctx, c);
    }

    @Test
    public void tapOpensTheRightScreenAndBackWalksOutThroughHome() {
        Intent[] shema = Reminders.stackFor(ctx, dueFor(Reminders.KIND_SHEMA));
        assertArrayEquals(new ComponentName[] {cn(HomeActivity.class), cn(ReaderActivity.class)}, components(shema));
        assertEquals("shacharis", shema[1].getStringExtra("doc"));
        assertEquals("mincha", Reminders.stackFor(ctx, dueFor(Reminders.KIND_MINCHA))[1].getStringExtra("doc"));

        Intent omer = Reminders.stackFor(ctx, dueFor(Reminders.KIND_OMER))[1];
        assertEquals("maariv", omer.getStringExtra("doc"));
        assertEquals("omer", omer.getStringExtra("section"));
        assertEquals("Sefiras HaOmer", omer.getStringExtra("en"));
        assertEquals("ספירת העומר", omer.getStringExtra("he"));

        Intent levana = Reminders.stackFor(ctx, dueFor(Reminders.KIND_LEVANA))[1];
        assertEquals("levana", levana.getStringExtra("section"));
        assertEquals("Kiddush Levana", levana.getStringExtra("en"));
        assertEquals("ברכת הלבנה", levana.getStringExtra("he"));

        Luach luach = brooklyn(at(2026, 12, 6, 11, 20));
        Yahrzeit y = yahrzeitOn(LocalDate.of(2026, 12, 7), "ה");
        ReminderDue eve = ReminderPlans.yahrzeit(luach, y, true, false, luach.now.toInstant(), NONE).get(0);
        Intent[] yz = Reminders.stackFor(ctx, eve);
        assertArrayEquals(new ComponentName[] {cn(HomeActivity.class), cn(YahrzeitListActivity.class),
            cn(YahrzeitDetailActivity.class)}, components(yz));
        assertEquals("that yahrzeit's page", y.id, yz[2].getStringExtra("id"));
    }

    @Test
    public void thePendingIntentCarriesThatStack() {
        ReminderDue omer = dueFor(Reminders.KIND_OMER);
        Notification n = build(omer, null);
        ShadowPendingIntent spi = shadowOf(n.contentIntent);
        assertTrue(spi.isActivityIntent());
        Intent[] saved = spi.getSavedIntents();
        assertEquals(2, saved.length);
        assertEquals(cn(HomeActivity.class), saved[0].getComponent());
        assertEquals(cn(ReaderActivity.class), saved[1].getComponent());
        assertEquals("omer", saved[1].getStringExtra("section"));
    }

    @Test
    public void ownedAlarmReceiverIsNotExported() throws Exception {
        android.content.pm.ActivityInfo own = ctx.getPackageManager().getReceiverInfo(
                cn(ReminderReceiver.class), 0);
        assertFalse(own.exported);
        assertTrue(ctx.getPackageManager().getReceiverInfo(cn(ReminderSystemReceiver.class), 0).exported);
    }
}
