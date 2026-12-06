package com.pureflip.siddur;

import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.View;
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
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HomeListScrollTest {
    @Before
    public void setUp() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        Prefs prefs = new Prefs(ctx);
        prefs.setSetupDone();
        prefs.layout("list");
        prefs.theme("forest");
        prefs.city("brooklyn");
        prefs.israel(false);
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false);
        Luach.clockOverride = java.time.ZonedDateTime.of(
                2026, 1, 12, 12, 0, 0, 0, java.time.ZoneId.of("America/New_York"));
        Ui.setReadingFont("frank");
    }

    @After
    public void tearDown() {
        Luach.clockOverride = null;
        Ui.setReadingFont("frank");
    }

    @Test
    public void scrollingHomeListDrawsCardsBelowBrachos() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        HomeActivity h = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();

        RowList list = h.rowList;
        assertTrue("Now plus at least Shacharis..Bookmarks", list.rows.size() >= 8);
        // Every card, including those below Brachos, must be measured and laid out
        // even while they start off-screen (content taller than the 240x320 viewport).
        int lastBottom = 0;
        for (int i = 0; i < list.rows.size(); i++) {
            View row = list.rows.get(i);
            assertTrue("row " + i + " has a height", row.getHeight() > 0);
            assertTrue("row " + i + " is laid out below the previous one", row.getBottom() > lastBottom);
            lastBottom = row.getBottom();
        }
        assertTrue("list content is taller than the viewport", list.frame.getHeight() > list.scroll.getHeight());

        int brachos = -1;
        int shema = -1;
        for (int i = 0; i < h.shownForTest(); i++) {
            if ("brachos".equals(Names.HOME_ID[h.shownAtForTest(i)])) {
                brachos = i + 1; // +1: row 0 is the Now card
            }
            if (h.shownAtForTest(i) == Names.SHEMA) {
                shema = i + 1;
            }
        }
        assertTrue("Brachos is on the home list", brachos > 0);
        assertTrue("Shema is after Brachos", shema > brachos);

        // Instant scroll, same as after the list has to move to keep a lower row on screen.
        View shemaRow = list.rows.get(shema);
        int target = Math.max(0, shemaRow.getBottom() + list.column.getTop() + list.frame.getTop()
                + Ui.dp(h, 8.0f) - list.scroll.getHeight());
        list.scroll.scrollTo(0, target);
        SettingsD1Test.settle();
        assertTrue("the list actually scrolled", list.scroll.getScrollY() > 0);

        View root = h.getWindow().getDecorView();
        Bitmap bmp = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));

        int[] loc = new int[2];
        shemaRow.getLocationOnScreen(loc);
        int cx = loc[0] + shemaRow.getWidth() / 2;
        int cy = loc[1] + shemaRow.getHeight() / 2;
        assertTrue("Shema row should be on screen after the scroll",
                cy >= 0 && cy < bmp.getHeight() && cx >= 0 && cx < bmp.getWidth());

        int bg = h.pal.bg;
        int hits = 0;
        int x0 = Math.max(0, loc[0] + 4);
        int x1 = Math.min(bmp.getWidth(), loc[0] + shemaRow.getWidth() - 4);
        int y0 = Math.max(0, loc[1] + 2);
        int y1 = Math.min(bmp.getHeight(), loc[1] + shemaRow.getHeight() - 2);
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                if (!sameColor(bmp.getPixel(x, y), bg)) {
                    hits++;
                }
            }
        }
        assertTrue("Shema row is drawn after scroll, not a blank gap in the background color (hits="
                + hits + " at y=" + y0 + ".." + y1 + " scrollY=" + list.scroll.getScrollY() + ")", hits > 40);

        h.finish();
    }

    @Test
    public void homeListFillsDownToTheBar() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        HomeActivity h = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();

        RowList list = h.rowList;
        RowList.ClipScroll clipScroll = (RowList.ClipScroll) list.scroll;
        int listH = list.scroll.getHeight();
        Rect clip = clipScroll.contentClipRect();
        // At the top of the list a later card (Brachos) peeks under the bar.
        // The clip must run to the list bottom so there is no empty strip.
        assertTrue("clip fills to the bar at the top of the list; clip=" + clip
                        + " listH=" + listH,
                clip.bottom >= listH - 2);

        View root = h.getWindow().getDecorView();
        Bitmap bmp = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        View bar = (View) h.barOk.getParent();
        int[] bl = new int[2];
        bar.getLocationOnScreen(bl);
        int barTop = bl[1];
        int bg = h.pal.bg;
        int empty = 0;
        for (int y = barTop - 1; y >= 0; y--) {
            boolean onlyBg = true;
            for (int x = 8; x < bmp.getWidth() - 8; x++) {
                if (!sameColor(bmp.getPixel(x, y), bg)) {
                    onlyBg = false;
                    break;
                }
            }
            if (!onlyBg) {
                break;
            }
            empty++;
        }
        assertTrue("no empty strip above the soft-key bar (empty=" + empty + " barTop=" + barTop + ")",
                empty <= 4);

        h.finish();
    }

    @Test
    public void clipRectFollowsScrollY() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        HomeActivity h = Robolectric.buildActivity(HomeActivity.class, new Intent(ctx, HomeActivity.class)).setup().get();
        SettingsD1Test.settle();

        RowList list = h.rowList;
        View last = list.rows.get(list.rows.size() - 1);
        int target = Math.max(0, last.getBottom() + list.column.getTop() + list.frame.getTop()
                - list.scroll.getHeight());
        list.scroll.scrollTo(0, target);
        SettingsD1Test.settle();
        int scrollY = list.scroll.getScrollY();
        assertTrue("need a nonzero scroll to check the clip offset", scrollY > 0);

        RowList.ClipScroll clipScroll = (RowList.ClipScroll) list.scroll;
        Rect clip = clipScroll.contentClipRect();
        int scrollX = list.scroll.getScrollX();
        assertTrue("clip left/top are offset by scrollX/scrollY, not left at 0; clip=" + clip
                + " scrollY=" + scrollY,
                clip.left == list.scroll.getPaddingLeft() + scrollX
                        && clip.top == list.scroll.getPaddingTop() + scrollY);
        assertTrue("clip bottom stays in the visible window in content space; clip=" + clip
                + " scrollY=" + scrollY,
                clip.bottom > scrollY && clip.bottom <= scrollY + list.scroll.getHeight());
        // The broken clip used viewport coordinates, so at scrollY>0 its top was ~0
        // and the bottom of the viewport was cut off.
        assertTrue("clip top must not stay at 0 after a scroll", clip.top >= scrollY);

        h.finish();
    }

    private static boolean sameColor(int a, int b) {
        return Color.red(a) / 8 == Color.red(b) / 8
                && Color.green(a) / 8 == Color.green(b) / 8
                && Color.blue(a) / 8 == Color.blue(b) / 8;
    }
}
