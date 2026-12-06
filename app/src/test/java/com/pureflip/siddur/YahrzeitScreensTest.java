package com.pureflip.siddur;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.text.Layout;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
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
public class YahrzeitScreensTest {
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
                2026, 12, 6, 11, 13, 0, 0, java.time.ZoneId.of("America/New_York"));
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

    private YahrzeitListActivity list() {
        YahrzeitListActivity a = Robolectric.buildActivity(YahrzeitListActivity.class,
                new Intent(ctx, YahrzeitListActivity.class)).setup().get();
        SettingsD1Test.settle();
        return a;
    }

    private YahrzeitEditActivity edit() {
        YahrzeitEditActivity a = Robolectric.buildActivity(YahrzeitEditActivity.class,
                new Intent(ctx, YahrzeitEditActivity.class)).setup().get();
        SettingsD1Test.settle();
        return a;
    }

    private static List<SetRow> rows(YahrzeitListActivity a) {
        List<SetRow> out = new ArrayList<>();
        for (int i = 0; i < a.card.getChildCount(); i++) {
            View v = a.card.getChildAt(i);
            if (v instanceof SetRow) {
                out.add((SetRow) v);
            }
        }
        return out;
    }

    private static List<String> texts(View root) {
        List<String> out = new ArrayList<>();
        collect(root, out);
        return out;
    }

    private static void collect(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.length() > 0) {
                out.add(t.toString());
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collect(g.getChildAt(i), out);
            }
        }
    }

    @Test
    public void emptyListShowsOnScreenAddAndOmitsMenuAdd() throws Exception {
        YahrzeitListActivity a = list();
        List<SetRow> r = rows(a);
        assertEquals(1, r.size());
        assertEquals("add", r.get(0).key);
        assertTrue("empty-state Add row should be on screen",
                texts(r.get(0)).contains(Str.get("en", "add")));
        assertEquals("Menu should be hidden while the on-screen Add is showing",
                View.INVISIBLE, a.barLeft.getVisibility());

        key(a, KeyEvent.KEYCODE_MENU);
        assertTrue("Menu key must not open a popup when the only action is the on-screen Add",
                a.popup == null || !a.popup.isShowing());
        // The on-screen row is still the one Add, not a second copy in a popup.
        int adds = 0;
        for (String s : texts(a.getWindow().getDecorView())) {
            if (Str.get("en", "add").equals(s)) {
                adds++;
            }
        }
        assertEquals("Add should appear once (the list row), not also in a menu", 1, adds);
        capture(a, "list-empty-add-row");
        a.finish();
    }

    @Test
    public void populatedListMenuOffersAdd() throws Exception {
        Yahrzeit y = Yahrzeit.create("ר׳ משה", 14, 12, 5783);
        List<Yahrzeit> saved = new ArrayList<>();
        saved.add(y);
        Yahrzeit.save(prefs, saved);

        YahrzeitListActivity a = list();
        List<SetRow> r = rows(a);
        assertEquals(1, r.size());
        assertFalse("no empty-state Add row when there are yahrzeits", "add".equals(r.get(0).key));
        assertEquals(View.VISIBLE, a.barLeft.getVisibility());

        key(a, KeyEvent.KEYCODE_MENU);
        assertNotNull(a.popup);
        assertTrue(a.popup.isShowing());
        List<String> labels = texts(a.getWindow().getDecorView());
        assertTrue("Menu should offer Add when the list has items: " + labels,
                labels.contains(Str.get("en", "add")));
        assertTrue(labels.contains(Str.get("en", "edit")) || labels.contains(Str.get("en", "delete")));
        capture(a, "list-menu-add");
        a.finish();
    }

    @Test
    public void typingFieldsFollowFirstStrongAndEmptyMatchesAppLanguage() {
        YahrzeitEditActivity a = edit();
        for (EditText e : a.typingFields()) {
            assertTypingDir(e, false);
            int hor = e.getGravity() & android.view.Gravity.HORIZONTAL_GRAVITY_MASK;
            assertTrue("must not force Gravity.RIGHT, gravity=" + e.getGravity(),
                    hor != android.view.Gravity.RIGHT);
        }
        a.finish();

        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        prefs = new Prefs(ctx);
        prefs.setSetupDone();
        prefs.theme("forest");
        prefs.lang("he");
        YahrzeitEditActivity h = edit();
        for (EditText e : h.typingFields()) {
            assertTypingDir(e, true);
        }
        h.finish();
    }

    @Test
    public void englishStartsLeftAndHebrewStartsRight() throws Exception {
        YahrzeitEditActivity a = edit();
        assertTextStartsToward(a, a.name, "Nathan", true, "english-name-left");
        assertTextStartsToward(a, a.father, "Abraham", true, "english-father-left");
        a.finish();

        YahrzeitEditActivity b = edit();
        assertTextStartsToward(b, b.name, "משה", false, "hebrew-name-right");
        assertTextStartsToward(b, b.place, "הר הזיתים", false, "hebrew-place-right");
        b.finish();
    }

    @Test
    public void editWindowUsesAdjustPanSoTheBarIsNotResizedUp() {
        YahrzeitEditActivity a = edit();
        int mode = a.getWindow().getAttributes().softInputMode;
        assertEquals("Yahrzeit edit must use adjustPan, not adjustResize",
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN,
                mode & WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST);
        // Soft-key bar is still at the bottom of the window (not a second bar stacked by resize).
        View bar = (View) a.barOk.getParent();
        int[] loc = new int[2];
        bar.getLocationOnScreen(loc);
        assertTrue("bar should sit at the bottom of the 320px window; top=" + loc[1]
                        + " h=" + bar.getHeight(),
                loc[1] + bar.getHeight() >= a.getWindow().getDecorView().getHeight() - 2);
        a.notes.requestFocus();
        a.keepFieldVisible(a.notes);
        SettingsD1Test.settle();
        Rect vis = new Rect();
        assertTrue("Notes must stay in the scroll viewport when focused",
                a.notes.getGlobalVisibleRect(vis) && vis.height() > 0);
        a.finish();
    }

    @Test
    public void reviewShotsOfFixedListAndEdit() throws Exception {
        YahrzeitListActivity empty = list();
        capture(empty, "01-list-empty-add-only");
        empty.finish();

        Yahrzeit y = Yahrzeit.create("ר׳ משה", 14, 12, 5783);
        y.father = "יעקב";
        List<Yahrzeit> saved = new ArrayList<>();
        saved.add(y);
        Yahrzeit.save(prefs, saved);
        YahrzeitListActivity full = list();
        key(full, KeyEvent.KEYCODE_MENU);
        capture(full, "02-list-with-menu-add");
        full.finish();

        YahrzeitEditActivity en = edit();
        capture(en, "03-edit-empty-english-left");
        en.name.setText("Nathan");
        SettingsD1Test.settle();
        capture(en, "04-edit-english-name");
        en.finish();

        YahrzeitEditActivity he = edit();
        he.name.setText("משה");
        he.father.setText("יעקב");
        SettingsD1Test.settle();
        capture(he, "05-edit-hebrew-name");
        he.scrollBottomForTest();
        SettingsD1Test.settle();
        capture(he, "06-edit-bottom");
        he.finish();
    }

    private void assertTextStartsToward(YahrzeitEditActivity a, EditText field, String text,
            boolean left, String shot) throws Exception {
        field.setText(text);
        a.applyTypingDirection(field);
        field.requestFocus();
        SettingsD1Test.settle();
        capture(a, shot);
        Layout ly = field.getLayout();
        assertNotNull(text + " should have a layout", ly);
        int dir = ly.getParagraphDirection(0);
        if (left) {
            assertEquals(text + " paragraph should be LTR", Layout.DIR_LEFT_TO_RIGHT, dir);
            assertTrue(text + " should start on the left; lineLeft=" + ly.getLineLeft(0)
                            + " w=" + field.getWidth(),
                    ly.getLineLeft(0) < field.getWidth() / 3f);
        } else {
            assertEquals(text + " paragraph should be RTL", Layout.DIR_RIGHT_TO_LEFT, dir);
            assertTrue(text + " should start on the right; lineRight=" + ly.getLineRight(0)
                            + " w=" + field.getWidth(),
                    ly.getLineRight(0) > field.getWidth() * 2 / 3f);
        }
    }

    /** Robolectric may report FIRST_STRONG (1) for the FIRST_STRONG_LTR/RTL constants; the value we set must still be first-strong. */
    private static void assertTypingDir(EditText e, boolean rtlDefault) {
        int d = e.getTextDirection();
        int want = rtlDefault ? View.TEXT_DIRECTION_FIRST_STRONG_RTL : View.TEXT_DIRECTION_FIRST_STRONG_LTR;
        assertTrue("textDirection=" + d + " want " + want + " or FIRST_STRONG",
                d == want || d == View.TEXT_DIRECTION_FIRST_STRONG);
        int align = e.getTextAlignment();
        assertTrue("textAlignment=" + align + " should start with the text, not the far edge",
                align == View.TEXT_ALIGNMENT_TEXT_START
                        || align == View.TEXT_ALIGNMENT_GRAVITY
                        || align == View.TEXT_ALIGNMENT_INHERIT);
    }

    private void capture(BaseActivity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        Bitmap b = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        write(b, name);
    }

    private void write(Bitmap b, String name) throws Exception {
        File f = new File(review, name + ".png");
        try (FileOutputStream out = new FileOutputStream(f)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        assertTrue(name + " empty", f.length() > 0);
    }
}
