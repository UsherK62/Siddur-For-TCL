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
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar;
import java.util.ArrayList;
import java.util.List;

public class YahrzeitListActivity extends BaseActivity {
    LinearLayout card;
    private final List<Yahrzeit> items = new ArrayList<>();
    private String focusedId;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setHeaderUi("yahrzeits");
        this.barLeft.setText(Str.get(this.lang, "menu"));
        setMenuVisible(true);
        RowList.ClipScroll sv = new RowList.ClipScroll(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setPadding(Ui.dp(this, 7.0f), Ui.dp(this, 8.0f), Ui.dp(this, 7.0f), Ui.dp(this, 7.0f));
        sv.setClipToPadding(false);
        FrameLayout frame = new FrameLayout(this);
        this.card = card();
        frame.addView(this.card, new FrameLayout.LayoutParams(-1, -2));
        sv.addView(frame, new FrameLayout.LayoutParams(-1, -2));
        this.body.addView(sv, fill());
        fillRows();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (this.card != null) {
            fillRows();
        }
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

    private void fillRows() {
        this.card.removeAllViews();
        this.items.clear();
        this.items.addAll(Yahrzeit.load(this.prefs));
        if (this.items.isEmpty()) {
            // On-screen Add is the empty-state action. Hide Menu so Add is not also in the popup.
            setMenuVisible(false);
            addRow(null, Str.get(this.lang, "add"), "", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    addNew();
                }
            });
            this.card.getChildAt(0).requestFocus();
            return;
        }
        setMenuVisible(true);
        SetRow keep = null;
        for (final Yahrzeit y : this.items) {
            String sub = dateLabel(y);
            String rel = Yahrzeit.relLabel(this.lang, y.relation);
            if (rel.length() > 0) {
                sub = sub.length() > 0 ? (sub + " · " + rel) : rel;
            }
            SetRow row = addRow(y.id, y.displayName(), sub, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openDetail(y.id);
                }
            });
            if (y.id.equals(this.focusedId)) {
                keep = row;
            }
        }
        (keep != null ? keep : (SetRow) firstRow()).requestFocus();
    }

    private View firstRow() {
        for (int i = 0; i < this.card.getChildCount(); i++) {
            if (this.card.getChildAt(i) instanceof SetRow) {
                return this.card.getChildAt(i);
            }
        }
        return this.card.getChildAt(0);
    }

    static String monthName(int month, int year) {
        if (month == 13) {
            return "אדר ב׳";
        }
        if (month == 12) {
            return year > 0 && com.kosherjava.zmanim.hebrewcalendar.JewishDate.isJewishLeapYear(year) ? "אדר א׳" : "אדר";
        }
        String[] names = {"", "ניסן", "אייר", "סיון", "תמוז", "אב", "אלול", "תשרי", "חשון", "כסלו", "טבת", "שבט", "אדר"};
        return month >= 1 && month < names.length ? names[month] : "";
    }

    private String dateLabel(Yahrzeit y) {
        HebrewDateFormatter f = new HebrewDateFormatter();
        f.setHebrewFormat(true);
        f.setUseGershGershayim(true);
        int year = y.year > 0 ? y.year : 5785;
        int[] md = YahrzeitDates.observed(year, y.month, y.day, y.year);
        String he = f.formatHebrewNumber(md[1]) + " " + monthName(y.month, y.year);
        if (y.year > 0) {
            he = he + " " + f.formatHebrewNumber(y.year);
        }
        return he;
    }

    private SetRow addRow(final String id, String title, String sub, View.OnClickListener click) {
        if (this.card.getChildCount() > 0) {
            View div = new View(this);
            div.setBackgroundColor(this.pal.line);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1.0f)));
            int inset = Ui.dp(this, 9.0f);
            dl.leftMargin = inset;
            dl.rightMargin = inset;
            this.card.addView(div, dl);
        }
        final SetRow row = new SetRow(this, this.pal, this.lang, id == null ? "add" : id, title, 32.0f, 42.0f, 13.0f);
        row.setSub(sub);
        row.setOnClickListener(click);
        row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean has) {
                row.setOpen(has, true);
                if (has) {
                    focusedId = id;
                }
            }
        });
        this.card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 32.0f)));
        return row;
    }

    private void addNew() {
        go(new Intent(this, YahrzeitEditActivity.class));
    }

    private void openDetail(String id) {
        Intent i = new Intent(this, YahrzeitDetailActivity.class);
        i.putExtra("id", id);
        go(i);
    }

    private void openEdit(String id) {
        Intent i = new Intent(this, YahrzeitEditActivity.class);
        i.putExtra("id", id);
        go(i);
    }

    private void confirmDelete(final String id) {
        Popup p = newPopup(null);
        p.ui(Str.get(this.lang, "delete"), new Runnable() {
            @Override
            public void run() {
                Yahrzeit.remove(prefs, id);
                Reminders.scheduleAll(YahrzeitListActivity.this);
                focusedId = null;
                fillRows();
            }
        });
        p.ui(Str.get(this.lang, "cancel"), null);
        p.current(1).show(1);
    }

    @Override
    protected void onMenuKey() {
        // While the list is empty the on-screen Add row is enough; do not also open a one-item Add menu.
        if (this.items.isEmpty()) {
            return;
        }
        Popup p = newPopup(null);
        p.ui(Str.get(this.lang, "add"), new Runnable() {
            @Override
            public void run() {
                addNew();
            }
        });
        final String id = this.focusedId;
        if (id != null) {
            p.ui(Str.get(this.lang, "edit"), new Runnable() {
                @Override
                public void run() {
                    openEdit(id);
                }
            });
            p.ui(Str.get(this.lang, "delete"), new Runnable() {
                @Override
                public void run() {
                    confirmDelete(id);
                }
            });
        }
        addHelpItem(p);
        p.show(0);
    }

    @Override
    protected String helpScreenKey() {
        return "yahrzeits";
    }

    @Override
    protected boolean helpOffersFullPage() {
        return true;
    }

    @Override
    protected boolean onOkKey() {
        View f = focused();
        if (f != null) {
            f.performClick();
            return true;
        }
        return super.onOkKey();
    }
}
