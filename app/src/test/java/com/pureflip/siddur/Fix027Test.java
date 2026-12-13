package com.pureflip.siddur;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowLooper;

/** 0.2.7 fixes from the 0.2.6 phone test. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class Fix027Test {
    private Context ctx;
    private Prefs prefs;

    @Before
    public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        prefs = new Prefs(ctx);
        prefs.setSetupDone();
        prefs.theme("lavender");
        prefs.lang("en");
        prefs.layout("list");
        prefs.nusach("edot");
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false);
    }

    private void settle() {
        for (int i = 0; i < 25; i++) {
            ShadowLooper.idleMainLooper();
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
        }
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
    }

    private void key(BaseActivity a, int code) {
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        settle();
    }

    private <T extends BaseActivity> T open(Class<T> c, Intent i) {
        T a = Robolectric.buildActivity(c, i).setup().get();
        settle();
        return a;
    }

    private ReaderActivity reader(String doc) {
        Intent i = new Intent(ctx, ReaderActivity.class);
        i.putExtra("doc", doc);
        i.putExtra("nusach", prefs.nusach());
        ReaderActivity r = open(ReaderActivity.class, i);
        // The text loads on a background thread when it is not cached yet.
        for (int w = 0; w < 100 && org.robolectric.util.ReflectionHelpers.getField(r, "d") == null; w++) {
            try {
                Thread.sleep(20);
            } catch (InterruptedException ignored) {
            }
            ShadowLooper.idleMainLooper();
        }
        settle();
        if (r.popup != null && r.popup.isShowing()) {
            key(r, KeyEvent.KEYCODE_DPAD_DOWN);
            key(r, KeyEvent.KEYCODE_DPAD_CENTER); // from the start
        }
        return r;
    }

    private static void collect(View v, List<String> out) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private static List<String> texts(BaseActivity a) {
        List<String> out = new ArrayList<>();
        collect(a.getWindow().getDecorView(), out);
        return out;
    }

    private static boolean has(List<String> l, String s) {
        for (String t : l) if (t.contains(s)) return true;
        return false;
    }

    @Test
    public void hebrewUiLabels() {
        assertEquals("אישור", Str.get("he", "ok"));
        assertEquals("OK", Str.get("en", "ok"));
        assertEquals("תפריט", Str.get("he", "menu"));
        assertEquals("תהלים", Str.get("he", "tehillim"));
        assertEquals("סימנים", Str.get("he", "bookmarks"));
        assertEquals("Brachos achronos", Str.get("en", "b_achrona"));
        prefs.lang("he");
        HomeActivity h = open(HomeActivity.class, new Intent(ctx, HomeActivity.class));
        List<String> t = texts(h);
        assertEquals("תפריט", h.barLeft.getText().toString());
        assertEquals("אישור", h.barOk.getText().toString());
        assertFalse("numeric date in Hebrew home", has(t, "12/") || has(t, "/13"));
        assertTrue(has(t, "יום "));
        assertFalse(has(t, "תהילים"));
        assertFalse(has(t, "סימניות"));
        h.finish();

        SettingsActivity s = open(SettingsActivity.class, new Intent(ctx, SettingsActivity.class));
        List<String> st = texts(s);
        assertFalse(has(st, "Display"));
        assertFalse(has(st, "General"));
        assertTrue(has(st, "תצוגה"));
        s.finish();
    }

    @Test
    public void englishHomeKeepsItsDate() {
        HomeActivity h = open(HomeActivity.class, new Intent(ctx, HomeActivity.class));
        assertTrue(has(texts(h), ", "));
        h.finish();
    }

    @Test
    public void leftKeyHiddenWhileMenusAreOpen() {
        HomeActivity h = open(HomeActivity.class, new Intent(ctx, HomeActivity.class));
        key(h, KeyEvent.KEYCODE_MENU);
        assertTrue(h.popup.isShowing());
        assertFalse(h.barLeft.getVisibility() == View.VISIBLE);
        assertEquals("Back", h.barRight.getText().toString());
        key(h, KeyEvent.KEYCODE_BACK);
        assertTrue(h.barLeft.getVisibility() == View.VISIBLE);
        assertEquals("Menu", h.barLeft.getText().toString());
        h.finish();

        ReaderActivity r = reader("shacharis");
        key(r, KeyEvent.KEYCODE_MENU);
        assertTrue(r.popup.isShowing());
        assertFalse(r.barLeft.getVisibility() == View.VISIBLE);
        assertEquals("Back", r.barRight.getText().toString());
        key(r, KeyEvent.KEYCODE_DPAD_CENTER); // Sections
        assertTrue(r.popup.isShowing());
        assertFalse(r.barLeft.getVisibility() == View.VISIBLE);
        key(r, KeyEvent.KEYCODE_BACK);
        assertTrue(r.barLeft.getVisibility() == View.VISIBLE);
        assertEquals("Menu", r.barLeft.getText().toString());
        r.finish();
    }

    @Test
    public void aboutTitleAndHelp() {
        AboutActivity a = open(AboutActivity.class, new Intent(ctx, AboutActivity.class));
        List<String> t = texts(a);
        assertTrue(has(t, "PureFlip Siddur"));
        assertFalse(has(t, "סידור"));
        a.finish();
        assertTrue(Help.item("en", "about") != null);
        assertTrue(Help.item("he", "about") != null);
    }

    @Test
    public void yahrzeitAddShowsDefaults() {
        YahrzeitEditActivity y = open(YahrzeitEditActivity.class, new Intent(ctx, YahrzeitEditActivity.class));
        List<String> t = texts(y);
        assertTrue(has(t, "בן"));
        assertTrue(has(t, "Not set"));
        y.finish();
    }

    @Test
    public void gershayimNormalisedForDisplayOnly() {
        assertEquals("ק\u05F4ש וברכותיה", Doc.gershayim("ק\"ש וברכותיה"));
        assertEquals("דר\u05F3 ישמעאל", Doc.gershayim("דר' ישמעאל"));
        assertEquals("plain \" quote", Doc.gershayim("plain \" quote"));
        assertEquals("הלל", Doc.gershayim("הלל"));
    }

    @Test
    public void hallelHiddenFromSectionsWhenNotSaid() {
        ReaderActivity r = reader("shacharis");
        key(r, KeyEvent.KEYCODE_MENU);
        key(r, KeyEvent.KEYCODE_DPAD_CENTER);
        List<String> seen = new ArrayList<>();
        for (int k = 0; k < 40; k++) {
            seen.add(textOf(r.getWindow().getDecorView().findFocus()));
            key(r, KeyEvent.KEYCODE_DPAD_DOWN);
        }
        boolean vidui = false;
        for (String s : seen) {
            assertFalse("Hallel listed: " + s, s.trim().equals("הלל"));
            if (s.contains("וידוי")) vidui = true;
        }
        assertTrue(vidui);
        r.finish();
    }

    private static String textOf(View v) {
        if (v == null) return "";
        if (v instanceof TextView) return ((TextView) v).getText().toString();
        if (v instanceof ViewGroup) {
            StringBuilder sb = new StringBuilder();
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) sb.append(textOf(g.getChildAt(i)));
            return sb.toString();
        }
        return "";
    }

    @Test
    public void leftRightSkipNestedSectionsAtSameStart() {
        ReaderActivity r = reader("shacharis");
        List<String> stops = new ArrayList<>();
        stops.add(topText(r));
        for (int k = 0; k < 10; k++) {
            key(r, KeyEvent.KEYCODE_DPAD_LEFT);
            stops.add(topText(r));
        }
        // every Left must land somewhere new on screen
        for (int i = 1; i < stops.size(); i++) {
            assertFalse("Left did not move: " + stops, stops.get(i).equals(stops.get(i - 1)));
        }
        r.finish();
    }

    private String topText(ReaderActivity r) {
        StringBuilder sb = new StringBuilder();
        for (String t : texts(r)) sb.append(t).append('|');
        return sb.toString();
    }

    private String progress(ReaderActivity r) {
        for (String t : texts(r)) {
            if (t.matches("\\d+ / \\d+")) return t;
        }
        return "?";
    }

    @Test
    public void pageDownAndUpMoveThroughReader() {
        ReaderActivity r = reader("shacharis");
        String start = topText(r);
        for (int k = 0; k < 6; k++) key(r, KeyEvent.KEYCODE_PAGE_DOWN);
        String after = topText(r);
        assertFalse(start.equals(after));
        for (int k = 0; k < 6; k++) key(r, KeyEvent.KEYCODE_PAGE_UP);
        assertEquals(start, topText(r));
        r.finish();
    }

    @Test
    public void hebrewHelpNamesTheCentreKeyIshur() {
        for (String k : new String[] {"help_autoScroll", "helpPage_nav", "helpPage_reader", "helpPage_reminders"}) {
            String he = Str.get("he", k);
            assertFalse(k + ": " + he, he.contains("OK"));
            assertTrue(k + ": " + he, he.contains("אישור"));
            assertTrue(k, Str.get("en", k).contains("OK"));
        }
        prefs.lang("he");
        HelpActivity h = open(HelpActivity.class, new Intent(ctx, HelpActivity.class));
        List<String> all = new ArrayList<>(texts(h));
        for (int k = 0; k < 10; k++) {
            key(h, KeyEvent.KEYCODE_DPAD_DOWN);
            all.addAll(texts(h));
        }
        for (String t : all) assertFalse("OK in Hebrew help: " + t, t.contains("OK"));
        assertTrue(has(all, "אישור"));
        h.finish();
    }

    @Test
    public void sectionsPopupRightKeySaysBack() {
        for (String lang : new String[] {"en", "he"}) {
            prefs.lang(lang);
            ReaderActivity r = reader("shacharis");
            key(r, KeyEvent.KEYCODE_MENU);
            key(r, KeyEvent.KEYCODE_DPAD_CENTER); // Sections
            assertTrue(r.popup.isShowing());
            assertEquals(Str.get(lang, "back"), r.barRight.getText().toString());
            key(r, KeyEvent.KEYCODE_BACK);
            assertFalse(r.popup.isShowing());
            assertEquals(Str.get(lang, "menu"), r.barLeft.getText().toString());
            r.finish();
        }
    }

    /** After every section jump the heading must be the first thing in the list, exactly at its top. */
    private void assertHeadingAtTop(ReaderActivity r, String where) {
        android.widget.ListView lv = (android.widget.ListView) org.robolectric.util.ReflectionHelpers.getField(r, "list");
        int cur = org.robolectric.util.ReflectionHelpers.getField(r, "cur");
        if (!lv.canScrollVertically(1)) return; // near the end the list cannot scroll further
        View v = lv.getChildAt(cur - lv.getFirstVisiblePosition());
        assertEquals(where + ": heading top", 0, v.getTop());
        if (cur > lv.getFirstVisiblePosition()) {
            // the paragraph before may be the "first visible" item only if it ends exactly at the top edge
            View prev = lv.getChildAt(cur - lv.getFirstVisiblePosition() - 1);
            assertTrue(where + ": previous paragraph shows below the top: bottom " + prev.getBottom(), prev.getBottom() <= 0);
        }
    }

    @Test
    public void sectionJumpsLandTheHeadingAtTheTop() {
        for (String nusach : new String[] {"edot", "sefard", "ashkenaz", "ari"}) {
            prefs.nusach(nusach);
            for (String doc : new String[] {"shacharis", "mincha", "maariv"}) {
                ReaderActivity r = reader(doc);
                for (int k = 0; k < 25; k++) {
                    key(r, KeyEvent.KEYCODE_DPAD_LEFT);
                    assertHeadingAtTop(r, nusach + " " + doc + " Left " + k);
                }
                for (int k = 0; k < 25; k++) {
                    key(r, KeyEvent.KEYCODE_DPAD_RIGHT);
                    assertHeadingAtTop(r, nusach + " " + doc + " Right " + k);
                }
                // jumps from the Sections list
                for (int pick = 0; pick < 12; pick++) {
                    key(r, KeyEvent.KEYCODE_MENU);
                    key(r, KeyEvent.KEYCODE_DPAD_CENTER);
                    for (int d = 0; d < pick; d++) key(r, KeyEvent.KEYCODE_DPAD_DOWN);
                    key(r, KeyEvent.KEYCODE_DPAD_CENTER);
                    assertHeadingAtTop(r, nusach + " " + doc + " Sections " + pick);
                }
                r.finish();
            }
        }
    }
}
