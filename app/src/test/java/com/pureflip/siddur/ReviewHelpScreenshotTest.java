package com.pureflip.siddur;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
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
public class ReviewHelpScreenshotTest {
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
        dir = new File(System.getProperty("review.help.dir", "/workspace/siddur/review-help"));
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

    private SettingsActivity settings() {
        SettingsActivity a = Robolectric.buildActivity(SettingsActivity.class,
                new Intent(ctx, SettingsActivity.class)).setup().get();
        settle();
        return a;
    }

    private void focus(SettingsActivity a, String key) {
        SetRow row = a.row(key);
        a.focusRow(a.rows.indexOf(row));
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

    @Test
    public void settingsHelpAndHideNotesPopup() throws Exception {
        SettingsActivity a = settings();
        focus(a, "hideNotes");
        capture(a, "01-settings-help-hide-notes");
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SOFT_LEFT));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SOFT_LEFT));
        settle();
        capture(a, "02-help-hide-notes");
        a.finish();
    }

    @Test
    public void settingsChevronsAtTop() throws Exception {
        SettingsActivity a = settings();
        focus(a, "theme");
        capture(a, "03-settings-chevrons");
        a.finish();
    }

    @Test
    public void cardsPopupScrollCue() throws Exception {
        SettingsActivity a = settings();
        a.row("homeCards").performClick();
        settle();
        capture(a, "04-cards-scroll-cue");
        a.finish();
    }

    @Test
    public void themeSubmenuChevrons() throws Exception {
        SettingsActivity a = settings();
        a.row("theme").performClick();
        settle();
        capture(a, "05-theme-submenu");
        a.choice().pick(0);
        settle();
        capture(a, "05b-theme-light-colors");
        a.finish();
    }

    private static View findSetRow(View root, String key) {
        if (root instanceof SetRow && key.equals(((SetRow) root).key)) {
            return root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findSetRow(g.getChildAt(i), key);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private void softLeft(BaseActivity a) {
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SOFT_LEFT));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SOFT_LEFT));
        settle();
    }

    @Test
    public void moreScreensWithHelp() throws Exception {
        HomeActivity home = Robolectric.buildActivity(HomeActivity.class,
                new Intent(ctx, HomeActivity.class)).setup().get();
        settle();
        softLeft(home);
        capture(home, "06-home-menu");
        home.finish();

        HelpActivity help = Robolectric.buildActivity(HelpActivity.class,
                new Intent(ctx, HelpActivity.class)).setup().get();
        settle();
        capture(help, "06b-help-page-top");
        // Scroll so later sections are fully on screen for review (Davening, Reminders, then the end).
        int slack = 4;
        help.scroll.scrollToY(Math.max(0, help.heads.get(2).getTop() - slack), false);
        settle();
        capture(help, "06c-help-page-davening");
        help.scroll.scrollToY(Math.max(0, help.heads.get(5).getTop() - slack), false);
        settle();
        capture(help, "06d-help-page-reminders");
        int childH = help.scroll.getChildAt(0).getHeight();
        int vis = help.scroll.getHeight();
        help.scroll.scrollToY(Math.max(0, childH - vis), false);
        settle();
        capture(help, "06e-help-page-bottom");
        help.finish();

        try {
            Doc.loadSync(ctx, prefs.nusach(), "shacharis");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        Intent ri = new Intent(ctx, ReaderActivity.class).putExtra("doc", "shacharis");
        ReaderActivity reader = Robolectric.buildActivity(ReaderActivity.class, ri).setup().get();
        settle();
        softLeft(reader);
        capture(reader, "07-reader-menu");
        if (reader.popup != null && reader.popup.isShowing()) {
            reader.popup.dismiss();
            settle();
        }
        reader.showHelp();
        settle();
        capture(reader, "07b-reader-help");
        if (reader.popup != null && reader.popup.isShowing()) {
            reader.popup.dismiss();
            settle();
        }
        reader.startAutoScroll();
        settle();
        reader.showHelp();
        settle();
        capture(reader, "08-autoscroll-help");
        reader.finish();

        prefs.rememberPlace(true);
        Luach luach = Luach.current(prefs);
        prefs.savePlace("shacharis", 40, luach.dailySlot(), ReminderTimes.heKey(luach.hebrewToday()),
                System.currentTimeMillis() - 5 * 60_000L);
        ReaderActivity resume = Robolectric.buildActivity(ReaderActivity.class, ri).setup().get();
        settle();
        capture(resume, "09-resume-dialog");
        resume.finish();

        prefs.lang("he");
        ReaderActivity resumeHe = Robolectric.buildActivity(ReaderActivity.class, ri).setup().get();
        settle();
        capture(resumeHe, "09b-resume-dialog");
        resumeHe.finish();
        prefs.lang("en");

        // Setup is the first-run screen; clear setup-done by using a fresh prefs would skip home.
        // Launch Setup directly.
        SetupActivity setup = Robolectric.buildActivity(SetupActivity.class,
                new Intent(ctx, SetupActivity.class)).setup().get();
        settle();
        softLeft(setup);
        capture(setup, "10-setup-help");
        setup.finish();

        ListActivity tehillim = Robolectric.buildActivity(ListActivity.class,
                new Intent(ctx, ListActivity.class).putExtra("kind", "tehillim")).setup().get();
        settle();
        softLeft(tehillim);
        capture(tehillim, "11-tehillim-help");
        tehillim.finish();

        ListActivity brachos = Robolectric.buildActivity(ListActivity.class,
                new Intent(ctx, ListActivity.class).putExtra("kind", "brachos")).setup().get();
        settle();
        softLeft(brachos);
        capture(brachos, "11b-brachos-help");
        brachos.finish();

        ListActivity bookmarks = Robolectric.buildActivity(ListActivity.class,
                new Intent(ctx, ListActivity.class).putExtra("kind", "bookmarks")).setup().get();
        settle();
        softLeft(bookmarks);
        capture(bookmarks, "11c-bookmarks-help");
        bookmarks.finish();

        java.util.List<Yahrzeit> list = new java.util.ArrayList<>();
        Yahrzeit y = Yahrzeit.create("ר׳ משה", 14, 12, 5783);
        y.benBas = "בן";
        y.father = "יעקב";
        y.kaddish = true;
        list.add(y);
        Yahrzeit.save(prefs, list);

        YahrzeitListActivity yl = Robolectric.buildActivity(YahrzeitListActivity.class,
                new Intent(ctx, YahrzeitListActivity.class)).setup().get();
        settle();
        softLeft(yl);
        capture(yl, "12-yahrzeit-list-menu");
        yl.finish();

        Intent det = new Intent(ctx, YahrzeitDetailActivity.class).putExtra("id", y.id);
        YahrzeitDetailActivity yd = Robolectric.buildActivity(YahrzeitDetailActivity.class, det).setup().get();
        settle();
        softLeft(yd);
        capture(yd, "13-yahrzeit-detail-menu");
        yd.finish();

        Intent ed = new Intent(ctx, YahrzeitEditActivity.class).putExtra("id", y.id);
        YahrzeitEditActivity ye = Robolectric.buildActivity(YahrzeitEditActivity.class, ed).setup().get();
        settle();
        capture(ye, "14-yahrzeit-edit-help");
        ye.showHelp();
        settle();
        capture(ye, "14b-yahrzeit-edit-help-popup");
        if (ye.popup != null && ye.popup.isShowing()) {
            ye.popup.dismiss();
            settle();
        }
        View yearRow = findSetRow(ye.body, "year");
        if (yearRow != null) {
            yearRow.requestFocus();
            settle();
            ye.showHelp();
            settle();
            capture(ye, "14c-yahrzeit-year-help");
            if (ye.popup != null && ye.popup.isShowing()) {
                ye.popup.dismiss();
                settle();
            }
        }
        View kad = findSetRow(ye.body, "sayKaddish");
        if (kad != null) {
            kad.requestFocus();
            settle();
            ye.showHelp();
            settle();
            capture(ye, "14d-yahrzeit-kaddish-help");
        }
        ye.finish();
    }
}
