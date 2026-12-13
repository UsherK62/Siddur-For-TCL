package com.pureflip.siddur;

import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/** Add or edit one yahrzeit. Name and date are required. Text fields are normal EditTexts for T9. */
public class YahrzeitEditActivity extends BaseActivity {
    private Yahrzeit existing;
    EditText name;
    EditText father;
    EditText place;
    EditText notes;
    private TextView benVal;
    private TextView relVal;
    private TextView monthVal;
    private TextView dayVal;
    private TextView yearVal;
    private int year;
    private Marks.Toggle kaddish;
    private String benBas = "";
    private String relation = "";
    private int month = 7;
    private int day = 1;
    private RowList.ClipScroll sv;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        // The TCL keypad IME shows a thin mode strip ([English] / [--]) at the bottom.
        // adjustResize shrinks the window and lifts our soft-key bar above that strip.
        // adjustPan keeps the bar at the bottom of the window and pans so the field stays in view.
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);
        setHeaderUi("yahrzeit");
        enableHelpKey();
        String id = getIntent().getStringExtra("id");
        if (id != null) {
            this.existing = Yahrzeit.find(Yahrzeit.load(this.prefs), id);
        }
        if (this.existing != null) {
            this.month = this.existing.month;
            this.day = this.existing.day;
            this.year = this.existing.year;
            this.benBas = this.existing.benBas == null ? "" : this.existing.benBas;
            this.relation = this.existing.relation == null ? "" : this.existing.relation;
        }
        this.sv = new RowList.ClipScroll(this);
        this.sv.setVerticalScrollBarEnabled(false);
        this.sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        this.sv.setPadding(Ui.dp(this, 7.0f), Ui.dp(this, 8.0f), Ui.dp(this, 7.0f), Ui.dp(this, 7.0f));
        this.sv.setClipToPadding(false);
        FrameLayout frame = new FrameLayout(this);
        LinearLayout card = card();

        this.name = edit(false);
        if (this.existing != null) {
            this.name.setText(this.existing.name);
        }
        addField(card, Str.get(this.lang, "name"), this.name);

        this.benVal = valueLabel(benLabel());
        addPicker(card, "benBas", Str.get(this.lang, "benBas"), this.benVal, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickBen();
            }
        });

        this.father = edit(false);
        if (this.existing != null) {
            this.father.setText(this.existing.father);
        }
        addField(card, Str.get(this.lang, "fatherName"), this.father);

        this.relVal = valueLabel(relDisplay());
        addPicker(card, "relation", Str.get(this.lang, "relation"), this.relVal, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickRelation();
            }
        });

        this.monthVal = valueLabel(monthLabel());
        addPicker(card, "month", Str.get(this.lang, "month"), this.monthVal, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickMonth();
            }
        });

        this.dayVal = valueLabel(YahrzeitDates.heNum(this.day));
        addPicker(card, "day", Str.get(this.lang, "day"), this.dayVal, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickDay();
            }
        });

        this.yearVal = valueLabel(yearLabel());
        addPicker(card, "year", Str.get(this.lang, "yearOptional"), this.yearVal, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickYear();
            }
        });

        this.place = edit(false);
        if (this.existing != null) {
            this.place.setText(this.existing.place);
        }
        addField(card, Str.get(this.lang, "burialPlace"), this.place);

        this.notes = edit(true);
        if (this.existing != null) {
            this.notes.setText(this.existing.notes);
        }
        addField(card, Str.get(this.lang, "notes"), this.notes);

        this.kaddish = new Marks.Toggle(this, this.pal, this.existing != null && this.existing.kaddish);
        addToggle(card, "sayKaddish", Str.get(this.lang, "sayKaddish"), this.kaddish, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                kaddish.setOn(!kaddish.isOn(), true);
            }
        });

        frame.addView(card, new FrameLayout.LayoutParams(-1, -2));
        this.sv.addView(frame, new FrameLayout.LayoutParams(-1, -2));
        this.body.addView(this.sv, fill());
        this.name.requestFocus();
    }

    @Override
    protected String helpScreenKey() {
        return "yahrzeitEdit";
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

    private EditText edit(boolean multi) {
        EditText e = new EditText(this);
        e.setBackground(null);
        e.setPadding(0, 0, 0, 0);
        e.setTextColor(this.pal.ink);
        e.setTextSize(13.5f);
        e.setHint("");
        if (multi) {
            e.setSingleLine(false);
            e.setMinLines(2);
            e.setMaxLines(4);
            e.setImeOptions(EditorInfo.IME_FLAG_NO_ENTER_ACTION);
            e.setGravity(Gravity.TOP);
        } else {
            e.setSingleLine(true);
            e.setImeOptions(EditorInfo.IME_ACTION_NEXT);
            e.setGravity(Gravity.CENTER_VERTICAL);
        }
        applyTypingDirection(e);
        e.setTypeface(Ui.face("he", 600));
        e.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean has) {
                if (has) {
                    keepFieldVisible(v);
                }
            }
        });
        return e;
    }


    /** First strong character wins; an empty field follows the app language. */
    void applyTypingDirection(EditText e) {
        e.setTextDirection(Str.rtl(this.lang)
                ? View.TEXT_DIRECTION_FIRST_STRONG_RTL
                : View.TEXT_DIRECTION_FIRST_STRONG_LTR);
        e.setTextAlignment(View.TEXT_ALIGNMENT_TEXT_START);
    }

    /** Scroll the field (and its label) into the list viewport so adjustPan is not fighting a clipped row. */
    void keepFieldVisible(View field) {
        if (this.sv == null || field == null) {
            return;
        }
        final View target = field.getParent() instanceof View ? (View) field.getParent() : field;
        this.sv.post(new Runnable() {
            @Override
            public void run() {
                Rect r = new Rect(0, 0, target.getWidth(), target.getHeight());
                sv.requestChildRectangleOnScreen(target, r, true);
            }
        });
    }

    private TextView valueLabel(String s) {
        TextView t = Ui.line(this, s == null ? "" : s, 13.0f, this.pal.ink2, Ui.face("he", 600));
        Ui.hebrew(t);
        return t;
    }

    private void addField(LinearLayout card, String label, View field) {
        divider(card);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(Ui.dp(this, 9.0f), Ui.dp(this, 5.0f), Ui.dp(this, 9.0f), Ui.dp(this, 5.0f));
        row.setFocusable(false);
        TextView lab = Ui.line(this, label, 10.5f, this.pal.head, Ui.face(this.lang, 700));
        if (Str.rtl(this.lang)) {
            Ui.hebrew(lab);
        } else {
            Ui.latin(lab);
        }
        row.addView(lab, new LinearLayout.LayoutParams(-1, -2));
        row.addView(field, new LinearLayout.LayoutParams(-1, -2));
        if (field instanceof EditText) {
            applyTypingDirection((EditText) field);
        }
        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void addPicker(LinearLayout card, String key, String label, TextView value, View.OnClickListener click) {
        divider(card);
        final SetRow row = new SetRow(this, this.pal, this.lang, key, label, 28.0f, 36.0f, 13.5f);
        row.setValue(value);
        row.setOnClickListener(click);
        row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean has) {
                row.setOpen(has, true);
            }
        });
        card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 28.0f)));
    }

    private void addToggle(LinearLayout card, String key, String label, Marks.Toggle t, View.OnClickListener click) {
        divider(card);
        final SetRow row = new SetRow(this, this.pal, this.lang, key, label, 28.0f, 36.0f, 13.5f);
        row.setValue(t);
        row.setOnClickListener(click);
        row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean has) {
                row.setOpen(has, true);
            }
        });
        card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 28.0f)));
    }

    private void divider(LinearLayout card) {
        if (card.getChildCount() == 0) {
            return;
        }
        View div = new View(this);
        div.setBackgroundColor(this.pal.line);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1.0f)));
        int inset = Ui.dp(this, 9.0f);
        dl.leftMargin = inset;
        dl.rightMargin = inset;
        card.addView(div, dl);
    }

    private int yearOrZero() {
        return this.year;
    }

    private String yearLabel() {
        return this.year > 0 ? YahrzeitDates.heNum(this.year) : Str.get(this.lang, "unknownYear");
    }

    private String monthLabel() {
        return YahrzeitListActivity.monthName(this.month, yearOrZero());
    }

    /** Shows the chosen בן / בת; before a choice, the default בן (what the saved name uses anyway). */
    private String benLabel() {
        return this.benBas == null || this.benBas.isEmpty() ? "בן" : this.benBas;
    }

    /** Shows the chosen relation; before a choice, "Not set" so the row reads as a choice. */
    private String relDisplay() {
        String s = Yahrzeit.relLabel(this.lang, this.relation);
        return s == null || s.isEmpty() ? Str.get(this.lang, "notSet") : s;
    }

    private void pickBen() {
        Popup p = newPopup(Str.get(this.lang, "benBas"));
        String[] opts = {"בן", "בת"};
        int cur = 0;
        for (int i = 0; i < opts.length; i++) {
            final String v = opts[i];
            if (v.equals(this.benBas)) {
                cur = i;
            }
            p.item(null, v, new Runnable() {
                @Override
                public void run() {
                    benBas = v;
                    benVal.setText(v);
                }
            });
        }
        p.current(cur).show(cur);
    }

    private void pickRelation() {
        Popup p = newPopup(Str.get(this.lang, "relation"));
        int cur = 0;
        for (int i = 0; i < Yahrzeit.REL_KEYS.length; i++) {
            final String k = Yahrzeit.REL_KEYS[i];
            if (k.equals(this.relation)) {
                cur = i;
            }
            p.ui(Yahrzeit.relLabel(this.lang, k), new Runnable() {
                @Override
                public void run() {
                    relation = k;
                    relVal.setText(relDisplay());
                }
            });
        }
        p.current(cur).show(cur);
    }

    private void pickMonth() {
        Popup p = newPopup(Str.get(this.lang, "month"));
        int y = yearOrZero();
        boolean leap = y > 0 && com.kosherjava.zmanim.hebrewcalendar.JewishDate.isJewishLeapYear(y);
        int[] months = leap
                ? new int[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13}
                : (y > 0 ? new int[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12}
                        : new int[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13});
        int cur = 0;
        for (int i = 0; i < months.length; i++) {
            final int m = months[i];
            if (m == this.month) {
                cur = i;
            }
            String lab = YahrzeitListActivity.monthName(m, leap ? y : (m == 13 ? 5784 : 0));
            p.item(null, lab, new Runnable() {
                @Override
                public void run() {
                    month = m;
                    monthVal.setText(monthLabel());
                }
            });
        }
        p.current(cur).show(cur);
    }

    private void pickDay() {
        Popup p = newPopup(Str.get(this.lang, "day"));
        int cur = Math.max(0, this.day - 1);
        for (int d = 1; d <= 30; d++) {
            final int dd = d;
            p.item(null, YahrzeitDates.heNum(d), new Runnable() {
                @Override
                public void run() {
                    day = dd;
                    dayVal.setText(YahrzeitDates.heNum(dd));
                }
            });
        }
        p.show(cur);
    }

    private void pickYear() {
        Popup p = newPopup(Str.get(this.lang, "yearOptional"));
        final int now = Luach.current(this.prefs).hebrewToday().getJewishYear();
        final int oldest = now - 120;
        p.ui(Str.get(this.lang, "unknownYear"), new Runnable() {
            @Override
            public void run() {
                year = 0;
                yearVal.setText(yearLabel());
                monthVal.setText(monthLabel());
            }
        });
        int focus = 1; // current year is the first numeric row; used when no year is set
        int marked = this.year > 0 ? -1 : 0; // לא ידוע is the saved value when year is 0
        for (int y = now, i = 1; y >= oldest; y--, i++) {
            final int yy = y;
            if (yy == this.year) {
                focus = i;
                marked = i;
            }
            p.item(null, YahrzeitDates.heNum(yy), new Runnable() {
                @Override
                public void run() {
                    year = yy;
                    yearVal.setText(yearLabel());
                    monthVal.setText(monthLabel());
                }
            });
        }
        if (marked >= 0) {
            p.current(marked);
        }
        p.show(focus);
    }

    void openYearPickerForTest() {
        pickYear();
    }

    private void save() {
        String n = this.name.getText().toString().trim();
        if (n.isEmpty()) {
            return;
        }
        List<Yahrzeit> list = Yahrzeit.load(this.prefs);
        Yahrzeit y = this.existing;
        if (y == null) {
            y = Yahrzeit.create(n, this.day, this.month, yearOrZero());
            list.add(y);
        }
        y.name = n;
        y.day = this.day;
        y.month = this.month;
        y.year = yearOrZero();
        y.benBas = this.benBas;
        y.father = this.father.getText().toString().trim();
        y.relation = this.relation;
        y.place = this.place.getText().toString().trim();
        y.notes = this.notes.getText().toString().trim();
        y.kaddish = this.kaddish.isOn();
        Yahrzeit.save(this.prefs, list);
        Reminders.scheduleAll(this);
        finish();
    }

    EditText[] typingFields() {
        return new EditText[] { this.name, this.father, this.place, this.notes };
    }

    void scrollBottomForTest() {
        this.sv.fullScroll(View.FOCUS_DOWN);
        this.sv.scrollTo(0, this.sv.getChildAt(0).getHeight());
    }

    @Override
    protected boolean onOkKey() {
        View f = focused();
        if (f instanceof SetRow) {
            f.performClick();
            return true;
        }
        save();
        return true;
    }
}
