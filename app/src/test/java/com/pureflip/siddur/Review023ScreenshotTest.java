package com.pureflip.siddur;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import java.io.IOException;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.TimeUnit;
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
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public class Review023ScreenshotTest {
    private Context ctx;
    private Prefs prefs;
    private File dir;

    @Before
    public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        prefs = new Prefs(ctx);
        prefs.setSetupDone();
        prefs.theme("forest");
        prefs.lang("he");
        prefs.layout("list");
        dir = new File(System.getProperty("review023.dir", "/workspace/siddur/review-0.2.3"));
        dir.mkdirs();
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false);
        Luach.clockOverride = java.time.ZonedDateTime.of(2026, 12, 6, 9, 0, 0, 0, java.time.ZoneId.of("America/New_York"));
        Ui.setReadingFont("frank");
        try {
            Doc.loadSync(ctx, "ashkenaz", "shacharis");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @After
    public void tearDown() {
        Luach.clockOverride = null;
        Ui.setReadingFont("frank");
        try {
            Doc.loadSync(ctx, "ashkenaz", "shacharis");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void settle() {
        for (int i = 0; i < 25; i++) {
            ShadowLooper.idleMainLooper();
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks();
        }
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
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
    public void resumeDialog() throws Exception {
        Luach luach = Luach.current(prefs);
        prefs.rememberPlace(true);
        prefs.savePlace("shacharis", 40, luach.dailySlot(), ReminderTimes.heKey(luach.hebrewToday()),
                System.currentTimeMillis() - 5 * 60_000L);
        Intent i = new Intent(ctx, ReaderActivity.class).putExtra("doc", "shacharis");
        ReaderActivity a = Robolectric.buildActivity(ReaderActivity.class, i).setup().get();
        settle();
        capture(a, "01-resume-dialog");
        a.finish();
    }

    @Test
    public void reminderSettings() throws Exception {
        ReminderSettingsActivity a = Robolectric.buildActivity(ReminderSettingsActivity.class,
                new Intent(ctx, ReminderSettingsActivity.class)).setup().get();
        settle();
        capture(a, "02-reminders-settings");
        a.finish();
    }

    @Test
    public void reminderTimesAndPicker() throws Exception {
        prefs.remindShema(true);
        prefs.shemaLeadMin(15);
        prefs.remindMincha(true);
        prefs.minchaLeadMin(20);
        ReminderSettingsActivity a = Robolectric.buildActivity(ReminderSettingsActivity.class,
                new Intent(ctx, ReminderSettingsActivity.class)).setup().get();
        settle();
        capture(a, "02b-reminders-times");
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
        settle();
        capture(a, "02c-time-picker");
        a.finish();
    }

    @Test
    public void yahrzeitListAndEdit() throws Exception {
        // Keep the earlier 03/04 files; richer examples are in 03b/03c/04b/04c.
        sampleYahrzeits();
        YahrzeitListActivity listA = Robolectric.buildActivity(YahrzeitListActivity.class,
                new Intent(ctx, YahrzeitListActivity.class)).setup().get();
        settle();
        capture(listA, "03b-yahrzeit-list");
        listA.finish();

        String id = Yahrzeit.load(prefs).get(0).id;
        Intent detail = new Intent(ctx, YahrzeitDetailActivity.class);
        detail.putExtra("id", id);
        YahrzeitDetailActivity det = Robolectric.buildActivity(YahrzeitDetailActivity.class, detail).setup().get();
        settle();
        capture(det, "03c-yahrzeit-detail");
        det.finish();

        Intent edit = new Intent(ctx, YahrzeitEditActivity.class);
        edit.putExtra("id", id);
        YahrzeitEditActivity editA = Robolectric.buildActivity(YahrzeitEditActivity.class, edit).setup().get();
        settle();
        capture(editA, "04b-yahrzeit-edit-top");
        editA.scrollBottomForTest();
        settle();
        capture(editA, "04c-yahrzeit-edit-bottom");
        editA.openYearPickerForTest();
        settle();
        capture(editA, "04d-year-picker");
        editA.finish();
    }

    private void sampleYahrzeits() {
        java.util.List<Yahrzeit> list = new java.util.ArrayList<>();
        Yahrzeit a = Yahrzeit.create("ר׳ משה", 14, 12, 5783);
        a.benBas = "בן";
        a.father = "יעקב";
        a.relation = "father";
        a.place = "בית עולם קראון הייטס";
        a.notes = "אמר תהלים כל יום";
        a.kaddish = true;
        list.add(a);
        Yahrzeit b = Yahrzeit.create("שרה", 7, 7, 0);
        b.benBas = "בת";
        b.father = "אברהם";
        b.relation = "mother";
        b.place = "בית החיים לייקווד";
        b.kaddish = false;
        list.add(b);
        Yahrzeit.save(prefs, list);
    }

    @Test
    public void autoScrollIndicator() throws Exception {
        Intent i = new Intent(ctx, ReaderActivity.class).putExtra("doc", "shacharis");
        ReaderActivity a = Robolectric.buildActivity(ReaderActivity.class, i).setup().get();
        settle();
        a.startAutoScroll();
        settle();
        capture(a, "05-auto-scroll");
        a.finish();
    }
}
