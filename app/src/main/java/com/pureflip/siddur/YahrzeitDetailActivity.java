package com.pureflip.siddur;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter;

/** Read-only view of one yahrzeit. Menu offers edit and delete. */
public class YahrzeitDetailActivity extends BaseActivity {
    private Yahrzeit y;
    private RowList.ClipScroll sv;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.barLeft.setText(Str.get(this.lang, "menu"));
        setMenuVisible(true);
        this.sv = new RowList.ClipScroll(this);
        this.sv.setVerticalScrollBarEnabled(false);
        this.sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        this.sv.setPadding(Ui.dp(this, 7.0f), Ui.dp(this, 8.0f), Ui.dp(this, 7.0f), Ui.dp(this, 7.0f));
        this.sv.setClipToPadding(false);
        this.body.addView(this.sv, fill());
        bind();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bind();
    }

    private void bind() {
        String id = getIntent().getStringExtra("id");
        this.y = Yahrzeit.find(Yahrzeit.load(this.prefs), id);
        if (this.y == null) {
            finish();
            return;
        }
        setHeader(null, this.y.displayName());
        this.sv.removeAllViews();
        FrameLayout frame = new FrameLayout(this);
        LinearLayout card = card();
        addLine(card, Str.get(this.lang, "name"), this.y.name, true);
        if (notEmpty(this.y.benBas) || notEmpty(this.y.father)) {
            String bb = notEmpty(this.y.benBas) ? this.y.benBas : "בן";
            addLine(card, Str.get(this.lang, "benBas"), bb, true);
            if (notEmpty(this.y.father)) {
                addLine(card, Str.get(this.lang, "fatherName"), this.y.father, true);
            }
        }
        String rel = Yahrzeit.relLabel(this.lang, this.y.relation);
        if (rel.length() > 0) {
            addLine(card, Str.get(this.lang, "relation"), rel, true);
        }
        addLine(card, Str.get(this.lang, "day"), dateLabel(this.y), true);
        if (this.y.year > 0) {
            HebrewDateFormatter f = new HebrewDateFormatter();
            f.setHebrewFormat(true);
            f.setUseGershGershayim(true);
            addLine(card, Str.get(this.lang, "year"), f.formatHebrewNumber(this.y.year), true);
        }
        if (notEmpty(this.y.place)) {
            addLine(card, Str.get(this.lang, "burialPlace"), this.y.place, true);
        }
        if (notEmpty(this.y.notes)) {
            addLine(card, Str.get(this.lang, "notes"), this.y.notes, true);
        }
        if (this.y.kaddish) {
            addLine(card, Str.get(this.lang, "sayKaddish"), Str.get(this.lang, "sayKaddish"), true);
        }
        frame.addView(card, new FrameLayout.LayoutParams(-1, -2));
        this.sv.addView(frame, new FrameLayout.LayoutParams(-1, -2));
        View first = firstFocus(card);
        if (first != null) {
            first.requestFocus();
        }
    }

    private static boolean notEmpty(String s) {
        return s != null && s.trim().length() > 0;
    }

    private String dateLabel(Yahrzeit y) {
        HebrewDateFormatter f = new HebrewDateFormatter();
        f.setHebrewFormat(true);
        f.setUseGershGershayim(true);
        int year = y.year > 0 ? y.year : 5785;
        int[] md = YahrzeitDates.observed(year, y.month, y.day, y.year);
        String he = f.formatHebrewNumber(md[1]) + " " + YahrzeitListActivity.monthName(y.month, y.year);
        if (y.year > 0) {
            he = he + " " + f.formatHebrewNumber(y.year);
        }
        return he;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 3.0f);
        c.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(this.pal.card);
        bg.setCornerRadius(Ui.dp(this, 11.0f));
        c.setBackground(bg);
        c.setElevation(Ui.dp(this, 1.5f));
        return c;
    }

    private void addLine(LinearLayout card, String label, String value, boolean hebrewVal) {
        if (card.getChildCount() > 0) {
            View div = new View(this);
            div.setBackgroundColor(this.pal.line);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1.0f)));
            int inset = Ui.dp(this, 9.0f);
            dl.leftMargin = inset;
            dl.rightMargin = inset;
            card.addView(div, dl);
        }
        final SetRow row = new SetRow(this, this.pal, this.lang, label, label, 26.0f, 34.0f, 11.5f);
        TextView v = Ui.line(this, value, 13.0f, this.pal.ink, Ui.face(hebrewVal ? "he" : this.lang, 600));
        if (hebrewVal) {
            Ui.hebrew(v);
        }
        row.setValue(v);
        row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View view, boolean has) {
                row.setOpen(has, true);
            }
        });
        card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 26.0f)));
    }

    private View firstFocus(LinearLayout card) {
        for (int i = 0; i < card.getChildCount(); i++) {
            if (card.getChildAt(i) instanceof SetRow) {
                return card.getChildAt(i);
            }
        }
        return null;
    }

    private void openEdit() {
        if (this.y == null) {
            return;
        }
        Intent i = new Intent(this, YahrzeitEditActivity.class);
        i.putExtra("id", this.y.id);
        go(i);
    }

    private void confirmDelete() {
        if (this.y == null) {
            return;
        }
        final String id = this.y.id;
        Popup p = newPopup(null);
        p.ui(Str.get(this.lang, "delete"), new Runnable() {
            @Override
            public void run() {
                Yahrzeit.remove(prefs, id);
                Reminders.scheduleAll(YahrzeitDetailActivity.this);
                finish();
            }
        });
        p.ui(Str.get(this.lang, "cancel"), null);
        p.current(1).show(1);
    }

    @Override
    protected void onMenuKey() {
        Popup p = newPopup(null);
        p.ui(Str.get(this.lang, "edit"), new Runnable() {
            @Override
            public void run() {
                openEdit();
            }
        });
        p.ui(Str.get(this.lang, "delete"), new Runnable() {
            @Override
            public void run() {
                confirmDelete();
            }
        });
        addHelpItem(p);
        p.show(0);
    }

    @Override
    protected String helpScreenKey() {
        return "yahrzeit";
    }

    @Override
    protected boolean helpOffersFullPage() {
        return true;
    }

    @Override
    protected boolean onOkKey() {
        openEdit();
        return true;
    }

}
