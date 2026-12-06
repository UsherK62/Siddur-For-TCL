package com.pureflip.siddur;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.text.Layout;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.LooperMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public class ReminderSettingsTest {
    private Context ctx;
    private Prefs prefs;
    private final File review = new File("/workspace/siddur/review-yz-fix");

    @Before
    public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        prefs = new Prefs(ctx);
        prefs.setSetupDone();
        prefs.theme("forest");
        prefs.lang("en");
        prefs.city("brooklyn");
        prefs.israel(false);
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false);
        Luach.clockOverride = java.time.ZonedDateTime.of(
                2026, 12, 6, 11, 20, 0, 0, java.time.ZoneId.of("America/New_York"));
        Ui.setReadingFont("frank");
        review.mkdirs();
    }

    @After
    public void tearDown() {
        Luach.clockOverride = null;
        Ui.setReadingFont("frank");
    }

    private static void key(BaseActivity a, int code) {
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        SettingsD1Test.settle();
    }

    private ReminderSettingsActivity screen() {
        ReminderSettingsActivity a = Robolectric.buildActivity(ReminderSettingsActivity.class,
                new Intent(ctx, ReminderSettingsActivity.class)).setup().get();
        SettingsD1Test.settle();
        return a;
    }

    @Test
    public void okTogglesAndSetTimeOpensPickerOnTimedRows() throws Exception {
        ReminderSettingsActivity a = screen();
        assertFalse("Reminders owns the left key; Help stays off", a.helpKeyEnabled());
        assertEquals("shema", a.rows.get(0).kind);
        a.rows.get(0).row.requestFocus();
        SettingsD1Test.settle();
        a.updateLeftKey();
        assertEquals(View.VISIBLE, a.barLeft.getVisibility());
        assertEquals(Str.get("en", "setTime"), a.barLeft.getText().toString());
        assertEquals("Set time", a.barLeft.getText().toString());

        assertFalse(prefs.remindShema());
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertTrue("OK should turn a timed reminder on (toggle)", prefs.remindShema());
        assertTrue(a.popup == null || !a.popup.isShowing());
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertFalse("OK again should turn it off", prefs.remindShema());

        key(a, KeyEvent.KEYCODE_MENU);
        assertNotNull(a.popup);
        assertTrue("Set time / Menu key should open the picker", a.popup.isShowing());
        assertEquals("left key hides while the picker is up", View.INVISIBLE, a.barLeft.getVisibility());
        TextView title = titleWith(a, ReminderTimes.pickerHeading("en", "shema"));
        assertNotNull("picker heading should be on screen", title);
        assertTrue("heading must wrap, not clip to one scrolling line", title.getMaxLines() >= 2);
        assertFalse(title instanceof Line);
        Layout ly = title.getLayout();
        assertNotNull(ly);
        assertTrue("heading line count " + ly.getLineCount(), ly.getLineCount() >= 1 && ly.getLineCount() <= 2);
        for (int i = 0; i < ly.getLineCount(); i++) {
            assertEquals("no ellipsis on line " + i, 0, ly.getEllipsisCount(i));
        }
        String shown = title.getText().toString();
        assertEquals("Before sof zman Krias Shema", shown);
        capture(a, "07-reminder-picker-heading");

        // Pick 30 min while the reminder is off — that should turn it on.
        assertFalse(prefs.remindShema());
        // rows are 5, 10, 15, 30, 45, 60 — current default 15, so Down, Down, Down, OK? 
        // current() is 15 even if off. From 15, one down is 30.
        key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        SettingsD1Test.settle();
        assertTrue("picking a time while off should turn the reminder on", prefs.remindShema());
        assertEquals(30, prefs.shemaLeadMin());
        a.finish();
    }

    @Test
    public void untimedYahrzeitRowHidesSetTimeAndOkToggles() throws Exception {
        ReminderSettingsActivity a = screen();
        // eve defaults to on
        assertTrue(prefs.yahrzeitEve());
        ReminderSettingsActivity.Row eve = null;
        for (ReminderSettingsActivity.Row r : a.rows) {
            if ("eve".equals(r.kind)) {
                eve = r;
            }
        }
        assertNotNull(eve);
        eve.row.requestFocus();
        SettingsD1Test.settle();
        a.updateLeftKey();
        assertEquals("Set time is hidden on yahrzeit rows (no adjustable time)",
                View.INVISIBLE, a.barLeft.getVisibility());
        key(a, KeyEvent.KEYCODE_MENU);
        assertTrue("Menu on an untimed row must not open a picker",
                a.popup == null || !a.popup.isShowing());
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        assertFalse("OK toggles the yahrzeit evening reminder off", prefs.yahrzeitEve());
        capture(a, "08-reminders-yahrzeit-row");
        a.finish();
    }

    @Test
    public void setTimeLabelIsHebrewInHebrewUi() throws Exception {
        prefs.lang("he");
        ReminderSettingsActivity a = screen();
        a.rows.get(0).row.requestFocus();
        SettingsD1Test.settle();
        a.updateLeftKey();
        assertEquals(Str.get("he", "setTime"), a.barLeft.getText().toString());
        assertEquals("קבע זמן", a.barLeft.getText().toString());
        capture(a, "09-reminders-set-time-he");
        a.finish();
    }

    @Test
    public void reviewShotOfListWithSetTime() throws Exception {
        ReminderSettingsActivity a = screen();
        a.rows.get(0).row.requestFocus();
        SettingsD1Test.settle();
        a.updateLeftKey();
        capture(a, "10-reminders-set-time");
        a.finish();
    }

    private static TextView titleWith(ReminderSettingsActivity a, String heading) {
        return find(a.getWindow().getDecorView(), heading);
    }

    private static TextView find(View v, String text) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && text.equals(t.toString())) {
                return (TextView) v;
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = find(g.getChildAt(i), text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private void capture(BaseActivity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        Bitmap b = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        File f = new File(review, name + ".png");
        try (FileOutputStream out = new FileOutputStream(f)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        assertTrue(name + " empty", f.length() > 0);
    }
}
