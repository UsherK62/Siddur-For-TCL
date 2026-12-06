package com.pureflip.siddur;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.content.Context;
import android.graphics.Rect;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.ArrayList;

/**
 * A ScrollView that only moves when we tell it to, with one animation curve: scrollY over 180 ms,
 * DecelerateInterpolator(1.6). Built-in "scroll the focused child into view" is switched off so the
 * owner can aim at where a row <i>will</i> be once its expand / collapse animation ends.
 */
final class SmoothScroll extends ScrollView {
    static final long DURATION = 180L;
    private ValueAnimator anim;
    private int target = -1;
    private final ScrollCue cue = new ScrollCue();
    private int cueBg;
    private int cueArrow;

    SmoothScroll(Context context) {
        super(context);
        setFillViewport(true);
        setVerticalScrollBarEnabled(false);
        setOverScrollMode(View.OVER_SCROLL_NEVER);
        setFocusable(false);
        // Do not clip children to the unscrolled viewport; that hid fully-scrolled
        // last rows in popups (Shema / Tehillim / Bookmarks) during bitmap capture.
        setClipChildren(false);
        setClipToPadding(false);
    }

    /** Where the view will rest: the running animation's end, or the current scrollY. */
    int endScrollY() {
        return this.target >= 0 ? this.target : this.virtY;
    }

    /**
     * Content offset, applied as the child's translationY rather than ScrollView's
     * mScrollY. A non-zero mScrollY makes the framework clip the canvas to
     * {@code scrollY..height}, which hides the top of the already-scrolled list.
     */
    private int virtY;

    private void applyScroll(int y) {
        y = Math.max(0, y);
        this.virtY = y;
        super.scrollTo(0, 0);
        View child = getChildAt(0);
        if (child != null) {
            child.setTranslationY(-y);
        }
        invalidate();
    }

    /** Draw a reserved cue band and a small arrow at an edge that still has more to scroll to. 0 disables it. */
    void edgeCue(int background, int arrow) {
        this.cueBg = background;
        this.cueArrow = arrow;
        invalidate();
    }

    /** Reserved cue-band height when cues are on, otherwise 0. */
    int cueReserve() {
        return this.cueBg != 0 ? Ui.cueBand(getContext()) : 0;
    }

    boolean moreAbove() {
        return endScrollY() > 1;
    }

    boolean moreBelow() {
        View child = getChildAt(0);
        if (child == null) {
            return false;
        }
        int vis = Math.max(0, getHeight() - getPaddingTop() - getPaddingBottom());
        return endScrollY() + vis < child.getHeight() - 1;
    }

    void scrollToY(int y, boolean animate) {
        if (this.anim != null) {
            this.anim.cancel();
            this.anim = null;
        }
        y = Math.max(0, y);
        if (!animate || getHeight() == 0) {
            this.target = -1;
            applyScroll(y);
            return;
        }
        if (y == this.virtY) {
            this.target = -1;
            return;
        }
        this.target = y;
        final ValueAnimator a = ValueAnimator.ofInt(this.virtY, y);
        a.setDuration(DURATION);
        a.setInterpolator(new DecelerateInterpolator(1.6f));
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator v) {
                applyScroll((Integer) v.getAnimatedValue());
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (anim == a) {
                    anim = null;
                    target = -1;
                }
            }
        });
        this.anim = a;
        a.start();
    }

    /**
     * Largest height that ends on a complete visible child, at most {@code capPx}.
     * Used so a popup list never sizes itself to a sliced last row.
     */
    static int completeHeight(LinearLayout column, int capPx) {
        int fitted = 0;
        for (int i = 0; i < column.getChildCount(); i++) {
            View row = column.getChildAt(i);
            if (row.getVisibility() != View.VISIBLE) {
                continue;
            }
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) row.getLayoutParams();
            int h = lp.height > 0 ? lp.height : Math.max(row.getMeasuredHeight(), row.getHeight());
            int next = fitted + h + lp.topMargin + lp.bottomMargin;
            if (next > capPx && fitted > 0) {
                break;
            }
            fitted = next;
        }
        return fitted > 0 ? fitted : capPx;
    }

    /**
     * Clip applied in dispatchDraw. View.draw() has already translated the
     * canvas by (-scrollX, -scrollY). Settings also scrolls by translating
     * the child (virtY) and keeps mScrollY at 0, so the origin includes
     * translationY. The rect is in content coordinates (offset by scroll)
     * so a scrolled list is not clipped away (the original blank-box bug).
     *
     * The list fills down to the bar, or to the reserved cue band when there
     * is more below. A row that peeks by at least {@link Ui#minPeek} may be
     * sliced by that edge. A smaller sliver (just a rounded cap / card
     * padding) is hidden, and a section header with only such a cap under it
     * is hidden too, so elevation cannot paint a lone cap. Cards at or below
     * the clip have their elevation cleared for the duration of the draw.
     * When a cue is showing, the content clip is inset by {@link Ui#cueBand}
     * so the arrow sits on a solid band, never on text. {@link Ui#minPeek}
     * is measured against this inset viewport.
     */
    Rect contentClipRect() {
        int scrollX = getScrollX();
        int scrollY = getScrollY();
        int left = getPaddingLeft();
        int band = cueReserve();
        int top = getPaddingTop() + (band > 0 && moreAbove() ? band : 0);
        int right = getWidth() - getPaddingRight();
        int listBottom = getHeight() - getPaddingBottom() - (band > 0 && moreBelow() ? band : 0);
        int bottom = listBottom;
        View child = getChildAt(0);
        if (child instanceof ViewGroup) {
            ViewGroup column = (ViewGroup) child;
            int origin = column.getTop() + Math.round(column.getTranslationY()) - scrollY;
            int lastOk = top;
            int slop = 2;
            int minPeek = Ui.minPeek(getContext());
            boolean fillToBar = false;
            for (int i = 0; i < column.getChildCount(); i++) {
                View row = column.getChildAt(i);
                if (row.getVisibility() != View.VISIBLE) {
                    continue;
                }
                int rowTop = row.getTop() + origin;
                int rowBottom = row.getBottom() + origin;
                if (isRowGroup(row)) {
                    Peek p = peekGroup((ViewGroup) row, rowTop, rowBottom, top, listBottom, slop, minPeek);
                    if (p.fillToBar) {
                        fillToBar = true;
                        lastOk = listBottom;
                        break;
                    }
                    if (p.lastOk > lastOk) {
                        lastOk = p.lastOk;
                    }
                    if (p.capOnly) {
                        break;
                    }
                } else {
                    int visible = Math.min(rowBottom, listBottom) - Math.max(rowTop, top);
                    if (visible >= row.getHeight() - slop && visible > 0) {
                        View next = nextVisible(column, i);
                        // Hide a lone section header when its card has only a
                        // cap in the viewport (elevation would leak a sliver).
                        if (isRowGroup(next) && !containsFocus(next)
                                && !cardHasPeek(next, origin, top, listBottom, slop, minPeek)) {
                            break;
                        }
                        lastOk = Math.max(lastOk, Math.min(rowBottom, listBottom));
                    } else if (rowBottom > listBottom && rowTop < listBottom && visible >= minPeek) {
                        fillToBar = true;
                        lastOk = listBottom;
                    } else if (rowBottom > listBottom && rowTop < listBottom && visible > 0) {
                        break;
                    }
                }
            }
            if (fillToBar) {
                bottom = listBottom;
            } else if (lastOk > top) {
                bottom = Math.min(listBottom, lastOk);
            }
        }
        return new Rect(left + scrollX, top + scrollY, right + scrollX, bottom + scrollY);
    }

    static final class Peek {
        boolean fillToBar;
        boolean capOnly;
        int lastOk;
    }

    static Peek peekGroup(ViewGroup group, int rowTop, int rowBottom, int top, int listBottom,
            int slop, int minPeek) {
        Peek p = new Peek();
        p.lastOk = top;
        int innerOrigin = rowTop;
        boolean anyFull = false;
        int lastRowFull = top;
        int lastInnerBottom = innerOrigin;
        int tall = 0;
        boolean slicedPeek = false;
        boolean slicedCap = false;
        for (int j = 0; j < group.getChildCount(); j++) {
            View inner = group.getChildAt(j);
            if (inner.getVisibility() != View.VISIBLE || inner.getHeight() <= 2) {
                continue;
            }
            tall++;
            int it = inner.getTop() + innerOrigin;
            int ib = inner.getBottom() + innerOrigin;
            lastInnerBottom = ib;
            int visible = Math.min(ib, listBottom) - Math.max(it, top);
            if (visible >= inner.getHeight() - slop && visible > 0) {
                anyFull = true;
                lastRowFull = Math.max(lastRowFull, Math.min(ib, listBottom));
            } else if (ib > listBottom && it < listBottom && visible >= minPeek) {
                slicedPeek = true;
                break;
            } else if (ib > listBottom && it < listBottom && visible > 0) {
                slicedCap = true;
                break;
            }
        }
        if (slicedPeek) {
            p.fillToBar = true;
            p.lastOk = listBottom;
            return p;
        }
        if (anyFull) {
            if (!slicedCap && lastRowFull >= lastInnerBottom - slop
                    && rowBottom <= listBottom + slop) {
                p.lastOk = Math.min(rowBottom, listBottom);
            } else {
                p.lastOk = lastRowFull;
            }
        } else if (slicedCap || (rowTop < listBottom && rowBottom > listBottom)) {
            p.capOnly = true;
        } else if (tall == 0) {
            int visible = Math.min(rowBottom, listBottom) - Math.max(rowTop, top);
            if (visible >= group.getHeight() - slop && visible > 0) {
                p.lastOk = Math.min(rowBottom, listBottom);
            } else if (rowBottom > listBottom && rowTop < listBottom && visible >= minPeek) {
                p.fillToBar = true;
                p.lastOk = listBottom;
            } else if (rowBottom > listBottom && rowTop < listBottom && visible > 0) {
                p.capOnly = true;
            }
        }
        return p;
    }

    /** A vertical group of real rows (a Settings / reminder card), not a header. */
    static boolean isRowGroup(View view) {
        if (!(view instanceof LinearLayout) || view instanceof SetRow) {
            return false;
        }
        LinearLayout ll = (LinearLayout) view;
        if (ll.getOrientation() != LinearLayout.VERTICAL) {
            return false;
        }
        int tall = 0;
        for (int i = 0; i < ll.getChildCount(); i++) {
            View c = ll.getChildAt(i);
            if (c.getVisibility() == View.VISIBLE && c.getHeight() > 2) {
                tall++;
            }
        }
        return tall >= 1;
    }

    static boolean cardHasPeek(View card, int origin, int top, int listBottom, int slop, int minPeek) {
        if (!(card instanceof ViewGroup)) {
            return false;
        }
        ViewGroup group = (ViewGroup) card;
        int innerOrigin = card.getTop() + origin;
        for (int j = 0; j < group.getChildCount(); j++) {
            View inner = group.getChildAt(j);
            if (inner.getVisibility() != View.VISIBLE || inner.getHeight() <= 2) {
                continue;
            }
            int it = inner.getTop() + innerOrigin;
            int ib = inner.getBottom() + innerOrigin;
            int visible = Math.min(ib, listBottom) - Math.max(it, top);
            if (visible >= inner.getHeight() - slop && visible > 0) {
                return true;
            }
            if (ib > listBottom && it < listBottom && visible >= minPeek) {
                return true;
            }
        }
        return false;
    }

    static View nextVisible(ViewGroup column, int from) {
        for (int i = from + 1; i < column.getChildCount(); i++) {
            View v = column.getChildAt(i);
            if (v.getVisibility() == View.VISIBLE) {
                return v;
            }
        }
        return null;
    }

    static boolean containsFocus(View view) {
        if (view == null) {
            return false;
        }
        if (view.hasFocus() || view.isFocused()) {
            return true;
        }
        if (view instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) view;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (containsFocus(g.getChildAt(i))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Scroll position that keeps {@code [top, bottom]} in the content viewport
     * (outside reserved cue bands), with {@code slack} extra padding. Returns
     * the current position when the range is already fully visible.
     */
    int revealY(int top, int bottom, int slack) {
        int h = getHeight();
        int cur = endScrollY();
        if (h <= 0) {
            return cur;
        }
        View child = getChildAt(0);
        int childH = 0;
        if (child != null) {
            childH = Math.max(child.getHeight(), child.getMeasuredHeight());
        }
        int max = Math.max(0, childH - h);
        int t = top - slack;
        int b = bottom + slack;
        if (inContentWindow(t, b, cur, h, childH)) {
            return cur;
        }
        int to = yForTop(t, h);
        if (b > windowBottom(to, h, childH)
                && (b - t) <= windowBottom(to, h, childH) - windowTop(to, h)) {
            to = yForBottom(b, h, childH);
            if (t < windowTop(to, h)) {
                to = yForTop(t, h);
            }
        }
        return Math.max(0, Math.min(max, to));
    }

    private boolean inContentWindow(int t, int b, int y, int h, int childH) {
        return t >= windowTop(y, h) && b <= windowBottom(y, h, childH);
    }

    private int windowTop(int y, int h) {
        int band = cueReserve();
        return y + getPaddingTop() + (band > 0 && y > 1 ? band : 0);
    }

    private int windowBottom(int y, int h, int childH) {
        int vis = h - getPaddingTop() - getPaddingBottom();
        boolean below = childH > 0 && y + vis < childH - 1;
        int band = cueReserve();
        return y + h - getPaddingBottom() - (band > 0 && below ? band : 0);
    }

    private int yForTop(int t, int h) {
        int band = cueReserve();
        int pad = getPaddingTop();
        if (t <= pad) {
            return 0;
        }
        // Scrolling past 0 shows the top cue, so sit the content below that band.
        return Math.max(0, t - pad - band);
    }

    private int yForBottom(int b, int h, int childH) {
        int vis = h - getPaddingTop() - getPaddingBottom();
        int band = cueReserve();
        int raw = b - (h - getPaddingBottom());
        raw = Math.max(0, raw);
        boolean below = childH > 0 && raw + vis < childH - 1;
        if (band > 0 && below) {
            raw = b - (h - getPaddingBottom() - band);
        }
        return Math.max(0, raw);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        Rect clip = contentClipRect();
        // Elevated cards at or below the clip still paint a rounded cap:
        // RenderNode shadows / outlines are not cut by canvas.clipRect.
        // Drop their elevation (and alpha) for this draw only, then restore.
        ArrayList<View> hidden = null;
        ArrayList<Float> elev = null;
        ArrayList<Float> alpha = null;
        View child = getChildAt(0);
        if (child instanceof ViewGroup) {
            ViewGroup column = (ViewGroup) child;
            int origin = column.getTop() + Math.round(column.getTranslationY()) - getScrollY();
            int clipBottom = clip.bottom - getScrollY();
            for (int i = 0; i < column.getChildCount(); i++) {
                View row = column.getChildAt(i);
                if (!isRowGroup(row) || row.getVisibility() != View.VISIBLE) {
                    continue;
                }
                int rowTop = row.getTop() + origin;
                if (rowTop >= clipBottom) {
                    if (hidden == null) {
                        hidden = new ArrayList<>();
                        elev = new ArrayList<>();
                        alpha = new ArrayList<>();
                    }
                    hidden.add(row);
                    elev.add(row.getElevation());
                    alpha.add(row.getAlpha());
                    row.setElevation(0.0f);
                    row.setAlpha(0.0f);
                }
            }
        }
        canvas.save();
        canvas.clipRect(clip.left, clip.top, clip.right, clip.bottom);
        try {
            super.dispatchDraw(canvas);
        } finally {
            canvas.restore();
            if (hidden != null) {
                for (int i = 0; i < hidden.size(); i++) {
                    hidden.get(i).setElevation(elev.get(i));
                    hidden.get(i).setAlpha(alpha.get(i));
                }
            }
        }
        if (this.cueBg != 0 && (moreAbove() || moreBelow())) {
            int sx = getScrollX();
            int sy = getScrollY();
            int left = getPaddingLeft() + sx;
            int right = getWidth() - getPaddingRight() + sx;
            int viewTop = getPaddingTop() + sy;
            int viewBottom = getHeight() - getPaddingBottom() + sy;
            this.cue.drawBands(canvas, left, right, viewTop, clip.top, clip.bottom, viewBottom,
                    moreAbove(), moreBelow(), this.cueBg, this.cueArrow,
                    Ui.dp(getContext(), 4.0f), Ui.dp(getContext(), 1.4f));
        }
    }

    @Override
    protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect) {
        return 0; // the owner scrolls (see class comment)
    }
    // Note: ScrollView clamps scrollTo() to the current content height. A row expands in 120 ms and the
    // scroll runs 180 ms, so by the last frames the content has its final height and the target is reached.
}
