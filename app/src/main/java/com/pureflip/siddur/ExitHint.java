package com.pureflip.siddur;

import android.content.Context;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * Home screen "Press again to exit": a small rounded card just above the soft-key bar. Back once shows it;
 * Back again within {@link #WINDOW_MS} exits. It fades away on its own, or as soon as any other key is pressed.
 * Not focusable and no scrim, so the screen under it keeps working.
 *
 * <p>While it is showing, the home body keeps a gap of this card's height plus a little space, so the card
 * never covers a list row, the Now card, or the carousel card. That gap is cleared when the card is gone.
 */
final class ExitHint {
    static final long WINDOW_MS = 2000L;
    static final long FADE_MS = 150L;
    /** Space between the card and the soft-key bar. */
    static final float GAP_BAR_DP = 10.0f;
    /** Space between the home content and the top of the card. */
    static final float GAP_CONTENT_DP = 6.0f;

    private final FrameLayout host;
    private final View content;
    private final TextView card;
    private final int barPx;
    private final String lang;
    private final String palId;
    private long until;
    private boolean showing;
    private int savedPad = -1;
    private Runnable afterReserve;
    private final Runnable timeout = new Runnable() {
        @Override
        public void run() {
            hide();
        }
    };

    ExitHint(Context c, FrameLayout host, View content, Pal p, String lang, int barPx) {
        this.host = host;
        this.content = content;
        this.barPx = barPx;
        this.lang = lang;
        this.palId = p.id;
        TextView t = Ui.text(c, Str.get(lang, "pressAgainToExit"), 13.5f, p.ink, Ui.face(lang, 600));
        t.setSingleLine(true);
        t.setGravity(Gravity.CENTER);
        if (Str.rtl(lang)) {
            t.setTextDirection(View.TEXT_DIRECTION_RTL);
            t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        }
        int h = Ui.dp(c, 14.0f);
        int v = Ui.dp(c, 8.0f);
        t.setPadding(h, v, h, v);
        // Same card as the app's pop-ups: pop colour, 14 dp corners, soft shadow, thin accent edge.
        t.setBackground(Ui.round(c, p.pop, 14.0f, p.acc, 1.0f));
        t.setElevation(Ui.dp(c, 8.0f));
        t.setFocusable(false);
        t.setClickable(false);
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        this.card = t;
    }

    boolean sameStyle(Pal p, String lang) {
        return this.palId.equals(p.id) && this.lang.equals(lang);
    }

    void setAfterReserve(Runnable r) {
        this.afterReserve = r;
    }

    boolean isShowing() {
        return this.showing;
    }

    /** True while a second Back would exit. */
    boolean armed() {
        return this.showing && SystemClock.uptimeMillis() < this.until;
    }

    TextView view() {
        return this.card;
    }

    void show() {
        this.until = SystemClock.uptimeMillis() + WINDOW_MS;
        this.card.removeCallbacks(this.timeout);
        if (!this.showing) {
            this.showing = true;
            this.card.animate().cancel();
            if (this.card.getParent() == null) {
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                lp.bottomMargin = this.barPx + Ui.dp(this.card.getContext(), GAP_BAR_DP);
                int side = Ui.dp(this.card.getContext(), 12.0f);
                lp.leftMargin = side;
                lp.rightMargin = side;
                this.host.addView(this.card, lp);
            }
            reserve();
            this.card.setAlpha(0.0f);
            this.card.setTranslationY(Ui.dp(this.card.getContext(), 6.0f));
            this.card.animate().alpha(1.0f).translationY(0.0f).setDuration(FADE_MS).start();
            if (this.afterReserve != null) {
                this.content.post(this.afterReserve);
            }
        }
        this.card.postDelayed(this.timeout, WINDOW_MS);
    }

    void hide() {
        hide(false);
    }

    /** Drop the card at once (leaving the screen, or rebuilding the hint). */
    void hideImmediate() {
        hide(true);
    }

    private void hide(boolean immediate) {
        this.card.removeCallbacks(this.timeout);
        if (!this.showing && this.card.getParent() == null) {
            release();
            return;
        }
        this.showing = false;
        this.until = 0L;
        this.card.animate().cancel();
        if (immediate) {
            this.card.setAlpha(0.0f);
            this.card.setTranslationY(0.0f);
            detach();
            return;
        }
        this.card.animate().alpha(0.0f).setDuration(FADE_MS).withEndAction(new Runnable() {
            @Override
            public void run() {
                if (!showing) {
                    detach();
                }
            }
        }).start();
    }

    /** Height of the gap kept at the bottom of the home body, or 0 when the card is gone. */
    int reservedPx() {
        return this.savedPad < 0 ? 0 : this.content.getPaddingBottom() - this.savedPad;
    }

    private void reserve() {
        Context c = this.card.getContext();
        int side = Ui.dp(c, 12.0f);
        int maxW = this.host.getWidth() > 0 ? this.host.getWidth() - side * 2 : Ui.dp(c, 240.0f) - side * 2;
        if (maxW < 1) {
            maxW = Ui.dp(c, 200.0f);
        }
        this.card.measure(View.MeasureSpec.makeMeasureSpec(maxW, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int space = this.card.getMeasuredHeight() + Ui.dp(c, GAP_BAR_DP) + Ui.dp(c, GAP_CONTENT_DP);
        if (this.savedPad < 0) {
            this.savedPad = this.content.getPaddingBottom();
        }
        this.content.setPadding(this.content.getPaddingLeft(), this.content.getPaddingTop(),
                this.content.getPaddingRight(), this.savedPad + space);
    }

    private void release() {
        if (this.savedPad < 0) {
            return;
        }
        this.content.setPadding(this.content.getPaddingLeft(), this.content.getPaddingTop(),
                this.content.getPaddingRight(), this.savedPad);
        this.savedPad = -1;
    }

    private void detach() {
        if (this.card.getParent() != null) {
            this.host.removeView(this.card);
        }
        release();
    }
}
