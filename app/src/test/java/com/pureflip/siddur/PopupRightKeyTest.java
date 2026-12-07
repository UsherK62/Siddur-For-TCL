package com.pureflip.siddur;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.content.Intent;
import android.view.KeyEvent;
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

/** The right soft key says Cancel only where it discards a pending choice; toggles and read-only popups say Back. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class PopupRightKeyTest {
    private Context ctx;
    private Prefs prefs;

    @Before
    public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        prefs = new Prefs(ctx);
        prefs.setSetupDone();
        prefs.theme("forest");
        prefs.lang("en");
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false);
    }

    private void settle() {
        for (int i = 0; i < 25; i++) {
            ShadowLooper.idleMainLooper();
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
        }
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
    }

    private SettingsActivity settings() {
        SettingsActivity a = Robolectric.buildActivity(SettingsActivity.class,
                new Intent(ctx, SettingsActivity.class)).setup().get();
        settle();
        return a;
    }

    private void press(SettingsActivity a, int code) {
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        settle();
    }

    @Test
    public void homeCardsToggleListSaysBackNotCancel() {
        for (String lang : new String[] {"en", "he"}) {
            prefs.lang(lang);
            SettingsActivity a = settings();
            String back = Str.get(lang, "back");
            assertEquals(back, a.barRight.getText().toString());
            a.row("homeCards").performClick();
            settle();
            assertEquals(lang, back, a.barRight.getText().toString());
            assertEquals("Back" , Str.get("en", "back"));
            assertEquals("חזרה", Str.get("he", "back"));
            a.finish();
        }
    }

    @Test
    public void singleChoicePickersStillSayCancel() {
        SettingsActivity a = settings();
        a.row("nusach").performClick();
        settle();
        assertEquals("Cancel", a.barRight.getText().toString());
        a.finish();
    }

    @Test
    public void themeSecondStepSaysBackAndTheFirstSaysCancel() {
        SettingsActivity a = settings();
        a.row("theme").performClick();
        settle();
        assertEquals("Cancel", a.barRight.getText().toString());
        press(a, KeyEvent.KEYCODE_DPAD_CENTER);
        settle();
        assertEquals("Back", a.barRight.getText().toString());
        a.finish();
    }

    @Test
    public void readOnlyHelpPopupSaysBack() {
        SettingsActivity a = settings();
        a.focusRow(a.rows.indexOf(a.row("hideNotes")));
        settle();
        press(a, KeyEvent.KEYCODE_SOFT_LEFT);
        assertEquals("Back", a.barRight.getText().toString());
        a.finish();
    }
}
