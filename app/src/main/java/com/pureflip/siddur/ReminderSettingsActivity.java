package com.pureflip.siddur;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Zman reminder switches. OK toggles the focused reminder on or off.
 * The left soft key, labelled {@code Set time} / {@code קבע זמן}, opens the
 * time picker on rows that have an adjustable time (not yahrzeit evening or
 * morning). This screen owns the left key via {@link #claimLeftKey}, so Help
 * does not appear here. Picking a time also turns the reminder on.
 */
public class ReminderSettingsActivity extends BaseActivity {
    final List<Row> rows = new ArrayList<>();
    private LinearLayout card;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setHeaderUi("reminders");
        RowList.ClipScroll sv = new RowList.ClipScroll(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setFillViewport(true);
        sv.setPadding(Ui.dp(this, 7.0f), Ui.dp(this, 8.0f), Ui.dp(this, 7.0f), Ui.dp(this, 7.0f));
        sv.setClipToPadding(false);
        FrameLayout frame = new FrameLayout(this);
        this.card = card();
        frame.addView(this.card, new FrameLayout.LayoutParams(-1, -2));
        sv.addView(frame, new FrameLayout.LayoutParams(-1, -2));
        addZman("remindShema", "shema");
        addZman("remindMincha", "mincha");
        addZman("remindOmer", "omer");
        addZman("remindLevana", "levana");
        addFlag("yahrzeitEve", "eve", "בשקיעה", "at shkiah");
        addFlag("yahrzeitDay", "day", "בעלות השחר", "at alos");
        this.body.addView(sv, fill());
        if (!this.rows.isEmpty()) {
            this.rows.get(0).row.requestFocus();
        }
        updateLeftKey();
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

    private void addZman(String key, String kind) {
        Row r = makeRow(key, kind, true);
        this.rows.add(r);
        refresh(r);
    }

    private void addFlag(String key, String kind, String heWhen, String enWhen) {
        Row r = makeRow(key, kind, false);
        r.whenHe = heWhen;
        r.whenEn = enWhen;
        this.rows.add(r);
        refresh(r);
    }

    private Row makeRow(String key, final String kind, final boolean timed) {
        final Row r = new Row();
        r.kind = kind;
        r.timed = timed;
        r.row = new SetRow(this, this.pal, this.lang, key, Str.get(this.lang, key), 36.0f, 46.0f, 13.0f);
        r.toggle = new Marks.Toggle(this, this.pal, isOn(kind));
        r.row.setValue(r.toggle);
        r.row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onRowOk(r);
            }
        });
        r.row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean has) {
                r.row.setOpen(has, true);
                if (has) {
                    updateLeftKey();
                }
            }
        });
        if (this.card.getChildCount() > 0) {
            View div = new View(this);
            div.setBackgroundColor(this.pal.line);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1.0f)));
            int inset = Ui.dp(this, 9.0f);
            dl.leftMargin = inset;
            dl.rightMargin = inset;
            this.card.addView(div, dl);
        }
        this.card.addView(r.row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 36.0f)));
        return r;
    }

    private boolean isOn(String kind) {
        if ("shema".equals(kind)) {
            return this.prefs.remindShema();
        }
        if ("mincha".equals(kind)) {
            return this.prefs.remindMincha();
        }
        if ("omer".equals(kind)) {
            return this.prefs.remindOmer();
        }
        if ("levana".equals(kind)) {
            return this.prefs.remindLevana();
        }
        if ("eve".equals(kind)) {
            return this.prefs.yahrzeitEve();
        }
        return this.prefs.yahrzeitDay();
    }

    private void setOn(String kind, boolean on) {
        if ("shema".equals(kind)) {
            this.prefs.remindShema(on);
        } else if ("mincha".equals(kind)) {
            this.prefs.remindMincha(on);
        } else if ("omer".equals(kind)) {
            this.prefs.remindOmer(on);
        } else if ("levana".equals(kind)) {
            this.prefs.remindLevana(on);
        } else if ("eve".equals(kind)) {
            this.prefs.yahrzeitEve(on);
        } else {
            this.prefs.yahrzeitDay(on);
        }
    }

    private String timeText(Row r) {
        if (!isOn(r.kind)) {
            return "";
        }
        if (!r.timed) {
            return Str.rtl(this.lang) ? r.whenHe : r.whenEn;
        }
        int min;
        if ("shema".equals(r.kind)) {
            min = this.prefs.shemaLeadMin();
        } else if ("mincha".equals(r.kind)) {
            min = this.prefs.minchaLeadMin();
        } else if ("omer".equals(r.kind)) {
            min = this.prefs.omerAfterMin();
        } else {
            min = this.prefs.levanaAfterMin();
        }
        return ReminderTimes.rowLabel(this.lang, r.kind, min);
    }

    private void refresh(Row r) {
        boolean on = isOn(r.kind);
        r.toggle.setOn(on, false);
        r.row.setSub(timeText(r));
    }

    private void flip(Row r) {
        setOn(r.kind, !isOn(r.kind));
        refresh(r);
        Reminders.scheduleAll(this);
    }

    private void onRowOk(Row r) {
        flip(r);
    }

    private void openPicker(final Row r) {
        final int[] opts;
        final boolean after;
        int curVal;
        if ("shema".equals(r.kind)) {
            opts = Prefs.SHEMA_LEAD;
            after = false;
            curVal = this.prefs.shemaLeadMin();
        } else if ("mincha".equals(r.kind)) {
            opts = Prefs.MINCHA_LEAD;
            after = false;
            curVal = this.prefs.minchaLeadMin();
        } else if ("omer".equals(r.kind)) {
            opts = Prefs.AFTER_TZEIS;
            after = true;
            curVal = this.prefs.omerAfterMin();
        } else {
            opts = Prefs.AFTER_TZEIS;
            after = true;
            curVal = this.prefs.levanaAfterMin();
        }
        Popup p = newPopup(ReminderTimes.pickerHeading(this.lang, r.kind));
        int cur = 0;
        for (int i = 0; i < opts.length; i++) {
            final int min = opts[i];
            if (min == curVal) {
                cur = i;
            }
            String lab = ReminderTimes.pickerAmount(this.lang, min, after);
            p.ui(lab, new Runnable() {
                @Override
                public void run() {
                    if ("shema".equals(r.kind)) {
                        prefs.shemaLeadMin(min);
                    } else if ("mincha".equals(r.kind)) {
                        prefs.minchaLeadMin(min);
                    } else if ("omer".equals(r.kind)) {
                        prefs.omerAfterMin(min);
                    } else {
                        prefs.levanaAfterMin(min);
                    }
                    if (!isOn(r.kind)) {
                        setOn(r.kind, true);
                    }
                    refresh(r);
                    Reminders.scheduleAll(ReminderSettingsActivity.this);
                }
            });
        }
        p.current(cur).show(cur);
    }

    @Override
    protected void onMenuKey() {
        if (this.popup != null && this.popup.isShowing()) {
            return;
        }
        Row r = focusedRow();
        if (r != null && r.timed) {
            openPicker(r);
        }
    }

    /** Show "Set time" only on a focused row that has an adjustable time. */
    void updateLeftKey() {
        if (this.popup != null && this.popup.isShowing()) {
            claimLeftKey(null);
            return;
        }
        Row r = focusedRow();
        if (r == null && !this.rows.isEmpty()) {
            r = this.rows.get(0);
        }
        claimLeftKey(r != null && r.timed ? Str.get(this.lang, "setTime") : null);
    }

    @Override
    protected void onOverlayOpen() {
        claimLeftKey(null);
    }

    @Override
    protected void onOverlayClose() {
        updateLeftKey();
    }

    private Row focusedRow() {
        View f = focused();
        for (Row r : this.rows) {
            if (r.row == f) {
                return r;
            }
        }
        return null;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (this.popup != null && this.popup.isShowing()) {
            return super.onKeyDown(keyCode, event);
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            Row r = focusedRow();
            if (r != null) {
                flip(r);
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected boolean onOkKey() {
        if (this.popup != null && this.popup.isShowing()) {
            return super.onOkKey();
        }
        Row r = focusedRow();
        if (r != null) {
            onRowOk(r);
            return true;
        }
        return super.onOkKey();
    }

    static final class Row {
        SetRow row;
        Marks.Toggle toggle;
        String kind;
        boolean timed;
        String whenHe;
        String whenEn;
    }
}
