package com.pureflip.siddur;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class NextFeaturesTest {
    private android.content.Context ctx;
    private Prefs prefs;

    @Before
    public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        prefs = new Prefs(ctx);
        prefs.setSetupDone();
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false);
        Luach.clockOverride = null;
        Ui.setReadingFont("frank");
    }

    @After
    public void tearDown() {
        Luach.clockOverride = null;
        Ui.setReadingFont("frank");
    }

    private HomeActivity home(String layout) {
        prefs.layout(layout);
        HomeActivity h = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();
        return h;
    }

    @Test
    public void ariTextsLoadAndNotesAreMarked() throws Exception {
        assertEquals(4, Prefs.NUSACHOS.length);
        assertEquals("ari", Prefs.NUSACHOS[3]);
        assertEquals("Ari (Chabad)", Names.NUSACH_EN[3]);
        assertEquals("אר״י (חב״ד)", Names.NUSACH_HE[3]);
        Doc d = Doc.loadSync(ctx, "ari", "shacharis");
        assertNotNull(d);
        assertTrue(d.items.size() > 10);
        int notes = 0;
        for (Doc.Item it : d.items) {
            if (it.note) {
                notes++;
            }
        }
        assertTrue("Ari shacharis should have small-print notes, had " + notes, notes > 5);
    }

    @Test
    public void shemaCardIsAfterBrachosAndStaysInBrachos() {
        assertEquals("omer", Names.HOME_ID[3]);
        assertEquals("levana", Names.HOME_ID[4]);
        assertEquals("brachos", Names.HOME_ID[6]);
        assertEquals("b_hamita", Names.HOME_ID[Names.SHEMA]);
        assertEquals("Shema al Hamitah", Names.HOME_EN[Names.SHEMA]);
        assertEquals("קריאת שמע שעל המיטה", Names.HOME_HE[Names.SHEMA]);
        assertEquals("Sefiras HaOmer", Names.HOME_EN[Names.OMER]);
        assertEquals("ספירת העומר", Names.HOME_HE[Names.OMER]);
        assertEquals("Kiddush Levana", Names.HOME_EN[Names.LEVANA]);
        assertEquals("ברכת הלבנה", Names.HOME_HE[Names.LEVANA]);
        assertEquals("b_hamita", Names.HOME_DOC[Names.SHEMA]);
        assertEquals("b_hamita", Names.BRACHOS_DOC[Names.BRACHOS_DOC.length - 1]);
        int[] v = new Prefs(ctx).visibleHome();
        assertEquals(10, v.length);
        assertEquals(Names.SHEMA, v[7]);
    }

    @Test
    public void cannotHideTheLastHomeCard() {
        Prefs p = new Prefs(ctx);
        for (int i = 0; i < Names.HOME_ID.length - 1; i++) {
            assertTrue(p.homeShown(Names.HOME_ID[i], false));
        }
        String last = Names.HOME_ID[Names.HOME_ID.length - 1];
        assertEquals(1, p.visibleHome().length);
        assertFalse(p.homeShown(last, false));
        assertTrue(p.homeShown(last));
        assertEquals(1, p.visibleHome().length);
    }

    @Test
    public void homeOrderAndDigitsFollowVisibleCards() {
        Prefs p = new Prefs(ctx);
        p.homeShown("mincha", false);
        p.homeOrder(new String[] {"maariv", "shacharis", "bentching", "brachos", "b_hamita", "tehillim", "bookmarks", "mincha"});
        int[] v = p.visibleHome();
        assertEquals(Names.homeIndex("maariv"), v[0]);
        assertEquals(Names.homeIndex("shacharis"), v[1]);
        assertFalse(java.util.Arrays.toString(v).contains(String.valueOf(Names.homeIndex("mincha"))));
        HomeActivity h = home("list");
        // list: Now + visible cards. Digit 1 opens the first visible card (Maariv).
        h.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_1));
        h.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_1));
        SettingsD1Test.settle();
        android.content.Intent next = org.robolectric.Shadows.shadowOf(h).getNextStartedActivity();
        assertNotNull(next);
        assertEquals("maariv", next.getStringExtra("doc"));
    }

    @Test
    public void nowOpensShemaAtNightEvenIfTheCardIsHidden() {
        Luach.clockOverride = java.time.ZonedDateTime.of(2026, 11, 23, 21, 30, 0, 0, java.time.ZoneId.of("America/New_York"));
        prefs.homeShown("b_hamita", false);
        HomeActivity h = home("list");
        assertEquals(Names.SHEMA, h.luach.nowTefillah());
        // The Now card is the first row in the list.
        h.rowList.rows.get(0).performClick();
        SettingsD1Test.settle();
        android.content.Intent next = org.robolectric.Shadows.shadowOf(h).getNextStartedActivity();
        assertNotNull(next);
        assertEquals("b_hamita", next.getStringExtra("doc"));
    }

    @Test
    public void citySearchMatchesEnglishHebrewAndT9() {
        assertTrue(Cities.matches(Cities.of("brooklyn"), "2")); // B
        assertTrue(Cities.matches(Cities.of("brooklyn"), "27")); // BR
        assertFalse(Cities.matches(Cities.of("brooklyn"), "5")); // J/K/L
        assertTrue(Cities.matches(Cities.of("jerusalem"), "ירושלים"));
        assertTrue(Cities.matches(Cities.of("lakewood"), "lake"));
        assertEquals("brooklyn", Cities.nearest(40.64, -74.00).id);
        assertEquals("jerusalem", Cities.nearest(31.78, 35.22).id);
    }

    @Test
    public void aboutOkGoesBack() {
        AboutActivity a = Robolectric.buildActivity(AboutActivity.class, new Intent(ctx, AboutActivity.class)).setup().get();
        SettingsD1Test.settle();
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
        SettingsD1Test.settle();
        assertTrue(a.isFinishing());
        assertTrue(Str.CREDITS.contains("Nusach Ari"));
        assertTrue(Str.CREDITS.contains("Vilna Sofer"));
        assertTrue(Str.CREDITS.contains("PureFlip") || Str.aboutBody("en").contains("PureFlip"));
        assertFalse(Str.aboutBody("en").contains("KosherFlip"));
    }

    @Test
    public void hideNotesSkipsNoteParagraphs() throws Exception {
        prefs.nusach("ari");
        prefs.hideNotes(false);
        ReaderActivity r = Robolectric.buildActivity(ReaderActivity.class,
                new Intent(ctx, ReaderActivity.class).putExtra("doc", "shacharis")).setup().get();
        for (int i = 0; i < 100 && Doc.cached("ari", "shacharis") == null; i++) {
            try { Thread.sleep(20); } catch (InterruptedException ignored) {}
            ShadowLooper.idleMainLooper();
        }
        SettingsD1Test.settle();
        int all = visibleCount(r);
        prefs.hideNotes(true);
        r.rebuildForTest();
        SettingsD1Test.settle();
        int hidden = visibleCount(r);
        assertTrue("hide notes should drop paragraphs: " + all + " -> " + hidden, hidden < all);
    }

    @Test
    public void readingFontsAreFrankByDefaultAndSwitch() {
        assertEquals("frank", new Prefs(ctx).font());
        Ui.fonts(ctx);
        Ui.setReadingFont("frank");
        assertEquals(Ui.frank, Ui.reading());
        assertEquals(Ui.frankBold, Ui.readingBold());
        Ui.setReadingFont("vilna");
        assertNotNull(Ui.reading());
        assertNotNull(Ui.readingBold());
        assertFalse(Ui.reading() == Ui.frank);
        Ui.setReadingFont("david");
        assertNotNull(Ui.reading());
        assertFalse(Ui.reading() == Ui.frank);
    }

    private static java.time.ZonedDateTime ny(int y, int m, int d, int h, int min) {
        return java.time.ZonedDateTime.of(y, m, d, h, min, 0, 0, java.time.ZoneId.of("America/New_York"));
    }

    private boolean homeShows(HomeActivity h, int card) {
        for (int i = 0; i < h.shownForTest(); i++) {
            if (h.shownAtForTest(i) == card) {
                return true;
            }
        }
        return false;
    }

    @Test
    public void omerCardOnlyDuringOmerAndOnlyTodaysCountIsOpen() throws Exception {
        // 18 Nisan 5786 / 5 Apr 2026 midday: omer day 3. Ari now has Torah Ohr 1940 counts.
        Luach.clockOverride = ny(2026, 4, 5, 10, 0);
        for (String nusach : new String[] {"ashkenaz", "sefard", "edot", "ari"}) {
            prefs.nusach(nusach);
            assertTrue(nusach, new Luach(Cities.of("brooklyn"), false, Luach.clockOverride).isOmerDue());
            HomeActivity h = home("list");
            assertTrue(nusach + " shows omer card", homeShows(h, Names.OMER));
            assertFalse(nusach + " Now is not omer", h.luach.nowTefillah() == Names.OMER);
            h.finish();
            Doc d = Doc.loadSync(ctx, nusach, "maariv");
            java.util.Set<String> tags = Luach.current(prefs).active("maariv", nusach);
            assertTrue(tags.contains("omer3"));
            int open = 0, folded = 0;
            for (Doc.Item it : d.items) {
                if (it.cond == null) continue;
                boolean isDay = false;
                for (String c : it.cond) {
                    if (c.startsWith("omer") && c.length() > 4) isDay = true;
                }
                if (!isDay) continue;
                if (it.activeIn(tags)) open++; else folded++;
            }
            assertTrue(nusach + " today's count open: " + open, open > 0);
            assertTrue(nusach + " other days folded: " + folded, folded > 40);
        }
        Luach.clockOverride = ny(2026, 1, 12, 12, 0); // not omer
        prefs.nusach("ashkenaz");
        HomeActivity out = home("list");
        assertFalse("outside omer, no card", homeShows(out, Names.OMER));
        out.finish();
    }

    @Test
    public void levanaCardAnyHourOnAWindowDayAndHiddenOutside() {
        // 13 Teves 5786 / 2 Jan 2026 noon: inside the 3-day window, midday must show the card.
        Luach.clockOverride = ny(2026, 1, 2, 12, 0);
        prefs.nusach("ashkenaz");
        Luach l = Luach.current(prefs);
        assertTrue("midday window day", l.isLavanaDue("ashkenaz"));
        assertTrue(l.active("maariv", "ashkenaz").contains("levana"));
        HomeActivity h = home("list");
        assertTrue(homeShows(h, Names.LEVANA));
        assertFalse(h.luach.nowTefillah() == Names.LEVANA);
        h.finish();

        prefs.nusach("edot");
        HomeActivity he = home("list");
        assertTrue("edot has levana text", homeShows(he, Names.LEVANA));
        he.finish();

        prefs.nusach("sefard");
        HomeActivity hs = home("list");
        assertTrue("sefard has Torat Emet levana text", homeShows(hs, Names.LEVANA));
        hs.finish();
        prefs.nusach("ari");
        HomeActivity ha = home("list");
        assertFalse("Ari Torah Ohr levana is incomplete (page 187 empty)", homeShows(ha, Names.LEVANA));
        ha.finish();

        Luach.clockOverride = ny(2026, 1, 12, 12, 0); // after sof zman
        prefs.nusach("ashkenaz");
        Luach out = Luach.current(prefs);
        assertFalse(out.isLavanaDue("ashkenaz"));
        assertFalse(out.active("maariv", "ashkenaz").contains("levana"));
        HomeActivity ho = home("list");
        assertFalse(homeShows(ho, Names.LEVANA));
        ho.finish();
    }

    @Test
    public void hallelWholeVsHalfMatchesEachNusach() throws Exception {
        // Rosh Chodesh 1 Shevat 5786 / 19 Jan 2026: Ashkenaz and Sefard half; Edot section open, no guessed hallelw.
        Luach.clockOverride = ny(2026, 1, 19, 12, 0);
        prefs.nusach("ashkenaz");
        java.util.Set<String> a = Luach.current(prefs).active("shacharis", "ashkenaz");
        assertTrue(a.contains("hallel"));
        assertTrue(a.contains("rc"));
        assertFalse("ashkenaz RC is half", a.contains("hallelw"));
        assertTrue("ashkenaz RC shows the skip instruction", a.contains("hallelh"));
        Doc da = Doc.loadSync(ctx, "ashkenaz", "shacharis");
        int[] ra = Doc.sectionRange(da, "hallel");
        assertNotNull(ra);
        int halfHidden = 0, present = 0;
        for (int i = ra[0]; i < ra[1]; i++) {
            Doc.Item it = da.items.get(i);
            if (it.cond != null) {
                for (String c : it.cond) {
                    if ("hallelw".equals(c)) {
                        present++;
                        if (!it.activeIn(a)) halfHidden++;
                    }
                }
            }
        }
        assertTrue("ashkenaz has tagged whole-only pesukim", present > 0);
        assertEquals(present, halfHidden);

        prefs.nusach("sefard");
        java.util.Set<String> sfd = Luach.current(prefs).active("shacharis", "sefard");
        assertTrue(sfd.contains("hallel"));
        assertFalse("sefard RC is half (Torat Emet)", sfd.contains("hallelw"));
        assertTrue(sfd.contains("hallelh"));

        prefs.nusach("edot");
        java.util.Set<String> e = Luach.current(prefs).active("shacharis", "edot");
        assertTrue(e.contains("hallel"));
        assertFalse("edot does not list whole/half days", e.contains("hallelw"));

        prefs.nusach("ari");
        assertFalse(Luach.current(prefs).active("shacharis", "ari").contains("hallel"));

        // Chanukah 26 Kislev 5787 / 6 Dec 2026: Ashkenaz and Sefard whole.
        Luach.clockOverride = ny(2026, 12, 6, 12, 0);
        prefs.nusach("ashkenaz");
        java.util.Set<String> ch = Luach.current(prefs).active("shacharis", "ashkenaz");
        assertTrue(ch.contains("chan"));
        assertTrue(ch.contains("hallel"));
        assertTrue("ashkenaz Chanukah is whole", ch.contains("hallelw"));
        assertFalse("skip instruction hidden on whole Hallel", ch.contains("hallelh"));
        prefs.nusach("sefard");
        java.util.Set<String> sfdChan = Luach.current(prefs).active("shacharis", "sefard");
        assertTrue(sfdChan.contains("hallelw"));
        assertFalse(sfdChan.contains("hallelh"));

        // Chol Hamoed Pesach 18 Nisan 5786 / 5 Apr 2026: half for Ashkenaz and Sefard.
        Luach.clockOverride = ny(2026, 4, 5, 12, 0);
        prefs.nusach("ashkenaz");
        java.util.Set<String> pess = Luach.current(prefs).active("shacharis", "ashkenaz");
        assertTrue(pess.contains("hallel"));
        assertFalse("ashkenaz CH Pesach is half", pess.contains("hallelw"));
        prefs.nusach("sefard");
        assertFalse(Luach.current(prefs).active("shacharis", "sefard").contains("hallelw"));

        // Chol Hamoed Succos 17 Tishrei 5787 / 28 Sep 2026: whole.
        Luach.clockOverride = ny(2026, 9, 28, 12, 0);
        prefs.nusach("ashkenaz");
        java.util.Set<String> suk = Luach.current(prefs).active("shacharis", "ashkenaz");
        assertTrue(suk.contains("hallel"));
        assertTrue("ashkenaz CH Succos is whole", suk.contains("hallelw"));
        prefs.nusach("sefard");
        assertTrue(Luach.current(prefs).active("shacharis", "sefard").contains("hallelw"));

        // Plain weekday 12 Jan 2026: no Hallel.
        Luach.clockOverride = ny(2026, 1, 12, 12, 0);
        prefs.nusach("ashkenaz");
        assertFalse(Luach.current(prefs).active("shacharis", "ashkenaz").contains("hallel"));
    }


    @Test
    public void homeEnglishNamesFitAndLastRowStaysAboveTheBar() {
        Luach.clockOverride = ny(2026, 1, 2, 12, 0);
        prefs.lang("en");
        prefs.layout("list");
        prefs.nusach("ashkenaz");
        HomeActivity h = home("list");
        java.util.Set<String> seen = new java.util.HashSet<>();
        snapAndCollect(h.getWindow().getDecorView(), seen);
        for (String name : new String[] {"Kiddush Levana", "Birkas Hamazon", "קריאת שמע שעל המיטה", "ברכת הלבנה"}) {
            assertTrue("missing " + name + " in " + seen, seen.contains(name));
        }
        boolean nowOk = false;
        for (String t : seen) {
            if (t.startsWith("Now · ")) {
                nowOk = t.equals("Now · Shacharis");
            }
        }
        assertTrue("Now card English was cut: " + seen, nowOk);
        assertTrue("Now card Hebrew start: " + seen, seen.contains("עכשיו · שחרית"));

        View bar = (View) h.barOk.getParent();
        int[] bl = new int[2];
        bar.getLocationInWindow(bl);
        int[] bodyLoc = new int[2];
        h.body.getLocationInWindow(bodyLoc);
        assertTrue("body overlaps bar: bodyBottom=" + (bodyLoc[1] + h.body.getHeight()) + " bar=" + bl[1],
                bodyLoc[1] + h.body.getHeight() <= bl[1] + 1);
        h.finish();
    }

    private static void snapAndCollect(View v, java.util.Set<String> out) {
        if (v instanceof Line) {
            Line line = (Line) v;
            line.snapToRest();
            String t = line.getText().toString();
            out.add(t);
            if (t.startsWith("Now · ") || t.equals("Kiddush Levana") || t.equals("Birkas Hamazon")
                    || t.equals("Sefiras HaOmer") || t.equals("Shema al Hamitah")) {
                float avail = line.getWidth() - line.getCompoundPaddingLeft() - line.getCompoundPaddingRight();
                float need = line.getPaint().measureText(t);
                org.junit.Assert.assertTrue(t + " is cut (need " + need + " avail " + avail + ")",
                        need <= avail + 0.5f || line.scrolls());
                // "Not cut" means the laid-out text is the full string; ellipsis may still
                // paint at rest only when the line is actually wider than its box, in which
                // case it must be allowed to marquee (always / focused).
                if (need > avail + 0.5f) {
                    // Long names may marquee; the short required names should have fit.
                    org.junit.Assert.assertFalse(t + " should fit without marquee",
                            t.equals("Kiddush Levana") || t.equals("Birkas Hamazon") || t.equals("Now · Shacharis"));
                }
            }
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                snapAndCollect(g.getChildAt(i), out);
            }
        }
    }

            private static int visibleCount(ReaderActivity r) {
        try {
            java.lang.reflect.Field f = ReaderActivity.class.getDeclaredField("vis");
            f.setAccessible(true);
            return ((java.util.List<?>) f.get(r)).size();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
