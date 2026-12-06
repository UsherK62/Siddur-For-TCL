package com.pureflip.siddur;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.List;

final class RowList {
    private final Context c;
    final LinearLayout column;
    final FrameLayout frame;
    private final int gap;
    final FocusRing ring;
    final List<View> rows = new ArrayList<>();
    final ScrollView scroll;
    private final boolean stretch;

    ViewGroup view() {
        return this.scroll;
    }

    /**
     * A vertical list of focusable rows with a sliding focus ring.
     *
     * @param stretch rows share the full height (no scrolling) instead of using their own height
     * @param padH    horizontal padding, dp
     * @param padV    vertical padding, dp
     * @param gapDp   gap between rows, dp
     */
    RowList(Context context, Pal pal, boolean stretch, int padH, int padV, int gapDp) {
        this.c = context;
        this.stretch = stretch;
        this.gap = Ui.dp(context, gapDp);
        ScrollView scrollView = new ClipScroll(context);
        this.scroll = scrollView;
        scrollView.setFillViewport(true);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scrollView.setSmoothScrollingEnabled(true);
        scrollView.setFocusable(false);
        FrameLayout frameLayout = new FrameLayout(context);
        this.frame = frameLayout;
        LinearLayout linearLayout = new LinearLayout(context);
        this.column = linearLayout;
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        linearLayout.setPadding(Ui.dp(context, padH), Ui.dp(context, padV), Ui.dp(context, padH), Ui.dp(context, padV));
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, stretch ? -1 : -2));
        FocusRing focusRing = new FocusRing(context, pal);
        this.ring = focusRing;
        frameLayout.addView(focusRing, new FrameLayout.LayoutParams(-1, -1));
        scrollView.addView(frameLayout, new FrameLayout.LayoutParams(-1, stretch ? -1 : -2));
        frameLayout.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View view, int i4, int i5, int i6, int i7, int i8, int i9, int i10, int i11) {
                View target = ring.target();
                if (target != null && target.hasFocus()) {
                    ring.resnap();
                }
            }
        });
    }

    void addStatic(View view) {
        this.column.addView(view, new LinearLayout.LayoutParams(-1, -2));
    }

    void addRow(View view, int i, View.OnClickListener onClickListener) {
        LinearLayout.LayoutParams layoutParams;
        view.setFocusable(true);
        view.setClickable(true);
        view.setOnClickListener(onClickListener);
        if (this.stretch) {
            layoutParams = new LinearLayout.LayoutParams(-1, 0, 1.0f);
        } else {
            layoutParams = new LinearLayout.LayoutParams(-1, i > 0 ? Ui.dp(this.c, i) : -2);
        }
        if (!this.rows.isEmpty() || this.column.getChildCount() > 0) {
            layoutParams.topMargin = this.gap;
        }
        if (i > 0 && this.stretch) {
            view.setMinimumHeight(Ui.dp(this.c, i));
        }
        this.column.addView(view, layoutParams);
        this.rows.add(view);
        view.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View view2, boolean z) {
                view2.setSelected(z); // long one-line labels in the focused row scroll (Line)
                if (z) {
                    RowList.this.ring.moveTo(view2, true);
                    RowList.this.reveal(view2);
                }
            }
        });
        view.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View view2, int i2, KeyEvent keyEvent) {
                if (keyEvent.getAction() != 0) {
                    return false;
                }
                int indexOf = RowList.this.rows.indexOf(view2);
                if (i2 == 20 && indexOf == RowList.this.rows.size() - 1 && RowList.this.rows.size() > 1 && keyEvent.getRepeatCount() == 0) {
                    RowList.this.focus(0);
                    return true;
                }
                if (i2 == 19 && indexOf == 0 && RowList.this.rows.size() > 1 && keyEvent.getRepeatCount() == 0) {
                    RowList rowList = RowList.this;
                    rowList.focus(rowList.rows.size() - 1);
                    return true;
                }
                if (i2 == 20 && indexOf >= 0 && indexOf < RowList.this.rows.size() - 1) {
                    RowList.this.focus(indexOf + 1);
                    return true;
                }
                if (i2 == 19 && indexOf > 0) {
                    RowList.this.focus(indexOf - 1);
                    return true;
                }
                return false;
            }
        });
    }

    void focus(int i) {
        if (i < 0 || i >= this.rows.size()) {
            return;
        }
        this.rows.get(i).requestFocus();
    }

    /** Scrolls just enough to keep the focused row (plus a small margin) on screen. */
    void reveal(View view) {
        if (this.stretch) {
            return;
        }
        Rect rect = new Rect(0, 0, view.getWidth(), view.getHeight());
        try {
            this.frame.offsetDescendantRectToMyCoords(view, rect);
        } catch (IllegalArgumentException e) {
            return; // view is no longer attached under this list
        }
        int margin = Ui.dp(this.c, 8.0f);
        int scrollY = this.scroll.getScrollY();
        int height = this.scroll.getHeight();
        if (height == 0) {
            return;
        }
        int index = this.rows.indexOf(view);
        if (index == 0) {
            this.scroll.smoothScrollTo(0, 0);
        } else if (index == this.rows.size() - 1) {
            this.scroll.smoothScrollTo(0, this.frame.getHeight());
        } else if (rect.top - margin < scrollY) {
            this.scroll.smoothScrollTo(0, Math.max(0, rect.top - margin));
        } else if (rect.bottom + margin > scrollY + height) {
            this.scroll.smoothScrollTo(0, rect.bottom + margin - height);
        }
    }

    /** Clips in content coordinates (offset by scrollY) so a scrolled list still fills to the bar. */
    static final class ClipScroll extends ScrollView {
        ClipScroll(Context context) {
            super(context);
        }

        /**
         * Clip applied in dispatchDraw, in content coordinates. View.draw() has
         * already translated the canvas by (-scrollX, -scrollY), so this rect
         * must be offset by the current scroll or the bottom of the viewport
         * is clipped away after a scroll (the original blank-box bug).
         *
         * The list fills down to the soft-key bar. A row that peeks by at
         * least {@link Ui#minPeek} may be sliced by the bar edge. A smaller
         * sliver (just a rounded cap) is hidden so it does not look like a
         * blank box.
         */
        Rect contentClipRect() {
            int scrollX = getScrollX();
            int scrollY = getScrollY();
            int left = getPaddingLeft();
            int top = getPaddingTop();
            int right = getWidth() - getPaddingRight();
            int listBottom = getHeight();
            int bottom = listBottom;
            View child = getChildAt(0);
            if (child instanceof ViewGroup) {
                ViewGroup frame = (ViewGroup) child;
                LinearLayout column = null;
                for (int i = 0; i < frame.getChildCount(); i++) {
                    View c = frame.getChildAt(i);
                    if (c instanceof LinearLayout) {
                        column = (LinearLayout) c;
                        break;
                    }
                }
                if (column != null) {
                    int origin = frame.getTop() + column.getTop() - scrollY;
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
                        int visible = Math.min(rowBottom, listBottom) - Math.max(rowTop, top);
                        if (visible >= row.getHeight() - slop && visible > 0) {
                            lastOk = Math.max(lastOk, Math.min(rowBottom, listBottom));
                        } else if (rowBottom > listBottom && rowTop < listBottom && visible >= minPeek) {
                            // A real peek: fill to the bar so the row continues under the edge.
                            fillToBar = true;
                            lastOk = listBottom;
                        } else if (rowBottom > listBottom && rowTop < listBottom && visible > 0) {
                            // Cap-only sliver; keep lastOk at the previous row.
                            break;
                        }
                        // A row sliced only at the top has scrolled off; keep looking below.
                    }
                    if (fillToBar) {
                        bottom = listBottom;
                    } else if (lastOk > top) {
                        bottom = Math.min(listBottom, lastOk);
                    }
                }
            }
            return new Rect(left + scrollX, top + scrollY, right + scrollX, bottom + scrollY);
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            canvas.save();
            Rect clip = contentClipRect();
            canvas.clipRect(clip.left, clip.top, clip.right, clip.bottom);
            super.dispatchDraw(canvas);
            canvas.restore();
        }
    }

    /** Bottom inset plus a hard clip, so the last visible card stops above the soft-key bar. */
    void clipToBounds(int bottomInsetPx) {
        this.scroll.setClipChildren(true);
        this.scroll.setClipToPadding(true);
        this.scroll.setPadding(this.scroll.getPaddingLeft(), this.scroll.getPaddingTop(),
                this.scroll.getPaddingRight(), this.scroll.getPaddingBottom() + bottomInsetPx);
    }
}
