package com.pureflip.siddur;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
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

/** 0.2.1: the key that opened a popup closes it again, one-line labels scroll, themes come in two groups. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class PopupAgainMarqueeTest {
    private Context ctx;
    private Prefs prefs;

    @Before
    public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        prefs = new Prefs(ctx);
        prefs.setSetupDone();
        prefs.lang("en");
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false);
    }

    private static void settle() {
        SettingsD1Test.settle();
    }

    private static void key(BaseActivity a, int code) {
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        settle();
    }

    private SettingsActivity settings() {
        SettingsActivity a = Robolectric.buildActivity(SettingsActivity.class, new Intent(ctx, SettingsActivity.class)).setup().get();
        settle();
        return a;
    }

    private static int focusedRow(SettingsActivity a) {
        return a.rows.indexOf(a.getWindow().getDecorView().findFocus());
    }

    private ReaderActivity reader() throws Exception {
        ReaderActivity r = Robolectric.buildActivity(ReaderActivity.class, new Intent(ctx, ReaderActivity.class).putExtra("doc", "mincha")).setup().get();
        for (int i = 0; i < 100 && Doc.cached(prefs.nusach(), "mincha") == null; i++) {
            Thread.sleep(20);
            ShadowLooper.idleMainLooper();
        }
        settle();
        return r;
    }

    // ------------------------------------------------------------------ press again to close

    @Test
    public void okOpensSettingsPickerAndOkAgainClosesItUnchanged() {
        String[] keys = {"layout", "theme", "fontSize", "tefillahFont", "nusach", "city"};
        for (int k = 0; k < keys.length; k++) {
            SettingsActivity a = settings();
            int row = -1;
            for (int i = 0; i < a.rows.size(); i++) {
                if (keys[k].equals(a.rows.get(i).key)) {
                    row = i;
                    break;
                }
            }
            while (focusedRow(a) != row) {
                key(a, KeyEvent.KEYCODE_DPAD_DOWN);
            }
            String before = prefs.layout() + prefs.theme() + prefs.size() + prefs.font() + prefs.nusach() + prefs.city();
            key(a, KeyEvent.KEYCODE_DPAD_CENTER);
            assertTrue(keys[k], a.choice().isShowing());
            key(a, KeyEvent.KEYCODE_DPAD_CENTER); // same key again, on the option it opened on
            if ("theme".equals(keys[k])) {
                // First OK opened Light/Dark; the second OK opens that group's short list.
                settle();
                assertTrue("theme drills into the group", a.choice().isShowing());
                assertEquals(Pal.LIGHT.length, a.choice().rows.size());
                key(a, KeyEvent.KEYCODE_DPAD_CENTER); // OK on the current theme closes
            }
            assertFalse(keys[k], a.choice().isShowing());
            assertEquals(keys[k], before, prefs.layout() + prefs.theme() + prefs.size() + prefs.font() + prefs.nusach() + prefs.city());
            assertEquals(keys[k], row, focusedRow(a));
            assertEquals(Str.get(a.lang, "back"), a.barRight.getText().toString());
            assertFalse(a.isFinishing());
        }
    }

    @Test
    public void okOnAnotherOptionStillPicksIt() {
        SettingsActivity a = settings();
        key(a, KeyEvent.KEYCODE_DPAD_CENTER); // Layout
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertFalse(a.choice().isShowing());
        assertEquals(Prefs.LAYOUTS[2], prefs.layout());
    }

    @Test
    public void okWithNothingFocusedClosesThePicker() {
        SettingsActivity a = settings();
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        View f = a.getWindow().getDecorView().findFocus();
        assertTrue(a.choice().rows.contains(f));
        f.clearFocus();
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertFalse(a.choice().isShowing());
        assertEquals("list", prefs.layout());
    }

    @Test
    public void softKeysCloseTheSettingsPicker() {
        for (int code : new int[] {KeyEvent.KEYCODE_SOFT_LEFT, KeyEvent.KEYCODE_SOFT_RIGHT, KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BACK}) {
            SettingsActivity a = settings();
            key(a, KeyEvent.KEYCODE_DPAD_CENTER);
            assertTrue(a.choice().isShowing());
            key(a, code);
            assertFalse("key " + code, a.choice().isShowing());
            assertFalse("key " + code, a.isFinishing());
        }
    }

    @Test
    public void okUpLeftOverFromOpeningDoesNotPick() {
        SettingsActivity a = settings();
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        key(a, KeyEvent.KEYCODE_DPAD_UP);
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER)); // no matching down
        settle();
        assertTrue(a.choice().isShowing());
        assertEquals("list", prefs.layout());
    }

    @Test
    public void readerMenuKeyAgainClosesTheMenu() throws Exception {
        for (int code : new int[] {KeyEvent.KEYCODE_SOFT_LEFT, KeyEvent.KEYCODE_MENU}) {
            ReaderActivity r = reader();
            key(r, code);
            assertNotNull(r.popup);
            assertTrue(r.popup.isShowing());
            key(r, code);
            assertFalse(r.popup.isShowing());
            assertFalse(r.isFinishing());
        }
    }

    @Test
    public void readerTextSizeOkOnCurrentSizeJustCloses() throws Exception {
        ReaderActivity r = reader();
        key(r, KeyEvent.KEYCODE_SOFT_LEFT);
        key(r, KeyEvent.KEYCODE_DPAD_DOWN);
        key(r, KeyEvent.KEYCODE_DPAD_DOWN); // Font size
        key(r, KeyEvent.KEYCODE_DPAD_CENTER);
        Popup sizes = r.popup;
        assertTrue(sizes.isShowing());
        String was = prefs.size();
        key(r, KeyEvent.KEYCODE_DPAD_CENTER); // opens on the current size
        assertFalse(sizes.isShowing());
        assertEquals(was, prefs.size());
        assertFalse(r.isFinishing());
    }

    // ------------------------------------------------------------------ themes

    @Test
    public void themePickerIsTwoStepLightAndDark() {
        for (String lang : new String[] {"en", "he"}) {
            prefs.lang(lang);
            prefs.theme("forest"); // light
            SettingsActivity a = settings();
            key(a, KeyEvent.KEYCODE_DPAD_DOWN);
            key(a, KeyEvent.KEYCODE_DPAD_CENTER);
            ChoicePopup p = a.choice();
            assertEquals(2, p.rows.size());
            assertEquals("en".equals(lang) ? "Light" : "בהיר", p.rows.get(0).label().toString());
            assertEquals("en".equals(lang) ? "Dark" : "כהה", p.rows.get(1).label().toString());
            assertEquals(0, p.checked()); // current theme is in Light
            // OK on the already-selected group opens that short list (does not close)
            p.pick(0);
            settle();
            p = a.choice();
            assertTrue(p.isShowing());
            assertEquals(Pal.LIGHT.length, p.rows.size());
            for (int i = 0; i < Pal.LIGHT.length; i++) {
                assertEquals(Str.get(lang, "t_" + Pal.LIGHT[i]), p.rows.get(i).label().toString());
                assertNull(p.heads.get(i)); // no group header in the short list
            }
            if ("en".equals(lang)) {
                assertEquals("White", p.rows.get(0).label().toString());
            }
            // Back returns to Light / Dark
            key(a, KeyEvent.KEYCODE_BACK);
            settle();
            p = a.choice();
            assertTrue(p.isShowing());
            assertEquals(2, p.rows.size());
            // Back from Light / Dark closes
            key(a, KeyEvent.KEYCODE_BACK);
            settle();
            assertFalse(a.choice().isShowing());
            assertFalse(a.isFinishing());
        }
    }

    @Test
    public void themePickerFitsAboveTheBar() {
        SettingsActivity a = settings();
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        ChoicePopup p = a.choice();
        View card = (View) p.rows.get(0).getParent().getParent().getParent();
        int[] loc = new int[2];
        card.getLocationInWindow(loc);
        int[] bl = new int[2];
        ((View) a.barOk.getParent()).getLocationInWindow(bl);
        assertTrue(loc[1] >= 0);
        assertTrue(loc[1] + card.getHeight() <= bl[1]);
    }

    @Test
    public void focusedThemeRowAndItsHeaderAreFullyInView() {
        SettingsActivity a = settings();
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        // Light / Dark, then each short list: every row must fit with no scrolling.
        int[] groups = {0, 1};
        for (int g : groups) {
            ChoicePopup p = a.choice();
            p.pick(g);
            settle();
            p = a.choice();
            int n = g == 0 ? Pal.LIGHT.length : Pal.DARK.length;
            assertEquals(n, p.rows.size());
            View row0 = p.rows.get(0);
            View scroll = (View) row0.getParent().getParent();
            int content = 0;
            for (int i = 0; i < p.rows.size(); i++) {
                View row = p.rows.get(i);
                assertTrue("row " + g + "/" + i + " top", row.getTop() >= (scroll instanceof SmoothScroll ? ((SmoothScroll) scroll).endScrollY() : scroll.getScrollY()));
                assertTrue("row " + g + "/" + i + " bottom", row.getBottom() <= (scroll instanceof SmoothScroll ? ((SmoothScroll) scroll).endScrollY() : scroll.getScrollY()) + scroll.getHeight());
                assertNull(p.heads.get(i));
                content = Math.max(content, row.getBottom());
            }
            assertTrue("short list should not need to scroll, content=" + content + " view=" + scroll.getHeight(),
                    content <= scroll.getHeight());
            key(a, KeyEvent.KEYCODE_BACK);
            settle();
        }
    }

    // ------------------------------------------------------------------ one-line labels scroll

    @Test
    public void nowCardScrollsAndFocusedRowsScroll() {
        prefs.layout("list");
        HomeActivity h = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        settle();
        int lines = 0;
        View now = null;
        for (View v : all(h.getWindow().getDecorView())) {
            if (v instanceof Line && ((Line) v).getText().toString().startsWith("Now")) {
                now = v;
            }
            if (v instanceof Line) {
                lines++;
            }
        }
        assertTrue(lines > 0);
        assertNotNull(now);
        assertTrue(((Line) now).scrolls());
        assertEquals(TextUtils.TruncateAt.END, ((Line) now).getEllipsize()); // "…" while it waits
        // the Now card keeps scrolling after focus moves on
        key(h, KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue(((Line) now).scrolls());
    }

    @Test
    public void settingsRowLabelScrollsOnlyWhileFocused() {
        SettingsActivity a = settings();
        Line l0 = (Line) a.rows.get(0).label;
        Line l1 = (Line) a.rows.get(1).label;
        assertTrue(l0.scrolls());
        assertFalse(l1.scrolls());
        assertEquals(TextUtils.TruncateAt.END, l1.getEllipsize());
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        assertFalse(l0.scrolls());
        assertTrue(l1.scrolls());
    }

    static java.util.List<View> all(View v) {
        java.util.List<View> out = new java.util.ArrayList<>();
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                out.addAll(all(g.getChildAt(i)));
            }
        }
        return out;
    }
}
