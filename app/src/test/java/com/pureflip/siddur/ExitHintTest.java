package com.pureflip.siddur;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Rect;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.View;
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

/** Home: Back shows "Press again to exit"; Back again within 2 s exits; other screens go back as before. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class ExitHintTest {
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

    private static void key(BaseActivity a, int code) {
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        ShadowLooper.idleMainLooper();
    }

    private HomeActivity home(String layout) {
        prefs.layout(layout);
        HomeActivity h = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();
        return h;
    }

    @Test
    public void backTwiceExitsOnEveryLayout() {
        for (String layout : Prefs.LAYOUTS) {
            for (int code : new int[] {KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_SOFT_RIGHT}) {
                HomeActivity h = home(layout);
                key(h, code);
                assertFalse(layout, h.isFinishing());
                assertNotNull(h.exitHint);
                assertTrue(h.exitHint.isShowing());
                assertEquals("Press again to exit", h.exitHint.view().getText().toString());
                ShadowLooper.idleMainLooper(1000, TimeUnit.MILLISECONDS);
                key(h, code);
                assertTrue(layout + " " + code, h.isFinishing());
            }
        }
    }

    @Test
    public void hintFadesAfterTwoSecondsAndBackStartsOver() {
        HomeActivity h = home("list");
        key(h, KeyEvent.KEYCODE_BACK);
        assertTrue(h.exitHint.isShowing());
        ShadowLooper.idleMainLooper(ExitHint.WINDOW_MS + 400, TimeUnit.MILLISECONDS);
        assertFalse(h.exitHint.isShowing());
        assertNull(h.exitHint.view().getParent());
        assertEquals(0, h.exitHint.reservedPx());
        key(h, KeyEvent.KEYCODE_BACK); // a fresh first press: shows the hint again, doesn't exit
        assertFalse(h.isFinishing());
        assertTrue(h.exitHint.isShowing());
    }

    @Test
    public void otherKeyClosesHintAndStillWorks() {
        HomeActivity h = home("list");
        View before = h.getWindow().getDecorView().findFocus();
        key(h, KeyEvent.KEYCODE_BACK);
        key(h, KeyEvent.KEYCODE_DPAD_DOWN);
        assertFalse(h.exitHint.isShowing());
        assertTrue(before != h.getWindow().getDecorView().findFocus()); // the Down still moved
        key(h, KeyEvent.KEYCODE_BACK); // starts over
        assertFalse(h.isFinishing());
        assertTrue(h.exitHint.isShowing());
    }

    @Test
    public void hintIsHebrewInHebrewAndSitsAboveTheBar() {
        prefs.lang("he");
        HomeActivity h = home("list");
        key(h, KeyEvent.KEYCODE_BACK);
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS);
        View v = h.exitHint.view();
        assertEquals("לחץ שוב ליציאה", h.exitHint.view().getText().toString());
        assertFalse(v.isFocusable());
        int[] loc = new int[2];
        v.getLocationInWindow(loc);
        int[] bl = new int[2];
        ((View) h.barOk.getParent()).getLocationInWindow(bl);
        assertTrue(loc[1] + v.getHeight() <= bl[1]);
        assertTrue(loc[0] >= 0 && loc[0] + v.getWidth() <= h.getWindow().getDecorView().getWidth());
    }

    @Test
    public void hintDoesNotCoverHomeContent() {
        for (String layout : Prefs.LAYOUTS) {
            for (String lang : new String[] {"en", "he"}) {
                ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
                prefs = new Prefs(ctx);
                prefs.setSetupDone();
                prefs.lang(lang);
                HomeActivity h = home(layout);
                key(h, KeyEvent.KEYCODE_BACK);
                // Do not settle() here: that runs delayed tasks and would fire the 2 s hide.
                ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
                TextView card = h.exitHint.view();
                assertTrue(layout + " " + lang, h.exitHint.isShowing());
                assertTrue(layout + " " + lang, h.exitHint.reservedPx() > 0);

                Rect hint = visible(card);
                assertFalse(layout + " " + lang + " hint not visible", hint.isEmpty());
                View bar = (View) h.barOk.getParent();
                Rect barR = visible(bar);
                assertTrue(layout + " " + lang + " above bar: " + hint + " " + barR, hint.bottom <= barR.top);

                // The one line must sit fully inside the card (Hebrew is the longer string).
                float tw = card.getPaint().measureText(card.getText().toString());
                assertTrue(layout + " " + lang + " text clipped",
                        tw <= card.getWidth() - card.getPaddingLeft() - card.getPaddingRight() + 0.5f);
                assertTrue(layout + " " + lang,
                        card.getLeft() >= 0 && card.getRight() <= h.getWindow().getDecorView().getWidth());

                ArrayList<View> focusables = new ArrayList<>();
                h.body.addFocusables(focusables, View.FOCUS_DOWN, View.FOCUSABLES_ALL);
                assertFalse(layout + " " + lang + " no rows", focusables.isEmpty());
                for (View row : focusables) {
                    Rect vis = new Rect();
                    if (!row.getGlobalVisibleRect(vis)) {
                        continue; // scrolled off: clipped, not drawn under the card
                    }
                    assertFalse(layout + " " + lang + " overlap " + vis + " vs " + hint,
                            Rect.intersects(vis, hint));
                }
            }
        }
    }

    @Test
    public void lastListRowStaysVisibleAboveHint() {
        HomeActivity h = home("list");
        SettingsD1Test.settle();
        h.rowList.focus(h.rowList.rows.size() - 1);
        SettingsD1Test.settle();
        key(h, KeyEvent.KEYCODE_BACK);
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
        View last = h.rowList.rows.get(h.rowList.rows.size() - 1);
        Rect row = new Rect();
        assertTrue(last.getGlobalVisibleRect(row));
        assertEquals(last.getHeight(), row.height());
        Rect hint = visible(h.exitHint.view());
        assertFalse(Rect.intersects(row, hint));
        View bar = (View) h.barOk.getParent();
        assertTrue(row.bottom <= visible(bar).top);
        assertTrue(row.bottom <= hint.top);
    }

    private static Rect visible(View v) {
        Rect r = new Rect();
        v.getGlobalVisibleRect(r);
        return r;
    }

    @Test
    public void otherScreensStillGoBackAtOnce() throws Exception {
        SettingsActivity s = Robolectric.buildActivity(SettingsActivity.class, new Intent(ctx, SettingsActivity.class)).setup().get();
        SettingsD1Test.settle();
        key(s, KeyEvent.KEYCODE_BACK);
        assertTrue(s.isFinishing());
        ReaderActivity r = Robolectric.buildActivity(ReaderActivity.class, new Intent(ctx, ReaderActivity.class).putExtra("doc", "mincha")).setup().get();
        for (int i = 0; i < 100 && Doc.cached(prefs.nusach(), "mincha") == null; i++) {
            Thread.sleep(20);
            ShadowLooper.idleMainLooper();
        }
        SettingsD1Test.settle();
        key(r, KeyEvent.KEYCODE_BACK);
        assertTrue(r.isFinishing());
        ListActivity l = Robolectric.buildActivity(ListActivity.class, new Intent(ctx, ListActivity.class).putExtra("kind", "tehillim")).setup().get();
        SettingsD1Test.settle();
        key(l, KeyEvent.KEYCODE_SOFT_RIGHT);
        assertTrue(l.isFinishing());
    }

    @Test
    public void readerMenuStillClosesWithItsKeyAndBackClosesPopupFirst() throws Exception {
        ReaderActivity r = Robolectric.buildActivity(ReaderActivity.class, new Intent(ctx, ReaderActivity.class).putExtra("doc", "mincha")).setup().get();
        for (int i = 0; i < 100 && Doc.cached(prefs.nusach(), "mincha") == null; i++) {
            Thread.sleep(20);
            ShadowLooper.idleMainLooper();
        }
        SettingsD1Test.settle();
        key(r, KeyEvent.KEYCODE_SOFT_LEFT);
        assertTrue(r.popup.isShowing());
        key(r, KeyEvent.KEYCODE_SOFT_LEFT);
        assertFalse(r.popup.isShowing());
        key(r, KeyEvent.KEYCODE_SOFT_LEFT);
        key(r, KeyEvent.KEYCODE_BACK);
        assertFalse(r.popup.isShowing());
        assertFalse(r.isFinishing());
    }
}
