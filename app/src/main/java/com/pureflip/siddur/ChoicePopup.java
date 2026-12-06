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
 * Settings picker, Auto Reply style: a centred rounded card on a scrim with one radio row per option.
 * Fades / scales in over 150 ms and out over 120 ms. The soft-key bar stays visible below the scrim.
 * Up / Down move (wrapping), OK picks, Back / Menu close, 1-9 pick directly.
 * OK on the option that is already chosen just closes, so the key that opened the picker closes it again.
 * Options can be grouped under small headers that never take focus ({@link #header}).
 */
final class ChoicePopup {
    interface OnPick {
        void pick(int index);
    }

    interface CityMatch {
        boolean matches(int dataIndex, String query);
    }

    static final long IN_MS = 150L;
    static final long OUT_MS = 120L;
    private static final float ROW_DP = 27.0f;
    private static final float GAP_DP = 3.0f;
    static final float HEAD_DP = 16.0f;
    private static final float HEAD_GAP_DP = 6.0f;

    private final Context c;
    private final FrameLayout host;
    private final Pal p;
    private final String lang;
    private final FrameLayout scrim;
    private final LinearLayout card;
    private final SmoothScroll scroll;
    private final LinearLayout column;
    final List<OptionRow> rows = new ArrayList<>();
    /** Group header shown above row i, or null. */
    final List<TextView> heads = new ArrayList<>();
    private TextView pendingHead;
    private boolean okDown;
    private final int barPx;
    final String title;
    private OnPick onPick;
    private Runnable onClose;
    private Runnable onBack;
    private boolean pickChecked;
    private int checked;
    private boolean showing;
    private boolean picking;
    private boolean searchable;
    private String query = "";
    private TextView queryView;
    private final List<Runnable> rowAction = new ArrayList<>();
    private final List<Integer> dataOf = new ArrayList<>();
    private CityMatch cityMatch;

    ChoicePopup(Context c, FrameLayout host, Pal p, String lang, String title, int barPx) {
        this.c = c;
        this.host = host;
        this.p = p;
        this.lang = lang;
        this.barPx = barPx;
        this.title = title;
        this.scrim = new FrameLayout(c);
        this.scrim.setBackgroundColor(p.scrim);
        this.scrim.setClickable(true);
        this.scrim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss(null);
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
        TextView t = Ui.line(c, title, 15.0f, p.ink, Ui.face(lang, 700));
        if (Str.rtl(lang)) {
            Ui.hebrew(t);
        } else {
            Ui.latin(t);
        }
        t.setPadding(Ui.dp(c, 7.0f), 0, Ui.dp(c, 7.0f), 0);
        this.card.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 22.0f)));
        this.card.addView(Popup.titleRule(c, p, 7.0f));
        TextView qv = Ui.line(c, "", 13.0f, p.acc, Ui.face(lang, 600));
        if (Str.rtl(lang)) {
            Ui.hebrew(qv);
        } else {
            Ui.latin(qv);
        }
        qv.setPadding(Ui.dp(c, 7.0f), 0, Ui.dp(c, 7.0f), Ui.dp(c, 4.0f));
        qv.setVisibility(View.GONE);
        this.queryView = qv;
        this.card.addView(qv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        this.scroll = new SmoothScroll(c);
        this.column = new LinearLayout(c);
        this.column.setOrientation(LinearLayout.VERTICAL);
        this.column.setClipChildren(false);
        this.column.setClipToPadding(false);
        this.scroll.addView(this.column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        this.scroll.edgeCue(p.pop, p.ink2);
        this.card.addView(this.scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        int m = Ui.dp(c, 14.0f);
        lp.leftMargin = m;
        lp.rightMargin = m;
        lp.topMargin = Ui.dp(c, 10.0f);
        lp.bottomMargin = Ui.dp(c, 10.0f);
        this.scrim.addView(this.card, lp);
    }

    boolean isShowing() {
        return this.showing;
    }

    SmoothScroll scroll() {
        return this.scroll;
    }

    int checked() {
        return this.checked;
    }

    ChoicePopup onPick(OnPick r) {
        this.onPick = r;
        return this;
    }

    ChoicePopup onClose(Runnable r) {
        this.onClose = r;
        return this;
    }

    /** If set, Back / Menu run this instead of simply closing (used to return to a parent popup). */
    ChoicePopup onBack(Runnable r) {
        this.onBack = r;
        return this;
    }

    /** OK on the already-checked row still calls {@link #onPick} (for a two-step picker). */
    ChoicePopup pickChecked() {
        this.pickChecked = true;
        return this;
    }

    /** A small group header (e.g. "Light" / "Dark") above the next options. Never takes focus. */
    ChoicePopup header(String text) {
        TextView h = Ui.line(this.c, text, 11.0f, this.p.head, Ui.face(this.lang, 700));
        if (Str.rtl(this.lang)) {
            Ui.hebrew(h);
        } else {
            Ui.latin(h);
        }
        h.setGravity((Str.rtl(this.lang) ? Gravity.RIGHT : Gravity.LEFT) | Gravity.BOTTOM);
        int side = Ui.dp(this.c, 9.0f);
        h.setPadding(side, 0, side, Ui.dp(this.c, 2.0f));
        h.setFocusable(false);
        h.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this.c, HEAD_DP));
        if (this.column.getChildCount() > 0) {
            lp.topMargin = Ui.dp(this.c, HEAD_GAP_DP);
        }
        this.column.addView(h, lp);
        this.pendingHead = h;
        return this;
    }

    /** Adds an option; {@code dots} (theme colours) go on the far side, may be null. */
    ChoicePopup option(String text, int[] dots) {
        return option(text, dots, false);
    }

    /** {@code submenu} draws a chevron: this option opens another list. */
    ChoicePopup option(String text, int[] dots, boolean submenu) {
        return option(text, dots, submenu, null);
    }

    /** {@code value} is a short trailing label (e.g. the chosen colour name). */
    ChoicePopup option(String text, int[] dots, boolean submenu, String value) {
        final int index = this.rows.size();
        OptionRow row = new OptionRow(this.c, this.p, this.lang, text, dots);
        if (submenu) {
            row.setSubmenu(true);
        }
        if (value != null) {
            row.setValue(value);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this.c, ROW_DP));
        if (index > 0 && this.pendingHead == null) {
            lp.topMargin = Ui.dp(this.c, GAP_DP);
        }
        this.column.addView(row, lp);
        this.rows.add(row);
        this.heads.add(this.pendingHead);
        this.pendingHead = null;
        this.rowAction.add(null);
        int data = 0;
        for (Runnable a : this.rowAction) {
            if (a == null) {
                data++;
            }
        }
        this.dataOf.add(data - 1);
        row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean has) {
                if (has) {
                    reveal(v, true);
                }
            }
        });
        row.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View v, int code, KeyEvent e) {
                if (e.getAction() != KeyEvent.ACTION_DOWN) {
                    return false;
                }
                if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
                    focusVisible(index, 1, e.getRepeatCount() == 0);
                    return true;
                }
                if (code == KeyEvent.KEYCODE_DPAD_UP) {
                    focusVisible(index, -1, e.getRepeatCount() == 0);
                    return true;
                }
                return false;
            }
        });
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(index);
            }
        });
        return this;
    }

    void focus(int i) {
        if (i >= 0 && i < this.rows.size()) {
            this.rows.get(i).requestFocus();
        }
    }

    void pick(final int index) {
        if (this.picking || !this.showing || index < 0 || index >= this.rows.size()) {
            return;
        }
        if (this.rowAction.get(index) != null) {
            this.rowAction.get(index).run();
            return;
        }
        if (this.pickChecked) {
            // Two-step picker: every row drills in immediately, including the already-selected group.
            int data = this.dataOf.get(index);
            if (this.onPick != null) {
                this.onPick.pick(data >= 0 ? data : index);
            }
            return;
        }
        this.picking = true;
        if (index == this.checked) {
            dismiss(null); // already chosen: OK just closes, nothing changes
            return;
        }
        setChecked(index);
        final int data = this.dataOf.get(index);
        this.card.postDelayed(new Runnable() {
            @Override
            public void run() {
                dismiss(new Runnable() {
                    @Override
                    public void run() {
                        if (onPick != null) {
                            onPick.pick(data >= 0 ? data : index);
                        }
                    }
                });
            }
        }, 90L);
    }

    void setChecked(int index) {
        this.checked = index;
        for (int i = 0; i < this.rows.size(); i++) {
            this.rows.get(i).setChecked(i == index);
        }
    }

    private void reveal(View row, boolean animate) {
        int h = this.scroll.getHeight();
        if (h == 0) {
            return;
        }
        int at = this.rows.indexOf(row);
        // The first option of a group brings its header along; the very first option scrolls to the top.
        View head = at >= 0 ? this.heads.get(at) : null;
        int top = at == 0 ? Ui.dp(this.c, 4.0f) : head != null ? head.getTop() : row.getTop();
        int bottom = row.getTop() + row.getHeight();
        int m = Ui.dp(this.c, 4.0f);
        int to = this.scroll.revealY(top, bottom, m);
        if (to != this.scroll.endScrollY()) {
            this.scroll.scrollToY(to, animate);
        }
    }


    ChoicePopup searchable(CityMatch match) {
        this.searchable = true;
        this.cityMatch = match;
        return this;
    }

    String query() {
        return this.query;
    }

    /** A leading action (e.g. "Use my location") that is not a radio choice. */
    ChoicePopup action(String text, final Runnable run) {
        final int index = this.rows.size();
        OptionRow row = new OptionRow(this.c, this.p, this.lang, text, null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this.c, ROW_DP));
        if (index > 0 && this.pendingHead == null) {
            lp.topMargin = Ui.dp(this.c, GAP_DP);
        }
        this.column.addView(row, lp);
        this.rows.add(row);
        this.heads.add(this.pendingHead);
        this.pendingHead = null;
        this.rowAction.add(run);
        this.dataOf.add(-1);
        row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean has) {
                if (has) {
                    reveal(v, true);
                }
            }
        });
        row.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View v, int code, KeyEvent e) {
                if (e.getAction() != KeyEvent.ACTION_DOWN) {
                    return false;
                }
                if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
                    focusVisible(index, 1, e.getRepeatCount() == 0);
                    return true;
                }
                if (code == KeyEvent.KEYCODE_DPAD_UP) {
                    focusVisible(index, -1, e.getRepeatCount() == 0);
                    return true;
                }
                return false;
            }
        });
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pick(index);
            }
        });
        return this;
    }

    void appendFilter(String add) {
        if (!this.searchable || add == null || add.isEmpty()) {
            return;
        }
        setFilter(this.query + add);
    }

    void deleteFilter() {
        if (!this.searchable || this.query.isEmpty()) {
            return;
        }
        setFilter(this.query.substring(0, this.query.length() - 1));
    }

    void setFilter(String q) {
        this.query = q == null ? "" : q;
        if (this.queryView != null) {
            this.queryView.setText(this.query);
            this.queryView.setVisibility(this.query.isEmpty() ? View.GONE : View.VISIBLE);
        }
        int first = -1;
        for (int i = 0; i < this.rows.size(); i++) {
            boolean action = this.rowAction.get(i) != null;
            boolean show = action || this.cityMatch == null || this.cityMatch.matches(this.dataOf.get(i), this.query);
            this.rows.get(i).setVisibility(show ? View.VISIBLE : View.GONE);
            if (show && !action && first < 0) {
                first = i;
            }
        }
        if (first >= 0) {
            focus(first);
        } else {
            focus(0);
        }
        this.column.requestLayout();
    }

    private void focusVisible(int from, int dir, boolean wrap) {
        int n = this.rows.size();
        if (wrap) {
            int i = from;
            for (int step = 0; step < n; step++) {
                i = (i + dir + n) % n;
                if (this.rows.get(i).getVisibility() == View.VISIBLE) {
                    focus(i);
                    return;
                }
            }
            return;
        }
        int i = from + dir;
        while (i >= 0 && i < n) {
            if (this.rows.get(i).getVisibility() == View.VISIBLE) {
                focus(i);
                return;
            }
            i += dir;
        }
    }

    void show(int checkedIndex) {
        if (this.showing) {
            return;
        }
        this.showing = true;
        this.picking = false;
        this.okDown = false;
        if (checkedIndex < 0) {
            setChecked(-1);
            checkedIndex = 0;
        } else {
            int rowSel = rowOfData(checkedIndex);
            setChecked(rowSel);
            checkedIndex = rowSel;
        }
        // Cap the list so the card fits between the title strip and the soft-key bar.
        int hostH = this.host.getHeight() > 0 ? this.host.getHeight() : this.c.getResources().getDisplayMetrics().heightPixels;
        int avail = hostH - this.barPx - Ui.dp(this.c, 20.0f + 20.0f + 22.0f + 8.0f);
        int n = this.rows.size();
        int want = 0;
        for (int i = 0; i < this.column.getChildCount(); i++) {
            LinearLayout.LayoutParams clp = (LinearLayout.LayoutParams) this.column.getChildAt(i).getLayoutParams();
            want += clp.height + clp.topMargin + clp.bottomMargin;
        }
        int cap = Math.min(want, Math.max(Ui.dp(this.c, ROW_DP) * 3, avail));
        this.scroll.getLayoutParams().height = SmoothScroll.completeHeight(this.column, cap);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        lp.bottomMargin = this.barPx;
        this.host.addView(this.scrim, lp);
        this.scrim.setAlpha(0.0f);
        this.scrim.animate().alpha(1.0f).setDuration(IN_MS).start();
        this.card.setScaleX(0.94f);
        this.card.setScaleY(0.94f);
        this.card.animate().scaleX(1.0f).scaleY(1.0f).setDuration(IN_MS).start();
        final int fi = Math.max(0, Math.min(checkedIndex, n - 1));
        this.scrim.post(new Runnable() {
            @Override
            public void run() {
                if (fi < rows.size()) {
                    OptionRow r = rows.get(fi);
                    reveal(r, false);
                    r.requestFocus();
                }
            }
        });
    }

    void dismiss(final Runnable then) {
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
                    return; // screen went away during the fade (recreate / rotation)
                }
                if (onClose != null) {
                    onClose.run();
                }
                if (then != null) {
                    then.run();
                }
            }
        }).start();
    }

    /** Keys while showing. Returns true if consumed. */
    boolean dispatch(KeyEvent e) {
        int code = e.getKeyCode();
        if (BaseActivity.isBack(code) || BaseActivity.isMenu(code)) {
            if (e.getAction() == KeyEvent.ACTION_UP) {
                if (this.searchable && BaseActivity.isBack(code) && !this.query.isEmpty()) {
                    deleteFilter();
                } else if (this.onBack != null) {
                    this.onBack.run();
                } else {
                    dismiss(null);
                }
            }
            return true;
        }
        if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
            return true;
        }
        if (BaseActivity.isOk(code)) {
            // OK picks the focused option on release; on the chosen one (where the picker opens) it just closes.
            // Only a press that started while the picker was open counts, and nothing focused means "close".
            if (e.getAction() == KeyEvent.ACTION_DOWN) {
                if (e.getRepeatCount() == 0) {
                    this.okDown = true;
                }
            } else if (e.getAction() == KeyEvent.ACTION_UP && this.okDown) {
                this.okDown = false;
                int i = this.rows.indexOf(this.card.findFocus());
                pick(i >= 0 ? i : this.checked);
            }
            return true;
        }
        if (this.searchable) {
            if (BaseActivity.isBack(code)) {
                if (e.getAction() == KeyEvent.ACTION_UP) {
                    if (!this.query.isEmpty()) {
                        deleteFilter();
                    } else {
                        dismiss(null);
                    }
                }
                return true;
            }
            if (e.getAction() == KeyEvent.ACTION_DOWN) {
                if (code == KeyEvent.KEYCODE_DEL || code == KeyEvent.KEYCODE_FORWARD_DEL) {
                    deleteFilter();
                    return true;
                }
                char ch = filterChar(e);
                if (ch != 0) {
                    appendFilter(String.valueOf(ch));
                    return true;
                }
            }
        }
        if (code >= KeyEvent.KEYCODE_1 && code <= KeyEvent.KEYCODE_9) {
            if (this.searchable) {
                return true;
            }
            int i = code - KeyEvent.KEYCODE_1;
            if (e.getAction() == KeyEvent.ACTION_UP && i < this.rows.size()) {
                pick(i);
            }
            return true;
        }
        if (this.card.findFocus() == null && e.getAction() == KeyEvent.ACTION_DOWN) {
            focus(this.checked);
            return true;
        }
        return false;
    }

    private int rowOfData(int dataIndex) {
        for (int i = 0; i < this.dataOf.size(); i++) {
            if (this.dataOf.get(i) != null && this.dataOf.get(i) == dataIndex) {
                return i;
            }
        }
        return Math.max(0, Math.min(dataIndex, this.rows.size() - 1));
    }

    private static char filterChar(KeyEvent e) {
        int code = e.getKeyCode();
        if (code >= KeyEvent.KEYCODE_0 && code <= KeyEvent.KEYCODE_9) {
            return (char) ('0' + (code - KeyEvent.KEYCODE_0));
        }
        if (code >= KeyEvent.KEYCODE_A && code <= KeyEvent.KEYCODE_Z) {
            return (char) ('a' + (code - KeyEvent.KEYCODE_A));
        }
        int u = e.getUnicodeChar();
        if (u > 32 && Character.isDefined(u) && !Character.isISOControl(u)) {
            return (char) u;
        }
        return 0;
    }
}
