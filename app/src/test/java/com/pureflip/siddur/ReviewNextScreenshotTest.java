package com.pureflip.siddur;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.KeyEvent;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.time.ZoneId;
import java.time.ZonedDateTime;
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
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReviewNextScreenshotTest {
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
        prefs.lang("en");
        prefs.layout("list");
        dir = new File(System.getProperty("reviewNext.dir", "/workspace/siddur/review-next/shots"));
        dir.mkdirs();
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false);
        Luach.clockOverride = null;
        Ui.setReadingFont("frank");
    }

    @After
    public void tearDown() {
        Luach.clockOverride = null;
        Ui.setReadingFont("frank");
    }

    private void shoot(BaseActivity a, String name) throws Exception {
        snapLines(a.getWindow().getDecorView());
        capture(a, name);
    }

    /** Mid-marquee still: do not snap to rest; advance past DELAY_MS so always() lines have moved. */
    private void shootMarquee(BaseActivity a, String name) throws Exception {
        ShadowLooper.idleMainLooper(Marquee.DELAY_MS + 500, TimeUnit.MILLISECONDS);
        capture(a, name);
    }

    private void capture(BaseActivity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        Bitmap b = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        File f = new File(dir, name + ".png");
        try (FileOutputStream out = new FileOutputStream(f)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        assertTrue(name, f.length() > 0);
    }

    private void assertPngsDiffer(String a, String b) throws Exception {
        byte[] ba = java.nio.file.Files.readAllBytes(new File(dir, a + ".png").toPath());
        byte[] bb = java.nio.file.Files.readAllBytes(new File(dir, b + ".png").toPath());
        assertFalse(a + " vs " + b + " should show mid-marquee movement", java.util.Arrays.equals(ba, bb));
    }

    private void key(BaseActivity a, int code) {
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        ShadowLooper.idleMainLooper(200, TimeUnit.MILLISECONDS);
    }

    private SettingsActivity settings() {
        SettingsActivity a = Robolectric.buildActivity(SettingsActivity.class, new Intent(ctx, SettingsActivity.class)).setup().get();
        SettingsD1Test.settle();
        return a;
    }

    private void openRow(SettingsActivity a, String key) {
        int row = 0;
        for (int i = 0; i < a.rows.size(); i++) {
            if (key.equals(a.rows.get(i).key)) {
                row = i;
                break;
            }
        }
        int guard = 0;
        while (a.rows.indexOf(a.getWindow().getDecorView().findFocus()) != row && guard++ < 20) {
            key(a, KeyEvent.KEYCODE_DPAD_DOWN);
        }
        key(a, KeyEvent.KEYCODE_DPAD_CENTER);
        SettingsD1Test.settle();
    }

    @Test
    public void shots() throws Exception {
        for (String lang : new String[] {"en", "he"}) {
            prefs.lang(lang);
            HomeActivity h = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
            SettingsD1Test.settle();
            ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS);
            shoot(h, "home-shema-card-" + lang);
            shootMarquee(h, "home-shema-card-" + lang + "-marquee");
            h.finish();
        }

        prefs.lang("en");
        SettingsActivity a = settings();
        openRow(a, "homeCards");
        assertTrue(a.cardsPopup != null && a.cardsPopup.isShowing());
        shoot(a, "settings-home-cards");
        a.cardsPopup.showEnd();
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS);
        a.cardsPopup.showEnd();
        shoot(a, "settings-home-cards-end");
        a.cardsPopup.dismiss();
        SettingsD1Test.settle();

        a = settings();
        openRow(a, "tefillahFont");
        assertTrue(a.choice().isShowing());
        shoot(a, "settings-font-picker");
        a.choice().dismiss(null);
        SettingsD1Test.settle();

        a = settings();
        openRow(a, "city");
        assertTrue(a.choice().isShowing());
        shoot(a, "city-use-my-location");
        a.choice().appendFilter("2");
        SettingsD1Test.settle();
        shoot(a, "city-search");
        a.choice().dismiss(null);
        SettingsD1Test.settle();

        a = settings();
        openRow(a, "nusach");
        shoot(a, "nusach-list-ari");
        a.choice().dismiss(null);
        SettingsD1Test.settle();

        a = settings();
        openRow(a, "hideNotes");
        shoot(a, "settings-hide-notes");

        AboutActivity about = Robolectric.buildActivity(AboutActivity.class, new Intent(ctx, AboutActivity.class)).setup().get();
        SettingsD1Test.settle();
        shoot(about, "about");

        Luach.clockOverride = ZonedDateTime.of(2026, 11, 23, 21, 30, 0, 0, ZoneId.of("America/New_York"));
        HomeActivity night = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS);
        shoot(night, "home-night-now-shema");
        shootMarquee(night, "home-night-now-shema-marquee");
        night.finish();
        Luach.clockOverride = null;

        // Same Shacharis paragraph in each tefillah typeface.
        for (String font : Prefs.FONTS) {
            prefs.font(font);
            Ui.setReadingFont(font);
            ReaderActivity r = Robolectric.buildActivity(ReaderActivity.class,
                    new Intent(ctx, ReaderActivity.class).putExtra("doc", "shacharis")).setup().get();
            for (int i = 0; i < 100 && Doc.cached(prefs.nusach(), "shacharis") == null; i++) {
                try { Thread.sleep(20); } catch (InterruptedException ignored) {}
                ShadowLooper.idleMainLooper();
            }
            SettingsD1Test.settle();
            ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
            shoot(r, "reader-shacharis-" + font);
            r.finish();
        }

        // "Remembered" city: after a locate, the chosen city stays in Settings (no new request at launch).
        prefs.city("jerusalem");
        prefs.israel(true);
        a = settings();
        shoot(a, "settings-city-remembered");
        a.finish();

        prefs.city("brooklyn");
        prefs.israel(false);
        prefs.nusach("ashkenaz");
        prefs.lang("en");
        prefs.theme("forest");
        prefs.layout("list");

        // Home with Sefiras HaOmer during omer (18 Nisan 5786, day 3).
        Luach.clockOverride = ZonedDateTime.of(2026, 4, 5, 10, 0, 0, 0, ZoneId.of("America/New_York"));
        HomeActivity ho = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS);
        shoot(ho, "home-omer-card");
        ho.finish();

        ReaderActivity ro = Robolectric.buildActivity(ReaderActivity.class,
                new Intent(ctx, ReaderActivity.class).putExtra("doc", "maariv").putExtra("section", "omer")
                        .putExtra("he", "ספירת העומר").putExtra("en", "Sefiras HaOmer")
                        .putExtra("para", paraOf("ashkenaz", "maariv", "omer3"))).setup().get();
        waitDoc(prefs.nusach(), "maariv");
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
        shoot(ro, "reader-omer-today");
        ro.finish();

        // Kiddush Levana midday on a window day (13 Teves 5786).
        Luach.clockOverride = ZonedDateTime.of(2026, 1, 2, 12, 0, 0, 0, ZoneId.of("America/New_York"));
        HomeActivity hl = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS);
        shoot(hl, "home-levana-card");
        hl.finish();

        ReaderActivity rl = Robolectric.buildActivity(ReaderActivity.class,
                new Intent(ctx, ReaderActivity.class).putExtra("doc", "maariv").putExtra("section", "levana")
                        .putExtra("he", "ברכת הלבנה").putExtra("en", "Kiddush Levana")).setup().get();
        waitDoc(prefs.nusach(), "maariv");
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
        shoot(rl, "reader-levana-maariv");
        rl.finish();

        // Sefard Kiddush Levana (Torat Emet 357), midday on the same window day.
        prefs.nusach("sefard");
        Luach.clockOverride = ZonedDateTime.of(2026, 1, 2, 12, 0, 0, 0, ZoneId.of("America/New_York"));
        HomeActivity hls = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS);
        shoot(hls, "home-levana-card-sefard");
        hls.finish();
        ReaderActivity rls = Robolectric.buildActivity(ReaderActivity.class,
                new Intent(ctx, ReaderActivity.class).putExtra("doc", "maariv").putExtra("section", "levana")
                        .putExtra("he", "קידוש לבנה").putExtra("en", "Kiddush Levana")).setup().get();
        waitDoc("sefard", "maariv");
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
        shoot(rls, "reader-levana-maariv-sefard");
        rls.finish();
        prefs.nusach("ashkenaz");

        // Ari Sefiras HaOmer from Torah Ohr 1940 (day 3).
        prefs.nusach("ari");
        Luach.clockOverride = ZonedDateTime.of(2026, 4, 5, 10, 0, 0, 0, ZoneId.of("America/New_York"));
        HomeActivity hoa = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS);
        shoot(hoa, "home-omer-card-ari");
        hoa.finish();
        ReaderActivity roa = Robolectric.buildActivity(ReaderActivity.class,
                new Intent(ctx, ReaderActivity.class).putExtra("doc", "maariv").putExtra("section", "omer")
                        .putExtra("he", "ספירת העומר").putExtra("en", "Sefiras HaOmer")
                        .putExtra("para", paraOf("ari", "maariv", "omer3"))).setup().get();
        waitDoc("ari", "maariv");
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
        shoot(roa, "reader-omer-today-ari");
        roa.finish();
        prefs.nusach("ashkenaz");

        // Shacharis Hallel on Rosh Chodesh (half) and Chanukah (whole).
        Luach.clockOverride = ZonedDateTime.of(2026, 1, 19, 12, 0, 0, 0, ZoneId.of("America/New_York"));
        ReaderActivity hr = Robolectric.buildActivity(ReaderActivity.class,
                new Intent(ctx, ReaderActivity.class).putExtra("doc", "shacharis").putExtra("section", "hallel")
                        .putExtra("he", "הלל").putExtra("en", "Hallel")
                        .putExtra("para", paraOf("ashkenaz", "shacharis", "hallelh"))).setup().get();
        waitDoc("ashkenaz", "shacharis");
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
        shoot(hr, "reader-hallel-rosh-chodesh");
        hr.finish();

        Luach.clockOverride = ZonedDateTime.of(2026, 12, 6, 12, 0, 0, 0, ZoneId.of("America/New_York"));
        ReaderActivity hc = Robolectric.buildActivity(ReaderActivity.class,
                new Intent(ctx, ReaderActivity.class).putExtra("doc", "shacharis").putExtra("section", "hallel")
                        .putExtra("he", "הלל").putExtra("en", "Hallel")
                        .putExtra("para", paraOf("ashkenaz", "shacharis", "hallelw"))).setup().get();
        waitDoc("ashkenaz", "shacharis");
        SettingsD1Test.settle();
        ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS);
        shoot(hc, "reader-hallel-chanukah");
        hc.finish();
        Luach.clockOverride = null;

        // Two-step theme picker: Light/Dark, then the Dark short list (dark theme in use), then Light.
        for (String lang : new String[] {"en", "he"}) {
            prefs.lang(lang);
            prefs.theme("teal");
            SettingsActivity st = settings();
            st.focusRow(1);
            SettingsD1Test.settle();
            st.rows.get(1).performClick();
            SettingsD1Test.settle();
            shoot(st, "theme-groups-" + lang);
            st.choice().pick(1);
            SettingsD1Test.settle();
            shoot(st, "theme-dark-list-" + lang);
            if ("en".equals(lang)) {
                st.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
                st.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
                SettingsD1Test.settle();
                st.choice().pick(0);
                SettingsD1Test.settle();
                shoot(st, "theme-light-list-en");
            }
            st.finish();
        }
        prefs.theme("forest");
        prefs.lang("en");
        prefs.layout("list");

        // toc / split / carousel must still look right after the list Now became two lines.
        // toc and split also need a mid-marquee frame of the overflowing Shema name.
        Luach.clockOverride = null;
        for (String layout : new String[] {"toc", "split", "carousel"}) {
            prefs.layout(layout);
            HomeActivity lay = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
            SettingsD1Test.settle();
            ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS);
            shoot(lay, "home-" + layout);
            if ("toc".equals(layout) || "split".equals(layout)) {
                shootMarquee(lay, "home-" + layout + "-shema-marquee");
                assertPngsDiffer("home-" + layout, "home-" + layout + "-shema-marquee");
            }
            lay.finish();
        }
        prefs.layout("list");
    }

    private static void snapLines(View v) {
        if (v instanceof Line) {
            ((Line) v).snapToRest();
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                snapLines(g.getChildAt(i));
            }
        }
    }

    private void waitDoc(String nusach, String doc) {
        for (int i = 0; i < 100 && Doc.cached(nusach, doc) == null; i++) {
            try { Thread.sleep(20); } catch (InterruptedException ignored) {}
            ShadowLooper.idleMainLooper();
        }
    }

    private int paraOf(String nusach, String doc, String cond) throws Exception {
        Doc d = Doc.loadSync(ctx, nusach, doc);
        for (int i = 0; i < d.items.size(); i++) {
            String[] c = d.items.get(i).cond;
            if (c == null) continue;
            for (String t : c) {
                if (cond.equals(t)) {
                    return i;
                }
            }
        }
        return -1;
    }
}
