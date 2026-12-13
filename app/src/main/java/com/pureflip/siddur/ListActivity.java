package com.pureflip.siddur;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

public class ListActivity extends BaseActivity {
    private String kind;
    private RowList rl;
    private int typed = 0;
    private final Handler h = new Handler(Looper.getMainLooper());
    private int focusKeep = -1;



    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        String stringExtra = getIntent().getStringExtra("kind");
        this.kind = stringExtra;
        if (stringExtra == null) {
            this.kind = "brachos";
        }
        if (bundle != null) {
            this.focusKeep = bundle.getInt("focus", -1);
        }
        if (this.kind.startsWith("tehillim")) {
            // Tehillim is the biggest text (all 150 chapters): parse it while the list is on screen.
            Doc.preload(this, this.prefs.nusach(), "tehillim");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        View focused = focused();
        RowList rowList = this.rl;
        if (rowList == null || focused == null) {
            return;
        }
        bundle.putInt("focus", rowList.rows.indexOf(focused));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing()) {
            return;
        }
        if (this.rl == null || "bookmarks".equals(this.kind)) {
            int i = this.focusKeep;
            View focused = focused();
            RowList rowList = this.rl;
            if (rowList != null && focused != null) {
                i = rowList.rows.indexOf(focused);
            }
            build(i);
            this.focusKeep = -1;
        }
    }

    private View row(CharSequence charSequence, CharSequence charSequence2, float f) {
        return row(charSequence, charSequence2, f, true);
    }

    private View row(CharSequence charSequence, CharSequence charSequence2, float f, boolean shrink) {
        LinearLayout twoSide = shrink
                ? twoSide(charSequence, charSequence2, f, this.pal.ink, this.pal.ink, Ui.plexSemi, Ui.plexSemi)
                : twoSideFixed(charSequence, charSequence2, f);
        twoSide.setPadding(Ui.dp(this, 10.0f), 0, Ui.dp(this, 10.0f), 0);
        twoSide.setBackground(Ui.cardBg(this, this.pal, true));
        return twoSide;
    }

    /** Same as {@link #twoSide} but the English side never shrinks. */
    private LinearLayout twoSideFixed(CharSequence left, CharSequence right, float f) {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.HORIZONTAL);
        ll.setGravity(Gravity.CENTER_VERTICAL);
        if (left != null) {
            TextView t = Ui.line(this, left, f, this.pal.ink, Ui.plexSemi);
            Ui.latin(t);
            ll.addView(t, new LinearLayout.LayoutParams(0, -2, 1.0f));
        } else {
            ll.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1.0f));
        }
        if (right != null) {
            TextView t2 = Ui.line(this, right, f, this.pal.ink, Ui.plexSemi);
            Ui.hebrew(t2);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(left != null ? -2 : 0, -2, left != null ? 0.0f : 1.0f);
            lp.leftMargin = Ui.dp(this, 6.0f);
            if (left == null) {
                ll.removeAllViews();
            }
            ll.addView(t2, lp);
        }
        return ll;
    }

    /**
     * "Shema al Hamitah" / "קריאת שמע שעל המיטה" is the one Brachos row too wide for one line, so the
     * English label used to shrink. Keep both labels at the row size and let the Hebrew label wrap instead.
     */
    private void fitBrachosRow(LinearLayout row, float sp) {
        if (row.getChildCount() < 2 || !(row.getChildAt(0) instanceof TextView) || !(row.getChildAt(1) instanceof TextView)) {
            return;
        }
        final TextView en = (TextView) row.getChildAt(0);
        final TextView he = (TextView) row.getChildAt(1);
        he.setSingleLine(false);
        he.setMaxLines(2);
        row.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                int avail = row.getWidth() - row.getPaddingLeft() - row.getPaddingRight();
                if (avail <= 0) {
                    return;
                }
                float den = en.getResources().getDisplayMetrics().scaledDensity;
                android.text.TextPaint pe = new android.text.TextPaint(en.getPaint());
                pe.setTextSize(sp * den);
                android.text.TextPaint ph = new android.text.TextPaint(he.getPaint());
                ph.setTextSize(sp * den);
                float gap = Ui.dp(row.getContext(), 6.0f);
                float need = pe.measureText(en.getText().toString()) + ph.measureText(he.getText().toString()) + gap;
                if (Str.rtl(ListActivity.this.lang)) {
                    return; // Hebrew UI shows the Hebrew label only; it fits on one line
                }
                if (need > avail - 1) {
                    int w = (int) Math.ceil(avail - pe.measureText(en.getText().toString()) - gap - 1);
                    if (w > 0 && he.getLayoutParams().width != w) {
                        he.getLayoutParams().width = w;
                        he.requestLayout();
                    }
                }
            }
        });
    }

    private View uiRow(String str, String str2) {
        return Str.rtl(this.lang) ? row(str2, str, 14.0f) : row(str, str2, 14.0f);
    }

    private void build(int keep) {
        this.body.removeAllViews();
        setMenuVisible(false);
        this.rl = new RowList(this, this.pal, false, 7, 6, 3);
        Luach luach = Luach.current(this.prefs);
        int focus = 0;
        switch (this.kind) {
            case "brachos":
                setHeader(Str.rtl(this.lang) ? null : "Brachos", "ברכות");
                for (int i = 0; i < Names.BRACHOS_DOC.length; i++) {
                    final int k = i;
                    View br = row(Str.rtl(this.lang) ? null : Str.get("en", Names.BRACHOS_DOC[k]), Names.BRACHOS_HE[k], 12.5f,
                            !"b_hamita".equals(Names.BRACHOS_DOC[k]));
                    if ("b_hamita".equals(Names.BRACHOS_DOC[k]) && br instanceof LinearLayout) {
                        fitBrachosRow((LinearLayout) br, 12.5f);
                    }
                    this.rl.addRow(br, "b_hamita".equals(Names.BRACHOS_DOC[k]) && !Str.rtl(this.lang) ? 40 : 28, new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            openDoc(Names.BRACHOS_DOC[k], Names.BRACHOS_HE[k], Str.get("en", Names.BRACHOS_DOC[k]));
                        }
                    });
                }
                break;
            case "tehillim": {
                setHeader(Str.rtl(this.lang) ? null : "Tehillim", "תהלים");
                final int dm = luach.hebrewDayOfMonth();
                // Day of the month with its month (e.g. ג׳ טבת), so it doesn't read like a weekday.
                String today = Ui.gem(dm) + " " + YahrzeitListActivity.monthName(
                        luach.hebrewToday().getJewishMonth(), luach.hebrewToday().getJewishYear());
                this.rl.addRow(uiRow(Str.get(this.lang, "todayTehillim"), today), 30, new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        openMonthDay(dm);
                    }
                });
                String[] labels = {"byMonth", "byWeek", "byPerek"};
                final String[] kinds = {"tehillim_month", "tehillim_week", "tehillim_perek"};
                for (int i = 0; i < 3; i++) {
                    final int j = i;
                    this.rl.addRow(uiRow(Str.get(this.lang, labels[j]), null), 30, new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            Intent intent = new Intent(ListActivity.this, ListActivity.class);
                            intent.putExtra("kind", kinds[j]);
                            go(intent);
                        }
                    });
                }
                break;
            }
            case "tehillim_month":
                setHeader(Str.rtl(this.lang) ? null : Str.get("en", "byMonth"), Str.rtl(this.lang) ? Str.get(this.lang, "byMonth") : "תהלים");
                for (int i = 0; i < 30; i++) {
                    final int day = i + 1;
                    String range;
                    if (Names.MONTH_START[i] == Names.MONTH_END[i]) {
                        // Days 25 and 26 split kapitel 119.
                        range = day == 25 ? "119:1–96" : "119:97–176";
                    } else {
                        range = Names.MONTH_START[i] + "–" + Names.MONTH_END[i];
                    }
                    this.rl.addRow(row(range, "יום " + Ui.gem(day), 13.5f), 27, new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            openMonthDay(day);
                        }
                    });
                }
                focus = luach.hebrewDayOfMonth() - 1;
                break;
            case "tehillim_week":
                setHeader(Str.rtl(this.lang) ? null : Str.get("en", "byWeek"), Str.rtl(this.lang) ? Str.get(this.lang, "byWeek") : "תהלים");
                for (int i = 0; i < 7; i++) {
                    final int k2 = i;
                    this.rl.addRow(uiRow(Str.week(this.lang, k2), Names.WEEK_START[k2] + "–" + Names.WEEK_END[k2]), 27, new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            openTehillim(Names.WEEK_START[k2], Names.WEEK_END[k2], 0, 0, "תהלים · " + Str.WEEK_HE[k2]);
                        }
                    });
                }
                focus = luach.hebrewDow();
                break;
            case "tehillim_perek":
                setHeader(Str.rtl(this.lang) ? null : Str.get("en", "byPerek"), Str.rtl(this.lang) ? Str.get(this.lang, "byPerek") : "תהלים");
                for (int i = 1; i <= 150; i++) {
                    final int ch = i;
                    this.rl.addRow(row(String.valueOf(ch), "מזמור " + Ui.gem(ch), 13.5f), 26, new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            openTehillim(ch, ch, 0, 0, "תהלים " + Ui.gem(ch));
                        }
                    });
                }
                break;
            case "bookmarks": {
                setHeader(Str.rtl(this.lang) ? null : "Bookmarks", "סימנים");
                List<Prefs.Bookmark> list = this.prefs.bookmarks();
                setMenuVisible(!list.isEmpty());
                if (list.isEmpty()) {
                    enableHelpKey();
                    TextView empty = Ui.text(this, Str.get(this.lang, "noBookmarks"), 14.0f, this.pal.ink2, Ui.plexSemi);
                    empty.setGravity(Gravity.CENTER);
                    if (Str.rtl(this.lang)) {
                        empty.setTextDirection(View.TEXT_DIRECTION_RTL);
                    }
                    this.body.addView(empty, fill());
                    fadeIn(empty);
                    return;
                }
                for (final Prefs.Bookmark b : list) {
                    this.rl.addRow(row(Str.rtl(this.lang) ? null : Names.docEn(b.doc), Doc.gershayim(b.title), 13.0f), 28, new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            Intent intent = new Intent(ListActivity.this, ReaderActivity.class);
                            intent.putExtra("doc", b.doc);
                            intent.putExtra("nusach", b.nusach);
                            intent.putExtra("para", b.para);
                            intent.putExtra("from", b.from);
                            intent.putExtra("to", b.to);
                            go(intent);
                        }
                    });
                }
                break;
            }
        }
        this.body.addView(this.rl.view(), fill());
        if (!"bookmarks".equals(this.kind)) {
            enableHelpKey();
        }
        final int f = keep >= 0 ? keep : focus;
        this.rl.scroll.post(new Runnable() {
            @Override
            public void run() {
                rl.focus(Math.max(0, Math.min(f, rl.rows.size() - 1)));
            }
        });
    }

    private void openDoc(String str, String str2, String str3) {
        Intent intent = new Intent(this, ReaderActivity.class);
        intent.putExtra("doc", str);
        intent.putExtra("he", str2);
        intent.putExtra("en", str3);
        go(intent);
    }

    private void openMonthDay(int i) {
        int max = Math.max(1, Math.min(30, i)) - 1;
        if (i == 25) {
            openTehillim(119, 119, 1, 96, "תהלים · יום " + Ui.gem(i));
        } else if (i == 26) {
            openTehillim(119, 119, 97, 176, "תהלים · יום " + Ui.gem(i));
        } else {
            openTehillim(Names.MONTH_START[max], Names.MONTH_END[max], 0, 0, "תהלים · יום " + Ui.gem(i));
        }
    }

    private void openTehillim(int i, int i2, int i3, int i4, String str) {
        Intent intent = new Intent(this, ReaderActivity.class);
        intent.putExtra("doc", "tehillim");
        intent.putExtra("he", str);
        intent.putExtra("en", "Tehillim");
        intent.putExtra("chFrom", i);
        intent.putExtra("chTo", i2);
        if (i3 > 0) {
            intent.putExtra("vFrom", i3);
            intent.putExtra("vTo", i4);
        }
        go(intent);
    }

    @Override
    protected String helpScreenKey() {
        if (this.kind != null && this.kind.startsWith("tehillim")) {
            return "tehillim";
        }
        if ("brachos".equals(this.kind)) {
            return "brachos";
        }
        if ("bookmarks".equals(this.kind)) {
            return "bookmarks";
        }
        return null;
    }

    @Override
    protected void onMenuKey() {
        if (this.helpKeyEnabled()) {
            showHelp();
            return;
        }
        if (!"bookmarks".equals(this.kind) || this.rl == null) {
            return;
        }
        View focused = focused();
        final int i = focused == null ? -1 : this.rl.rows.indexOf(focused);
        if (i < 0) {
            return;
        }
        Popup newPopup = newPopup(null);
        newPopup.ui(Str.get(this.lang, "deleteBookmark"), new Runnable() {
            @Override
            public void run() {
                List<Prefs.Bookmark> list = prefs.bookmarks();
                if (i < list.size()) {
                    list.remove(i);
                    prefs.saveBookmarks(list);
                }
                build(Math.max(0, i - 1));
            }
        });
        newPopup.ui(Str.get(this.lang, "cancel"), null);
        addHelpItem(newPopup);
        newPopup.show(0);
    }

    @Override
    public boolean onKeyUp(int i, KeyEvent keyEvent) {
        if (i >= 7 && i <= 16 && this.rl != null) {
            int i2 = i - 7;
            if ("tehillim_perek".equals(this.kind) || "tehillim_month".equals(this.kind)) {
                int i3 = (this.typed * 10) + i2;
                this.typed = i3;
                if (i3 > this.rl.rows.size()) {
                    this.typed = i2;
                }
                int i4 = this.typed;
                if (i4 >= 1) {
                    this.rl.focus(i4 - 1);
                }
                this.h.removeCallbacksAndMessages(null);
                this.h.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        ListActivity.this.typed = 0;
                    }
                }, 1200L);
                return true;
            }
            if (i2 >= 1 && i2 <= this.rl.rows.size()) {
                this.rl.rows.get(i - 8).performClick();
                return true;
            }
        }
        return super.onKeyUp(i, keyEvent);
    }
}
