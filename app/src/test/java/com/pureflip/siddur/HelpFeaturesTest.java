package com.pureflip.siddur;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.view.KeyEvent;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.widget.TextView;
import android.widget.LinearLayout;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class HelpFeaturesTest {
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

    private SettingsActivity settings() {
        SettingsActivity a = Robolectric.buildActivity(SettingsActivity.class,
                new Intent(ctx, SettingsActivity.class)).setup().get();
        SettingsD1Test.settle();
        return a;
    }

    private static void softLeft(BaseActivity a) {
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SOFT_LEFT));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SOFT_LEFT));
        SettingsD1Test.settle();
    }

    private static void key(BaseActivity a, int code) {
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        SettingsD1Test.settle();
    }

    @Test
    public void settingsShowsHelpOnTheLeftSoftKey() {
        SettingsActivity a = settings();
        assertTrue(a.helpKeyEnabled());
        assertEquals(View.VISIBLE, a.barLeft.getVisibility());
        assertEquals("Help", a.barLeft.getText().toString());
        assertEquals("Back", a.barRight.getText().toString());
        a.finish();
    }

    @Test
    public void hebrewHelpLabelIsEzra() {
        prefs.lang("he");
        SettingsActivity a = settings();
        assertEquals("עזרה", a.barLeft.getText().toString());
        a.finish();
    }

    @Test
    public void homeKeepsMenuOnTheLeftKey() {
        HomeActivity a = Robolectric.buildActivity(HomeActivity.class,
                new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();
        assertFalse(a.helpKeyEnabled());
        assertEquals("Menu", a.barLeft.getText().toString());
        assertEquals(View.VISIBLE, a.barLeft.getVisibility());
        a.finish();
    }

    @Test
    public void remindersDoesNotTakeTheLeftKeyForHelp() {
        ReminderSettingsActivity a = Robolectric.buildActivity(ReminderSettingsActivity.class,
                new Intent(ctx, ReminderSettingsActivity.class)).setup().get();
        SettingsD1Test.settle();
        assertFalse(a.helpKeyEnabled());
        assertFalse("Help".equals(a.barLeft.getText().toString()));
        a.finish();
    }

    @Test
    public void hideNotesHelpOpensAndCloses() {
        SettingsActivity a = settings();
        SetRow row = a.row("hideNotes");
        assertNotNull(row);
        a.focusRow(a.rows.indexOf(row));
        SettingsD1Test.settle();
        softLeft(a);
        assertTrue(a.popup.isShowing());
        assertTrue(a.popup.hasMessage());
        assertEquals(Str.get("en", "hideNotes"), a.popup.titleForTest());
        assertEquals(Str.get("en", "help_hideNotes"), a.popup.messageText().toString());
        assertEquals("Cancel", a.barRight.getText().toString());
        assertEquals(View.INVISIBLE, a.barLeft.getVisibility());
        View rule = a.getWindow().getDecorView().findViewWithTag("titleRule");
        assertNotNull("help popup should draw a thin line under the title", rule);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) rule.getLayoutParams();
        assertEquals(Ui.dp(a, 12.0f), lp.leftMargin);
        assertEquals(Ui.dp(a, 12.0f), lp.rightMargin);
        assertEquals(Math.max(1, Ui.dp(a, 1.0f)), lp.height);
        assertEquals(a.pal.line, ((ColorDrawable) rule.getBackground()).getColor());
        key(a, KeyEvent.KEYCODE_BACK);
        assertFalse(a.popup.isShowing());
        assertEquals("Back", a.barRight.getText().toString());
        assertEquals(View.VISIBLE, a.barLeft.getVisibility());
        assertEquals("Help", a.barLeft.getText().toString());

        softLeft(a);
        assertTrue(a.popup.isShowing());
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertFalse(a.popup.isShowing());
        a.finish();
    }

    @Test
    public void rowWithoutItsOwnHelpGetsTheScreenHelp() {
        SettingsActivity a = settings();
        a.focusRow(a.rows.indexOf(a.row("theme")));
        SettingsD1Test.settle();
        assertNull(Help.item("en", "theme"));
        softLeft(a);
        assertTrue(a.popup.isShowing());
        assertEquals(Str.get("en", "settings"), a.popup.titleForTest());
        assertEquals(Str.get("en", "help_settings"), a.popup.messageText().toString());
        a.finish();
    }

    @Test
    public void chevronsOnPickerRowsNotOnToggles() {
        SettingsActivity a = settings();
        for (String key : new String[] {"layout", "theme", "fontSize", "tefillahFont", "homeCards",
                "nusach", "city", "language"}) {
            assertTrue(key, SettingsActivity.hasChevron(a.row(key)));
        }
        for (String key : new String[] {"israel", "hideNotes", "rememberPlace"}) {
            assertFalse(key, SettingsActivity.hasChevron(a.row(key)));
        }
        // These already open another screen and already had a chevron.
        assertTrue(SettingsActivity.hasChevron(a.row("reminders")));
        assertTrue(SettingsActivity.hasChevron(a.row("yahrzeits")));
        assertTrue(SettingsActivity.hasChevron(a.row("about")));
        a.finish();
    }

    @Test
    public void themeLightAndDarkOpenASubmenu() {
        prefs.theme("lavender");
        SettingsActivity a = settings();
        a.row("theme").performClick();
        SettingsD1Test.settle();
        assertTrue(a.choice().isShowing());
        assertEquals(2, a.choice().rows.size());
        OptionRow light = a.choice().rows.get(0);
        OptionRow dark = a.choice().rows.get(1);
        assertTrue(light.hasSubmenu());
        assertTrue(dark.hasSubmenu());
        assertEquals("Purple", light.value());
        assertNotNull(light.dots());
        assertEquals(3, light.dots().length);
        assertNotNull(dark.value());
        assertTrue(dark.value().length() > 0);
        assertNotNull(dark.dots());
        assertEquals(3, dark.dots().length);
        assertFalse(a.choice().scroll().moreBelow());
        a.choice().pick(0);
        SettingsD1Test.settle();
        assertTrue(a.choice().isShowing());
        assertEquals("Light colors", a.choice().title);
        assertEquals(Str.get("en", "t_ar_light"), a.choice().rows.get(0).label().toString());
        a.finish();
    }

    @Test
    public void homeCardsPopupShowsAScrollCueWhenItOverflows() {
        SettingsActivity a = settings();
        a.row("homeCards").performClick();
        SettingsD1Test.settle();
        assertTrue(a.cardsPopup.isShowing());
        assertTrue("cards list should overflow on 240x320", a.cardsPopup.scroll().moreBelow());
        assertFalse(a.cardsPopup.scroll().moreAbove());
        a.finish();
    }

    @Test
    public void settingsListHasAScrollCueAtTheTop() {
        SettingsActivity a = settings();
        SettingsD1Test.settle();
        assertTrue(a.scroll.moreBelow());
        assertFalse(a.scroll.moreAbove());
        a.finish();
    }

    @Test
    public void claimLeftKeyTurnsHelpOff() {
        SettingsActivity a = settings();
        assertTrue(a.helpKeyEnabled());
        a.claimLeftKey("Set time");
        assertFalse(a.helpKeyEnabled());
        assertEquals("Set time", a.barLeft.getText().toString());
        assertEquals(View.VISIBLE, a.barLeft.getVisibility());
        softLeft(a);
        assertTrue(a.popup == null || !a.popup.isShowing());
        a.finish();
    }

    @Test
    public void hideNotesHelpExistsInHebrew() {
        String he = Help.item("he", "hideNotes");
        assertNotNull(he);
        assertTrue(he.contains("אותיות קטנות"));
        assertEquals(Str.get("he", "hideNotes"), Help.title("he", "hideNotes", "settings"));
        assertFalse(Str.get("en", "help_hideNotes").contains("stays on the screen"));
        assertFalse(Str.get("he", "help_hideNotes").contains("נשאר על המסך"));
    }

    @Test
    public void homeMenuEndsWithHelp() {
        HomeActivity a = Robolectric.buildActivity(HomeActivity.class,
                new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();
        softLeft(a);
        assertTrue(a.popup.isShowing());
        assertNull("untitled menus have no title rule",
                a.getWindow().getDecorView().findViewWithTag("titleRule"));
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        SettingsD1Test.settle();
        Intent next = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(next);
        assertEquals(HelpActivity.class.getName(), next.getComponent().getClassName());
        a.finish();
    }

    @Test
    public void helpPageShowsEverySectionAndBackCloses() {
        HelpActivity a = Robolectric.buildActivity(HelpActivity.class,
                new Intent(ctx, HelpActivity.class)).setup().get();
        SettingsD1Test.settle();
        assertEquals("Help", a.headLeft.getText().toString());
        assertEquals(View.INVISIBLE, a.barLeft.getVisibility());
        assertEquals(Help.PAGE_SECS.length, a.cards.size());
        for (int i = 0; i < Help.PAGE_SECS.length; i++) {
            String id = Help.PAGE_SECS[i];
            assertEquals(Help.pageBody("en", id),
                    ((TextView) a.cards.get(i).getChildAt(0)).getText().toString());
            String he = Help.pageBody("he", id);
            assertFalse(he, he.equals("helpPage_" + id));
        }
        assertTrue("help page should overflow on 240x320", a.scroll.moreBelow());
        android.view.ViewGroup navHead = (android.view.ViewGroup) a.heads.get(0);
        assertEquals("English UI has no Hebrew twin on the section header", 1, navHead.getChildCount());
        assertEquals("Getting around", ((TextView) navHead.getChildAt(0)).getText().toString());
        for (String id : Help.PAGE_SECS) {
            assertFalse(id, containsHebrew(Help.pageBody("en", id)));
            assertFalse(id, containsHebrew(Help.pageHead("en", id)));
        }
        for (String key : new String[] {"help_israel", "help_reminders", "help_remindShema",
                "help_remindMincha", "help_remindOmer", "help_remindLevana"}) {
            assertFalse(key, containsHebrew(Str.get("en", key)));
        }
        key(a, KeyEvent.KEYCODE_BACK);
        assertTrue(a.isFinishing());
    }

    @Test
    public void setupAndListsShowHelpOnTheLeftKey() {
        SetupActivity s = Robolectric.buildActivity(SetupActivity.class,
                new Intent(ctx, SetupActivity.class)).setup().get();
        SettingsD1Test.settle();
        assertTrue(s.helpKeyEnabled());
        assertEquals("Help", s.barLeft.getText().toString());
        s.finish();

        Intent i = new Intent(ctx, ListActivity.class).putExtra("kind", "tehillim");
        ListActivity tef = Robolectric.buildActivity(ListActivity.class, i).setup().get();
        SettingsD1Test.settle();
        assertTrue(tef.helpKeyEnabled());
        tef.finish();
    }

    @Test
    public void yahrzeitEditHasHelpAndYearText() {
        YahrzeitEditActivity a = Robolectric.buildActivity(YahrzeitEditActivity.class,
                new Intent(ctx, YahrzeitEditActivity.class)).setup().get();
        SettingsD1Test.settle();
        assertTrue(a.helpKeyEnabled());
        assertEquals("Help", a.barLeft.getText().toString());
        assertTrue(Help.item("en", "year").contains("Unknown"));
        assertEquals(Str.get("en", "yearOptional"), Help.title("en", "year", "yahrzeitEdit"));
        assertNotNull(Help.item("en", "sayKaddish"));
        a.finish();
    }

    @Test
    public void readerMenuAndAutoScrollHelp() throws Exception {
        Intent i = new Intent(ctx, ReaderActivity.class).putExtra("doc", "shacharis");
        try {
            Doc.loadSync(ctx, prefs.nusach(), "shacharis");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        ReaderActivity a = Robolectric.buildActivity(ReaderActivity.class, i).setup().get();
        SettingsD1Test.settle();
        assertFalse(a.helpKeyEnabled());
        assertEquals("Menu", a.barLeft.getText().toString());
        a.showHelp();
        SettingsD1Test.settle();
        assertEquals(Str.get("en", "help_reader"), a.popup.messageText().toString());
        assertTrue(a.helpOffersFullPage());
        assertNotNull(findText(a.getWindow().getDecorView(), "Full help"));
        a.popup.dismiss();
        SettingsD1Test.settle();
        a.startAutoScroll();
        SettingsD1Test.settle();
        a.showHelp();
        SettingsD1Test.settle();
        assertEquals(Str.get("en", "help_autoScroll"), a.popup.messageText().toString());
        a.finish();
    }

    @Test
    public void scrollCueReservesABandAbovePeekingText() {
        HelpActivity a = Robolectric.buildActivity(HelpActivity.class,
                new Intent(ctx, HelpActivity.class)).setup().get();
        SettingsD1Test.settle();
        assertTrue(a.scroll.moreBelow());
        assertFalse(a.scroll.moreAbove());
        Rect atTop = a.scroll.contentClipRect();
        assertEquals("no top cue at the start", a.scroll.getPaddingTop(), atTop.top);
        int band = a.scroll.cueReserve();
        assertTrue(band > 0);
        int contentBottom = a.scroll.getHeight() - a.scroll.getPaddingBottom() - band;
        assertTrue("content stays out of the bottom cue band; clip=" + atTop
                        + " contentBottom=" + contentBottom,
                atTop.bottom <= contentBottom);

        int dest = Math.max(0, a.scroll.getChildAt(0).getHeight() - a.scroll.getHeight());
        a.scroll.scrollToY(dest / 2, false);
        SettingsD1Test.settle();
        assertTrue(a.scroll.moreAbove());
        assertTrue(a.scroll.moreBelow());
        Rect mid = a.scroll.contentClipRect();
        assertEquals("top cue reserves a band over peeking text",
                a.scroll.getPaddingTop() + band, mid.top);
        assertTrue("content stays out of the bottom cue band; clip=" + mid
                        + " contentBottom=" + contentBottom,
                mid.bottom <= contentBottom);
        a.finish();
    }

    @Test
    public void resumeDialogIsTitledWithPlaceAndHelpOnTheLeftKey() throws Exception {
        try {
            Doc.loadSync(ctx, prefs.nusach(), "shacharis");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        prefs.rememberPlace(true);
        Luach luach = Luach.current(prefs);
        prefs.savePlace("shacharis", 40, luach.dailySlot(), ReminderTimes.heKey(luach.hebrewToday()),
                System.currentTimeMillis() - 5 * 60_000L);
        ReaderActivity a = Robolectric.buildActivity(ReaderActivity.class,
                new Intent(ctx, ReaderActivity.class).putExtra("doc", "shacharis")).setup().get();
        SettingsD1Test.settle();
        assertTrue(a.popup != null && a.popup.isShowing());
        assertEquals(Str.get("en", "continueQ"), a.popup.titleForTest());
        assertNotNull(a.getWindow().getDecorView().findViewWithTag("titleRule"));
        String place = a.popup.placeText().toString();
        assertFalse("place line must come from the tefillah, not be empty", place.isEmpty());
        assertEquals(place, a.resumePlaceLine(40));
        assertEquals(2, a.popup.rowCount());
        assertNotNull(findText(a.getWindow().getDecorView(), Str.get("en", "continueHere")));
        assertNotNull(findText(a.getWindow().getDecorView(), Str.get("en", "fromStart")));
        assertTrue(a.helpKeyEnabled());
        assertEquals("Help", a.barLeft.getText().toString());
        assertEquals(View.VISIBLE, a.barLeft.getVisibility());
        assertEquals("Cancel", a.barRight.getText().toString());
        assertFalse("Menu".equals(a.barLeft.getText().toString()));

        softLeft(a);
        assertTrue(a.popup.isShowing());
        assertEquals(Str.get("en", "rememberPlace"), a.popup.titleForTest());
        assertEquals(Str.get("en", "help_resume"), a.popup.messageText().toString());
        assertEquals(View.INVISIBLE, a.barLeft.getVisibility());

        a.popup.dismiss();
        SettingsD1Test.settle();
        assertTrue(a.popup != null && a.popup.isShowing());
        assertEquals(Str.get("en", "continueQ"), a.popup.titleForTest());
        assertEquals("Help", a.barLeft.getText().toString());
        a.popup.dismiss();
        SettingsD1Test.settle();
        assertFalse(a.helpKeyEnabled());
        assertEquals("Menu", a.barLeft.getText().toString());
        a.finish();
    }

    private static boolean containsHebrew(String s) {
        if (s == null) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0590 && c <= 0x05FF) {
                return true;
            }
        }
        return false;
    }

    private static TextView findText(View v, String text) {
        if (v instanceof TextView) {
            CharSequence c = ((TextView) v).getText();
            if (c != null && text.equals(c.toString())) {
                return (TextView) v;
            }
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findText(g.getChildAt(i), text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
