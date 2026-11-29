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

/**
 * A ScrollView that only moves when we tell it to, with one animation curve: scrollY over 180 ms,
 * DecelerateInterpolator(1.6). Built-in "scroll the focused child into view" is switched off so the
 * owner can aim at where a row <i>will</i> be once its expand / collapse animation ends.
 */
final class SmoothScroll extends ScrollView {
    static final long DURATION = 180L;
    private ValueAnimator anim;
    private int target = -1;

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

    @Override
    protected void dispatchDraw(Canvas canvas) {
        canvas.save();
        int left = getPaddingLeft();
        int top = getPaddingTop();
        int right = getWidth() - getPaddingRight();
        int listBottom = getHeight() - getPaddingBottom();
        int bottom = listBottom;
        View child = getChildAt(0);
        if (child instanceof ViewGroup) {
            ViewGroup column = (ViewGroup) child;
            int origin = column.getTop() + Math.round(column.getTranslationY());
            int lastFull = top;
            int slop = 2;
            for (int i = 0; i < column.getChildCount(); i++) {
                View row = column.getChildAt(i);
                if (row.getVisibility() != View.VISIBLE) {
                    continue;
                }
                int rowTop = row.getTop() + origin;
                int rowBottom = row.getBottom() + origin;
                int visible = Math.min(rowBottom, listBottom) - Math.max(rowTop, top);
                if (visible >= row.getHeight() - slop && visible > 0) {
                    lastFull = Math.max(lastFull, Math.min(rowBottom, listBottom));
                } else if (rowTop < listBottom && visible > 0) {
                    break;
                }
            }
            if (lastFull > top) {
                bottom = Math.min(listBottom, lastFull);
            }
        }
        canvas.clipRect(left, top, right, bottom);
        super.dispatchDraw(canvas);
        canvas.restore();
    }

    @Override
    protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect) {
        return 0; // the owner scrolls (see class comment)
    }
    // Note: ScrollView clamps scrollTo() to the current content height. A row expands in 120 ms and the
    // scroll runs 180 ms, so by the last frames the content has its final height and the target is reached.
}
