package com.pureflip.siddur;

import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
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

/**
 * Settings uses SmoothScroll. A sliced next card must not leave a 3–4 dp
 * rounded cap (blank box) under a section header, which is what showed on
 * the phone in 0.2.3 after the home-list clip fix.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SettingsClipTest {

    @Before
    public void setUp() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        Prefs prefs = new Prefs(ctx);
        prefs.setSetupDone();
        prefs.layout("list");
        prefs.theme("purple");
        prefs.city("brooklyn");
        prefs.israel(false);
        prefs.lang("en");
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(false);
        Ui.setReadingFont("frank");
    }

    @After
    public void tearDown() {
        Ui.setReadingFont("frank");
    }

    @Test
    public void noCardSliverUnderSectionHeaderAtTop() {
        SettingsActivity a = settings();
        // Default focus is the first row; Siddur's card peeks under its header
        // on the 240x320 phone (see bug-reports/adb/settings-01-open.png).
        assertNoCardSliver(a, "top");
        assertClipStopsAtIncompleteCard(a);
        a.finish();
    }

    @Test
    public void noCardSliverAfterMovingToHomeCardsAndRememberPlace() {
        SettingsActivity a = settings();
        a.focusRow(4); // home cards — last row of the first card
        SettingsD1Test.settle();
        assertNoCardSliver(a, "homeCards");
        assertClipStopsAtIncompleteCard(a);

        a.focusRow(9); // remember my place — last row of the Siddur card
        SettingsD1Test.settle();
        assertNoCardSliver(a, "rememberPlace");
        assertClipStopsAtIncompleteCard(a);

        a.focusRow(10); // language — first row of General
        SettingsD1Test.settle();
        assertNoCardSliver(a, "language");
        assertClipStopsAtIncompleteCard(a);
        a.finish();
    }

    @Test
    public void lonelySectionHeaderIsClippedAwayWhenItsCardDoesNotFit() {
        SettingsActivity a = settings();
        SmoothScroll s = a.scroll;
        ViewGroup content = (ViewGroup) s.getChildAt(0);
        View head = childWithTag(content, "head:General");
        View card = childWithTag(content, "card:General");
        assertTrue("General header and card exist", head != null && card != null);
        View firstRow = firstTallChild(card);
        assertTrue("General card has a row", firstRow != null);

        int listH = s.getHeight();
        int listBottom = contentBottom(s);
        // Put 4 px of the General card in the content viewport (above the
        // cue band) so the header is fully on screen but no row of that card
        // fully fits — the phone's remaining cap case (v024-down-10.png).
        int target = head.getBottom() + 4 - listBottom;
        assertTrue("can scroll to a lonely-header position, target=" + target
                        + " headTop=" + head.getTop() + " listH=" + listH
                        + " listBottom=" + listBottom,
                target > 0 && target <= head.getTop());
        s.scrollToY(target, false);
        SettingsD1Test.settle();
        listBottom = contentBottom(s);

        int origin = content.getTop() + Math.round(content.getTranslationY()) - s.getScrollY();
        int headTop = head.getTop() + origin;
        int headBottom = head.getBottom() + origin;
        int rowBottom = firstRow.getBottom() + card.getTop() + origin;
        assertTrue("header is fully in the viewport",
                headTop >= -2 && headBottom <= listBottom + 2);
        assertTrue("first General row is not fully in the viewport",
                rowBottom > listBottom + 2);

        Rect clip = s.contentClipRect();
        int clipBottom = clip.bottom - s.getScrollY();
        assertTrue("clip must stop above the lonely header, not at the card top; clipBottom="
                        + clipBottom + " headTop=" + headTop + " headBottom=" + headBottom
                        + " cardTop=" + (card.getTop() + origin) + " clip=" + clip,
                clipBottom <= headTop + 2);
        assertNoCardSliver(a, "lonelyGeneralHeader");
        a.finish();
    }

    @Test
    public void firstRowOfGeneralCardStaysFullyVisibleWhenFocused() {
        SettingsActivity a = settings();
        a.focusRow(10); // language, first row of General
        SettingsD1Test.settle();
        SetRow row = a.rows.get(10);
        ViewGroup content = (ViewGroup) a.scroll.getChildAt(0);
        int origin = content.getTop() + Math.round(content.getTranslationY()) - a.scroll.getScrollY();
        int listBottom = contentBottom(a.scroll);
        int listTop = contentTop(a.scroll);
        int top = row.getTop() + ((View) row.getParent()).getTop() + origin;
        int bottom = top + row.getHeight();
        assertTrue("Language must be fully on screen when focused; top=" + top
                        + " bottom=" + bottom + " listTop=" + listTop
                        + " listBottom=" + listBottom
                        + " virtY=" + a.scroll.endScrollY(),
                top >= listTop - 2 && bottom <= listBottom + 2);
        assertNoCardSliver(a, "languageFocused");
        a.finish();
    }

    @Test
    public void firstRowPeekFillsToTheBar() {
        SettingsActivity a = settings();
        SmoothScroll s = a.scroll;
        ViewGroup content = (ViewGroup) s.getChildAt(0);
        View card = childWithTag(content, "card:General");
        View firstRow = firstTallChild(card);
        assertTrue("General card has a row", card != null && firstRow != null);
        int listH = s.getHeight();
        int listBottom = contentBottom(s);
        int peek = Ui.minPeek(s.getContext()) + 8;
        int target = card.getTop() + firstRow.getTop() + peek - listBottom;
        assertTrue("can scroll to a peek position, target=" + target, target > 0);
        s.scrollToY(target, false);
        SettingsD1Test.settle();
        listBottom = contentBottom(s);
        int origin = content.getTop() + Math.round(content.getTranslationY()) - s.getScrollY();
        int rowTop = firstRow.getTop() + card.getTop() + origin;
        int visible = listBottom - rowTop;
        assertTrue("Language peeks by about " + peek + " px, visible=" + visible, visible >= Ui.minPeek(s.getContext()));
        Rect clip = s.contentClipRect();
        int clipBottom = clip.bottom - s.getScrollY();
        assertTrue("clip fills to the content edge (above the cue) when a real row peeks; clipBottom="
                        + clipBottom + " listBottom=" + listBottom,
                clipBottom >= listBottom - 2);
        assertNoCardSliver(a, "generalRowPeek");
        a.finish();
    }

    @Test
    public void clipRectUsesChildTranslationNotRawViewport() {
        SettingsActivity a = settings();
        a.focusRow(a.rows.size() - 1);
        SettingsD1Test.settle();
        SmoothScroll s = a.scroll;
        int virt = s.endScrollY();
        assertTrue("need a scrolled Settings list, endScrollY=" + virt, virt > 0);
        Rect clip = s.contentClipRect();
        // mScrollY stays 0; translation carries the offset. The clip is in
        // content space, so with scrollY=0 its top is the padding (~0).
        int expectTop = s.getPaddingTop() + (s.moreAbove() ? s.cueReserve() : 0) + s.getScrollY();
        assertTrue("clip=" + clip + " virtY=" + virt + " expectTop=" + expectTop,
                clip.top == expectTop);
        assertTrue("clip bottom stays in the visible window; clip=" + clip,
                clip.bottom > clip.top && clip.bottom <= s.getScrollY() + s.getHeight());
        a.finish();
    }

    private static SettingsActivity settings() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        SettingsActivity a = Robolectric.buildActivity(SettingsActivity.class,
                new Intent(ctx, SettingsActivity.class)).setup().get();
        SettingsD1Test.settle();
        return a;
    }

    private static void assertClipStopsAtIncompleteCard(SettingsActivity a) {
        SmoothScroll s = a.scroll;
        ViewGroup content = (ViewGroup) s.getChildAt(0);
        Rect clip = s.contentClipRect();
        int origin = content.getTop() + Math.round(content.getTranslationY()) - s.getScrollY();
        int listBottom = contentBottom(s);
        int slop = 2;
        for (int i = 0; i < content.getChildCount(); i++) {
            View v = content.getChildAt(i);
            Object tag = v.getTag();
            if (!(tag instanceof String) || !((String) tag).startsWith("card:")) {
                continue;
            }
            int cardTop = v.getTop() + origin;
            int cardBottom = v.getBottom() + origin;
            if (cardTop >= listBottom || cardBottom <= 0) {
                continue;
            }
            // A card with no full row may still peek by minPeek; that is allowed
            // to fill down to the bar. Only a cap-only sliver must be hidden.
            boolean anyFull = false;
            boolean anyPeek = false;
            int minPeek = Ui.minPeek(s.getContext());
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int j = 0; j < g.getChildCount(); j++) {
                    View inner = g.getChildAt(j);
                    if (inner.getVisibility() != View.VISIBLE || inner.getHeight() <= 2) {
                        continue;
                    }
                    int it = inner.getTop() + cardTop;
                    int ib = inner.getBottom() + cardTop;
                    int visible = Math.min(ib, listBottom) - Math.max(it, 0);
                    if (visible >= inner.getHeight() - slop && visible > 0) {
                        anyFull = true;
                        break;
                    }
                    if (ib > listBottom && it < listBottom && visible >= minPeek) {
                        anyPeek = true;
                    }
                }
            }
            if (!anyFull && anyPeek) {
                int clipBottom = clip.bottom - s.getScrollY();
                assertTrue("substantial peek should fill to the content edge; clip=" + clip
                                + " listBottom=" + listBottom + " card=" + tag,
                        clipBottom >= listBottom - slop);
            } else if (!anyFull && cardTop < listBottom) {
                int clipBottom = clip.bottom - s.getScrollY();
                assertTrue("clip enters card " + tag + " with no full row; clip=" + clip
                                + " cardTop=" + cardTop + " cardBottom=" + cardBottom
                                + " virtY=" + s.endScrollY(),
                        clipBottom <= cardTop + slop);
                // A clip that sits on the card top still leaked a 3–4 px
                // rounded cap on the phone. The clip must stop above the
                // preceding section header as well (unless this card holds focus).
                View head = i > 0 ? content.getChildAt(i - 1) : null;
                if (head != null && !SmoothScroll.containsFocus(v)
                        && head.getTag() instanceof String
                        && ((String) head.getTag()).startsWith("head:")) {
                    int headTop = head.getTop() + origin;
                    assertTrue("lonely header " + head.getTag()
                                    + " must be clipped away; clipBottom=" + clipBottom
                                    + " headTop=" + headTop + " cardTop=" + cardTop,
                            clipBottom <= headTop + slop);
                }
            }
        }
    }

    private static void assertNoCardSliver(SettingsActivity a, String where) {
        View root = a.getWindow().getDecorView();
        Bitmap bmp = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        int card = a.pal.card;
        int barTop = barTop(a, bmp.getHeight());
        int sliverStart = -1;
        int sliverH = 0;
        int y = 0;
        while (y < barTop) {
            boolean isCard = cardRow(bmp, y, card);
            if (isCard) {
                int start = y;
                while (y < barTop && cardRow(bmp, y, card)) {
                    y++;
                }
                int h = y - start;
                // The top 3 dp of a real card is also a short "card" band
                // (rounded corners + padding) before the first row's text.
                // A leftover sliver is isolated: after it, the page background
                // runs most of the way down to the soft-key bar.
                if (h >= 2 && h <= 10 && isolatedCap(bmp, y, barTop, card, a.pal.bg)) {
                    sliverStart = start;
                    sliverH = h;
                    break;
                }
            } else {
                y++;
            }
        }
        if (sliverStart >= 0) {
            try {
                java.io.File out = new java.io.File("/workspace/siddur/bug-reports/adb/test-sliver-" + where + ".png");
                java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.close();
            } catch (Exception ignored) {
            }
        }
        assertTrue("thin card sliver (blank rounded cap) at y=" + sliverStart
                        + " h=" + sliverH + " where=" + where
                        + " barTop=" + barTop + " scrollY=" + a.scroll.endScrollY()
                        + " clip=" + a.scroll.contentClipRect(),
                sliverStart < 0);
    }

    /** First y of the dark soft-key bar, or the bitmap bottom. */
    private static int barTop(SettingsActivity a, int height) {
        if (a.barOk != null) {
            int[] loc = new int[2];
            a.barOk.getLocationOnScreen(loc);
            if (loc[1] > 0 && loc[1] < height) {
                return loc[1];
            }
        }
        return height;
    }

    private static boolean isolatedCap(Bitmap bmp, int after, int barTop, int card, int bg) {
        int bgRows = 0;
        int moreCard = 0;
        int rows = Math.max(0, barTop - after);
        for (int y = after; y < barTop; y++) {
            if (cardRow(bmp, y, card)) {
                moreCard++;
            } else if (bgRow(bmp, y, bg)) {
                bgRows++;
            }
        }
        if (rows < 20) {
            return false; // too close to the bar to judge
        }
        // Real cards have more card-colored rows shortly after their cap.
        return moreCard <= 2 && bgRows * 2 > rows;
    }

    private static boolean bgRow(Bitmap bmp, int y, int bg) {
        int hits = 0;
        int w = bmp.getWidth();
        for (int x = 16; x < w - 16; x++) {
            if (close(bmp.getPixel(x, y), bg)) {
                hits++;
            }
        }
        return hits > (w - 32) / 2;
    }

    private static boolean cardRow(Bitmap bmp, int y, int card) {

        int hits = 0;
        int w = bmp.getWidth();
        for (int x = 16; x < w - 16; x++) {
            if (close(bmp.getPixel(x, y), card)) {
                hits++;
            }
        }
        return hits > (w - 32) / 3;
    }

    private static View childWithTag(ViewGroup parent, String tag) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View v = parent.getChildAt(i);
            if (tag.equals(v.getTag())) {
                return v;
            }
        }
        return null;
    }

    private static View firstTallChild(View card) {
        if (!(card instanceof ViewGroup)) {
            return null;
        }
        ViewGroup g = (ViewGroup) card;
        for (int i = 0; i < g.getChildCount(); i++) {
            View v = g.getChildAt(i);
            if (v.getVisibility() == View.VISIBLE && v.getHeight() > 2) {
                return v;
            }
        }
        return null;
    }

    private static boolean close(int a, int b) {
        return Math.abs(Color.red(a) - Color.red(b)) < 12
                && Math.abs(Color.green(a) - Color.green(b)) < 12
                && Math.abs(Color.blue(a) - Color.blue(b)) < 12;
    }

    /** Content viewport bottom, above a reserved cue band when more is below. */
    static int contentBottom(SmoothScroll s) {
        int bottom = s.getHeight() - s.getPaddingBottom();
        if (s.moreBelow()) {
            bottom -= s.cueReserve();
        }
        return bottom;
    }

    /** Content viewport top, below a reserved cue band when more is above. */
    static int contentTop(SmoothScroll s) {
        int top = s.getPaddingTop();
        if (s.moreAbove()) {
            top += s.cueReserve();
        }
        return top;
    }
}
