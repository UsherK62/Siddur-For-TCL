package com.pureflip.siddur;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/**
 * Settings: which home cards appear, and in which order.
 * Up / Down move, Left / Right reorder, OK shows or hides (at least one card must stay on), Back closes.
 */
final class HomeCardsPopup {
    static final long IN_MS = 150L;
    static final long OUT_MS = 120L;

    interface Listener {
        void changed();
    }

    private final Context c;
    private final FrameLayout host;
    private final Pal p;
    private final String lang;
    private final Prefs prefs;
    private final int barPx;
    private final FrameLayout scrim;
    private final LinearLayout card;
    private final LinearLayout column;
    private final SmoothScroll scroll;
    final List<LinearLayout> rows = new ArrayList<>();
    private final List<Marks.Toggle> toggles = new ArrayList<>();
    private boolean showing;
    private boolean okDown;
    private Listener listener;
    private Runnable onClose;

    HomeCardsPopup(Context c, FrameLayout host, Pal p, String lang, Prefs prefs, int barPx) {
        this.c = c;
        this.host = host;
        this.p = p;
        this.lang = lang;
        this.prefs = prefs;
        this.barPx = barPx;
        this.scrim = new FrameLayout(c);
        this.scrim.setBackgroundColor(p.scrim);
        this.scrim.setClickable(true);
        this.scrim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });
        this.card = new LinearLayout(c);
        this.card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(p.pop);
        bg.setCornerRadius(Ui.dp(c, 14.0f));
        this.card.setBackground(bg);
        this.card.setElevation(Ui.dp(c, 12.0f));
        this.card.setClickable(true);
        int padH = Ui.dp(c, 6.0f);
        this.card.setPadding(padH, Ui.dp(c, 10.0f), padH, Ui.dp(c, 10.0f));
        TextView t = Ui.line(c, Str.get(lang, "whichCards"), 15.0f, p.ink, Ui.face(lang, 700));
        if (Str.rtl(lang)) {
            Ui.hebrew(t);
        } else {
            Ui.latin(t);
        }
        t.setPadding(Ui.dp(c, 7.0f), 0, Ui.dp(c, 7.0f), 0);
        this.card.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 22.0f)));
        this.scroll = new SmoothScroll(c);
        this.column = new LinearLayout(c);
        this.column.setOrientation(LinearLayout.VERTICAL);
        this.column.setClipChildren(false);
        this.column.setClipToPadding(false);
        this.scroll.addView(this.column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        this.card.addView(this.scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        int m = Ui.dp(c, 14.0f);
        lp.leftMargin = m;
        lp.rightMargin = m;
        lp.topMargin = Ui.dp(c, 10.0f);
        lp.bottomMargin = Ui.dp(c, 10.0f);
        this.scrim.addView(this.card, lp);
        rebuildRows();
    }

    HomeCardsPopup onChange(Listener l) {
        this.listener = l;
        return this;
    }

    HomeCardsPopup onClose(Runnable r) {
        this.onClose = r;
        return this;
    }

    boolean isShowing() {
        return this.showing;
    }

    private String[] order() {
        return this.prefs.homeOrder();
    }

    private void rebuildRows() {
        this.column.removeAllViews();
        this.rows.clear();
        this.toggles.clear();
        String[] ids = order();
        for (int i = 0; i < ids.length; i++) {
            addRow(ids[i], i);
        }
    }

    private void addRow(final String id, final int index) {
        LinearLayout row = new LinearLayout(this.c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this.c, 8.0f), 0, Ui.dp(this.c, 8.0f), 0);
        row.setBackground(Ui.cardBg(this.c, this.p, false));
        row.setFocusable(true);
        row.setClickable(true);
        int home = Names.homeIndex(id);
        String label = Str.rtl(this.lang) ? Names.HOME_HE[home] : Names.HOME_EN[home];
        TextView name = Ui.line(this.c, label, 13.5f, this.p.ink, Ui.face(this.lang, 600));
        if (Str.rtl(this.lang)) {
            Ui.hebrew(name);
        } else {
            Ui.latin(name);
        }
        Marks.Toggle tog = new Marks.Toggle(this.c, this.p, this.prefs.homeShown(id));
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        if (Str.rtl(this.lang)) {
            row.addView(tog, new LinearLayout.LayoutParams(Ui.dp(this.c, 28.0f), Ui.dp(this.c, 16.0f)));
            row.addView(name, np);
        } else {
            row.addView(name, np);
            row.addView(tog, new LinearLayout.LayoutParams(Ui.dp(this.c, 28.0f), Ui.dp(this.c, 16.0f)));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this.c, 28.0f));
        if (index > 0) {
            lp.topMargin = Ui.dp(this.c, 3.0f);
        }
        this.column.addView(row, lp);
        this.rows.add(row);
        this.toggles.add(tog);
        row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean has) {
                if (has) {
                    reveal(v);
                }
            }
        });
        row.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View v, int code, KeyEvent e) {
                if (e.getAction() != KeyEvent.ACTION_DOWN) {
                    return false;
                }
                int at = rows.indexOf(v);
                if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
                    focus(at + 1 < rows.size() ? at + 1 : (e.getRepeatCount() == 0 ? 0 : at));
                    return true;
                }
                if (code == KeyEvent.KEYCODE_DPAD_UP) {
                    focus(at > 0 ? at - 1 : (e.getRepeatCount() == 0 ? rows.size() - 1 : at));
                    return true;
                }
                if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    int dir = (code == KeyEvent.KEYCODE_DPAD_LEFT) == Str.rtl(lang) ? 1 : -1;
                    move(at, dir);
                    return true;
                }
                return false;
            }
        });
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggle(id, rows.indexOf(v));
            }
        });
    }

    private void toggle(String id, int at) {
        boolean show = !this.prefs.homeShown(id);
        if (!this.prefs.homeShown(id, show)) {
            if (this.c instanceof BaseActivity) {
                ((BaseActivity) this.c).flash(Str.get(this.lang, "keepOneCard"));
            }
            return;
        }
        if (at >= 0 && at < this.toggles.size()) {
            this.toggles.get(at).setOn(show, true);
        }
        if (this.listener != null) {
            this.listener.changed();
        }
    }

    private void move(int at, int dir) {
        String[] ids = order();
        int to = at + dir;
        if (to < 0 || to >= ids.length) {
            return;
        }
        String swap = ids[at];
        ids[at] = ids[to];
        ids[to] = swap;
        this.prefs.homeOrder(ids);
        int keep = to;
        rebuildRows();
        capScroll();
        focus(keep);
        if (this.listener != null) {
            this.listener.changed();
        }
    }

    /** Instantly scroll so the last cards are fully visible (no sliced row). */
    void showEnd() {
        if (this.rows.isEmpty()) {
            return;
        }
        int h = this.scroll.getHeight();
        int content = 0;
        for (int i = 0; i < this.column.getChildCount(); i++) {
            View row = this.column.getChildAt(i);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) row.getLayoutParams();
            int rh = lp.height > 0 ? lp.height : Math.max(row.getHeight(), row.getMeasuredHeight());
            content += rh + lp.topMargin + lp.bottomMargin;
        }
        content = Math.max(content, Math.max(this.column.getHeight(), this.column.getMeasuredHeight()));
        int dest = Math.max(0, content - h);
        View last = this.rows.get(this.rows.size() - 1);
        if (last.getBottom() > 0) {
            dest = Math.max(dest, last.getBottom() - h);
        }
        this.scroll.scrollToY(dest, false);
        this.scroll.invalidate();
        this.column.invalidate();
    }

    void focus(int i) {
        if (i >= 0 && i < this.rows.size()) {
            this.rows.get(i).requestFocus();
        }
    }

    private void reveal(View row) {
        int h = this.scroll.getHeight();
        if (h == 0) {
            return;
        }
        int top = row.getTop();
        int bottom = top + row.getHeight();
        int m = Ui.dp(this.c, 4.0f);
        int cur = this.scroll.endScrollY();
        int dest = cur;
        if (top - m < cur) {
            dest = top - m;
        } else if (bottom + m > cur + h) {
            dest = bottom + m - h;
        }
        int max = Math.max(0, this.column.getHeight() - h);
        dest = Math.max(0, Math.min(max, dest));
        if (dest != cur) {
            this.scroll.scrollToY(dest, true);
        }
    }

    void show() {
        if (this.showing) {
            return;
        }
        this.showing = true;
        this.okDown = false;
        capScroll();
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        lp.bottomMargin = this.barPx;
        this.host.addView(this.scrim, lp);
        this.scrim.setAlpha(0.0f);
        this.scrim.animate().alpha(1.0f).setDuration(IN_MS).start();
        this.card.setScaleX(0.94f);
        this.card.setScaleY(0.94f);
        this.card.animate().scaleX(1.0f).scaleY(1.0f).setDuration(IN_MS).start();
        this.scrim.post(new Runnable() {
            @Override
            public void run() {
                focus(0);
            }
        });
    }

    private void capScroll() {
        int hostH = this.host.getHeight() > 0 ? this.host.getHeight() : this.c.getResources().getDisplayMetrics().heightPixels;
        int avail = hostH - this.barPx - Ui.dp(this.c, 20.0f + 20.0f + 22.0f + 8.0f);
        int want = 0;
        for (int i = 0; i < this.column.getChildCount(); i++) {
            LinearLayout.LayoutParams clp = (LinearLayout.LayoutParams) this.column.getChildAt(i).getLayoutParams();
            want += clp.height + clp.topMargin + clp.bottomMargin;
        }
        int cap = Math.min(want, Math.max(Ui.dp(this.c, 28.0f) * 3, avail));
        this.scroll.getLayoutParams().height = SmoothScroll.completeHeight(this.column, cap);
    }

    void dismiss() {
        if (!this.showing) {
            return;
        }
        this.showing = false;
        this.card.animate().scaleX(0.96f).scaleY(0.96f).setDuration(OUT_MS).start();
        this.scrim.animate().alpha(0.0f).setDuration(OUT_MS).withEndAction(new Runnable() {
            @Override
            public void run() {
                host.removeView(scrim);
                if (c instanceof android.app.Activity && ((android.app.Activity) c).isDestroyed()) {
                    return;
                }
                if (onClose != null) {
                    onClose.run();
                }
            }
        }).start();
    }

    boolean dispatch(KeyEvent e) {
        int code = e.getKeyCode();
        if (BaseActivity.isBack(code) || BaseActivity.isMenu(code)) {
            if (e.getAction() == KeyEvent.ACTION_UP) {
                dismiss();
            }
            return true;
        }
        if (BaseActivity.isOk(code)) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                this.okDown = true;
            } else if (e.getAction() == KeyEvent.ACTION_UP && this.okDown) {
                this.okDown = false;
                View f = this.card.findFocus();
                int i = this.rows.indexOf(f);
                if (i >= 0) {
                    this.rows.get(i).performClick();
                }
            }
            return true;
        }
        return false;
    }
}
