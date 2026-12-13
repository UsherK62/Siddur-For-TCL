package com.pureflip.siddur;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.KeyEvent;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.TimeUnit;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public class Review027ScreenshotTest {
    private Context ctx;
    private Prefs prefs;
    private File dir;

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
        dir = new File("/workspace/siddur/review-027");
        dir.mkdirs();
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

    private void capture(BaseActivity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        Bitmap b = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        File f = new File(dir, name + ".png");
        try (FileOutputStream out = new FileOutputStream(f)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        assertTrue(name + " empty", f.length() > 0);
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
        return open(ReaderActivity.class, i);
    }

    private ListActivity list(String kind) {
        Intent i = new Intent(ctx, ListActivity.class);
        i.putExtra("kind", kind);
        return open(ListActivity.class, i);
    }

    private static String textOf(View v) {
        if (v instanceof android.widget.TextView) return ((android.widget.TextView) v).getText().toString();
        if (v instanceof android.view.ViewGroup) {
            StringBuilder sb = new StringBuilder();
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) sb.append(textOf(g.getChildAt(i)));
            return sb.toString();
        }
        return "";
    }

    @Test
    public void render() throws Exception {
        for (String lang : new String[] {"en", "he"}) {
            prefs.lang(lang);
            String L = lang + "-";
            HomeActivity h = open(HomeActivity.class, new Intent(ctx, HomeActivity.class));
            capture(h, L + "01-home");
            key(h, KeyEvent.KEYCODE_MENU);
            capture(h, L + "02-home-menu");
            h.finish();

            SettingsActivity s = open(SettingsActivity.class, new Intent(ctx, SettingsActivity.class));
            capture(s, L + "03-settings-top");
            for (int k = 0; k < 16; k++) key(s, KeyEvent.KEYCODE_DPAD_DOWN);
            capture(s, L + "04-settings-bottom");
            s.finish();

            AboutActivity ab = open(AboutActivity.class, new Intent(ctx, AboutActivity.class));
            capture(ab, L + "05-about");
            ab.finish();

            YahrzeitEditActivity yz = open(YahrzeitEditActivity.class, new Intent(ctx, YahrzeitEditActivity.class));
            capture(yz, L + "06-yahrzeit-add");
            yz.finish();

            capture(list("brachos"), L + "07-brachos");
            capture(list("tehillim"), L + "08-tehillim");

            ReaderActivity r = reader("shacharis");
            capture(r, L + "09-shacharis");
            key(r, KeyEvent.KEYCODE_MENU);
            capture(r, L + "10-reader-menu");
            key(r, KeyEvent.KEYCODE_DPAD_CENTER);
            capture(r, L + "11-sections");
            key(r, KeyEvent.KEYCODE_BACK);
            // jump to Hallel via Left presses
            ReaderActivity r2 = reader("shacharis");
            for (int k = 0; k < 11; k++) key(r2, KeyEvent.KEYCODE_DPAD_LEFT);
            capture(r2, L + "12-shacharis-left11");
            key(r2, KeyEvent.KEYCODE_DPAD_LEFT);
            capture(r2, L + "13-shacharis-left12");
            r2.finish();

            ReaderActivity m = reader("mincha");
            capture(m, L + "14-mincha");
            m.finish();

            // Hallel via the Sections list (collapsed "Not said today")
            ReaderActivity r3 = reader("shacharis");
            key(r3, KeyEvent.KEYCODE_MENU);
            key(r3, KeyEvent.KEYCODE_DPAD_CENTER);
            for (int k = 0; k < 30; k++) {
                View foc = r3.getWindow().getDecorView().findFocus();
                if (foc instanceof android.widget.TextView && ((android.widget.TextView) foc).getText().toString().contains("הלל")) break;
                key(r3, KeyEvent.KEYCODE_DPAD_DOWN);
            }
            capture(r3, L + "16-sections-scan");
            for (int k = 0; k < 6; k++) key(r3, KeyEvent.KEYCODE_DPAD_UP);
            capture(r3, L + "16b-sections-up");
            for (int k = 0; k < 3; k++) key(r3, KeyEvent.KEYCODE_DPAD_UP);
            capture(r3, L + "16c-sections-up2");
            for (int k = 0; k < 3; k++) key(r3, KeyEvent.KEYCODE_DPAD_UP);
            capture(r3, L + "16d-sections-up3");
            for (int k = 0; k < 3; k++) key(r3, KeyEvent.KEYCODE_DPAD_UP);
            capture(r3, L + "16e-sections-up4");
            key(r3, KeyEvent.KEYCODE_DPAD_CENTER);
            capture(r3, L + "17-hallel-jump");
            r3.finish();

            // resume popup
            ReaderActivity r4 = reader("shacharis");
            key(r4, KeyEvent.KEYCODE_DPAD_DOWN);
            key(r4, KeyEvent.KEYCODE_DPAD_DOWN);
            key(r4, KeyEvent.KEYCODE_DPAD_DOWN);
            r4.onPause();
            r4.finish();
            settle();
            ReaderActivity r5 = reader("shacharis");
            capture(r5, L + "18-resume-continue");
            key(r5, KeyEvent.KEYCODE_DPAD_DOWN);
            capture(r5, L + "19-resume-fromstart");
            r5.finish();

            // Settings > About row help
            SettingsActivity s2 = open(SettingsActivity.class, new Intent(ctx, SettingsActivity.class));
            s2.focusRow(s2.rows.indexOf(s2.row("about")));
            settle();
            key(s2, KeyEvent.KEYCODE_MENU);
            capture(s2, L + "20-about-help");
            s2.finish();

            // page down
            ReaderActivity r6 = reader("shacharis");
            key(r6, KeyEvent.KEYCODE_PAGE_DOWN);
            capture(r6, L + "21-pagedown");
            r6.finish();

            ReaderActivity r7 = reader("shacharis");
            if (r7.popup != null && r7.popup.isShowing()) key(r7, KeyEvent.KEYCODE_DPAD_CENTER);
            for (int k = 1; k <= 14; k++) {
                key(r7, KeyEvent.KEYCODE_DPAD_LEFT);
                if (k >= 8) capture(r7, L + "22-left" + k);
            }
            for (int k = 1; k <= 3; k++) {
                key(r7, KeyEvent.KEYCODE_DPAD_RIGHT);
                capture(r7, L + "23-right" + k);
            }
            r7.finish();

            ReaderActivity r8 = reader("shacharis");
            if (r8.popup != null && r8.popup.isShowing()) key(r8, KeyEvent.KEYCODE_DPAD_CENTER);
            for (int k = 1; k <= 12; k++) key(r8, KeyEvent.KEYCODE_DPAD_LEFT);
            capture(r8, L + "24-at-vidui");
            for (int k = 1; k <= 6; k++) {
                key(r8, KeyEvent.KEYCODE_DPAD_UP);
                capture(r8, L + "25-up" + k);
            }
            r8.finish();

            for (String nus : new String[] {"edot", "ashkenaz", "sefard"}) {
                prefs.nusach(nus);
                ReaderActivity r9 = reader("shacharis");
                if (r9.popup != null && r9.popup.isShowing()) key(r9, KeyEvent.KEYCODE_DPAD_CENTER);
                key(r9, KeyEvent.KEYCODE_MENU);
                key(r9, KeyEvent.KEYCODE_DPAD_CENTER);
                View foc = null;
                for (int k = 0; k < 40; k++) {
                    foc = r9.getWindow().getDecorView().findFocus();
                    if (foc instanceof android.widget.TextView && ((android.widget.TextView) foc).getText().toString().contains("וידוי")) break;
                    if (foc instanceof android.widget.TextView && ((android.widget.TextView) foc).getText().toString().startsWith("תחנון")) break;
                    key(r9, KeyEvent.KEYCODE_DPAD_DOWN);
                }
                capture(r9, L + "26-" + nus + "-sections-vidui");
                key(r9, KeyEvent.KEYCODE_DPAD_CENTER);
                capture(r9, L + "27-" + nus + "-vidui-jump");
                r9.finish();
            }
            prefs.nusach("edot");

            ReaderActivity rA = reader("shacharis");
            if (rA.popup != null && rA.popup.isShowing()) key(rA, KeyEvent.KEYCODE_DPAD_CENTER);
            key(rA, KeyEvent.KEYCODE_MENU);
            key(rA, KeyEvent.KEYCODE_DPAD_CENTER);
            for (int k = 0; k < 40; k++) {
                View fc = rA.getWindow().getDecorView().findFocus();
                if (fc instanceof android.widget.TextView && ((android.widget.TextView) fc).getText().toString().trim().equals("עמידה")) break;
                key(rA, KeyEvent.KEYCODE_DPAD_DOWN);
            }
            key(rA, KeyEvent.KEYCODE_DPAD_CENTER);
            capture(rA, L + "28-before-hallel");
            for (int k = 1; k <= 40; k++) {
                key(rA, KeyEvent.KEYCODE_PAGE_DOWN);
                if (k % 2 == 0) capture(rA, L + "29-down" + k);
            }
            rA.finish();

            ReaderActivity rB = reader("shacharis");
            if (rB.popup != null && rB.popup.isShowing()) { key(rB, KeyEvent.KEYCODE_DPAD_DOWN); key(rB, KeyEvent.KEYCODE_DPAD_CENTER); }
            key(rB, KeyEvent.KEYCODE_MENU);
            key(rB, KeyEvent.KEYCODE_DPAD_CENTER);
            for (int k = 0; k < 40; k++) {
                View fc = rB.getWindow().getDecorView().findFocus();
                if (textOf(fc).contains("קריאת התורה")) { capture(rB, L + "30b-found"); break; }
                key(rB, KeyEvent.KEYCODE_DPAD_DOWN);
            }
            capture(rB, L + "30a-torah-sections");
            key(rB, KeyEvent.KEYCODE_DPAD_CENTER);
            capture(rB, L + "30-torah-jump");
            rB.finish();

            HelpActivity hp = open(HelpActivity.class, new Intent(ctx, HelpActivity.class));
            capture(hp, L + "15-help");
            hp.finish();

            // leftover fixes: the rest of the full Help page (Hebrew must say אישור, never OK)
            HelpActivity hp2 = open(HelpActivity.class, new Intent(ctx, HelpActivity.class));
            for (int k = 1; k <= 8; k++) {
                key(hp2, KeyEvent.KEYCODE_DPAD_DOWN);
                capture(hp2, L + "31-help-down" + k);
            }
            hp2.finish();

            // leftover fixes: Sections jump to the last section of Maariv (edot)
            prefs.nusach("edot");
            ReaderActivity rD = reader("maariv");
            if (rD.popup != null && rD.popup.isShowing()) { key(rD, KeyEvent.KEYCODE_DPAD_DOWN); key(rD, KeyEvent.KEYCODE_DPAD_CENTER); }
            key(rD, KeyEvent.KEYCODE_MENU);
            key(rD, KeyEvent.KEYCODE_DPAD_CENTER);
            for (int d = 0; d < 11; d++) key(rD, KeyEvent.KEYCODE_DPAD_DOWN);
            key(rD, KeyEvent.KEYCODE_DPAD_CENTER);
            capture(rD, L + "33-maariv-last-section");
            rD.finish();

            // leftover fixes: auto-scroll help (help_autoScroll) in the reader
            ReaderActivity rC = reader("shacharis");
            if (rC.popup != null && rC.popup.isShowing()) { key(rC, KeyEvent.KEYCODE_DPAD_DOWN); key(rC, KeyEvent.KEYCODE_DPAD_CENTER); }
            rC.startAutoScroll();
            settle();
            rC.showHelp();
            settle();
            capture(rC, L + "32-autoscroll-help");
            rC.finish();
        }
    }
}
