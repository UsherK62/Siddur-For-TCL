package com.pureflip.siddur;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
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
 * Full-app help: a scrollable page of short sections, in the Settings card style.
 * Up / Down move from section to section; Back closes. No Help key (this is Help).
 */
public class HelpActivity extends BaseActivity {
    SmoothScroll scroll;
    final List<View> heads = new ArrayList<>();
    final List<LinearLayout> cards = new ArrayList<>();
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setMenuVisible(false);
        setHeaderUi("help");
        this.scroll = new SmoothScroll(this);
        this.scroll.edgeCue(this.pal.bg, this.pal.ink2);
        this.content = new LinearLayout(this);
        this.content.setOrientation(LinearLayout.VERTICAL);
        this.content.setPadding(Ui.dp(this, 7.0f), Ui.dp(this, 6.0f), Ui.dp(this, 7.0f), Ui.dp(this, 7.0f));
        this.content.setClipToPadding(false);
        this.scroll.setClipToPadding(false);
        this.scroll.addView(this.content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        this.body.addView(this.scroll, fill());

        for (int i = 0; i < Help.PAGE_SECS.length; i++) {
            addSection(Help.PAGE_SECS[i], i > 0);
        }
        if (!this.cards.isEmpty()) {
            this.cards.get(0).post(new Runnable() {
                @Override
                public void run() {
                    if (!cards.isEmpty()) {
                        cards.get(0).requestFocus();
                    }
                }
            });
        }
    }

    private void addSection(String id, boolean gapAbove) {
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 3.0f), 0, Ui.dp(this, 3.0f), 0);
        // One language only: English UI has no Hebrew twin labels.
        boolean rtl = Str.rtl(this.lang);
        TextView title = Ui.line(this, Help.pageHead(this.lang, id), rtl ? 12.0f : 10.5f,
                this.pal.head, Ui.face(this.lang, 700));
        if (rtl) {
            Ui.hebrew(title);
            title.setTextDirection(View.TEXT_DIRECTION_RTL);
            title.setGravity(Gravity.RIGHT);
        } else {
            Ui.latin(title);
            title.setGravity(Gravity.LEFT);
        }
        head.addView(title, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, SettingsActivity.HEAD_DP));
        if (gapAbove) {
            hl.topMargin = Ui.dp(this, 9.0f);
        }
        head.setTag("head:" + id);
        this.content.addView(head, hl);
        this.heads.add(head);

        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 8.0f);
        card.setPadding(pad, pad, pad, pad);
        styleCard(card, false);
        card.setElevation(Ui.dp(this, 1.5f));
        card.setFocusable(true);
        card.setFocusableInTouchMode(true);
        card.setClickable(true);
        card.setTag("card:" + id);
        TextView body = Ui.text(this, Help.pageBody(this.lang, id), 13.0f, this.pal.ink, Ui.face(this.lang, 500));
        body.setLineSpacing(0.0f, 1.15f);
        if (Str.rtl(this.lang)) {
            Ui.hebrew(body);
            body.setTextDirection(View.TEXT_DIRECTION_RTL);
            body.setGravity(Gravity.RIGHT);
        } else {
            Ui.latin(body);
            body.setGravity(Gravity.LEFT);
        }
        card.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        final int index = this.cards.size();
        card.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean has) {
                styleCard(card, has);
                if (has) {
                    reveal(index);
                }
            }
        });
        card.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View v, int code, KeyEvent e) {
                if (e.getAction() != KeyEvent.ACTION_DOWN) {
                    return false;
                }
                int n = cards.size();
                if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
                    int next = index + 1 < n ? index + 1 : (e.getRepeatCount() == 0 ? 0 : index);
                    cards.get(next).requestFocus();
                    return true;
                }
                if (code == KeyEvent.KEYCODE_DPAD_UP) {
                    int next = index > 0 ? index - 1 : (e.getRepeatCount() == 0 ? n - 1 : index);
                    cards.get(next).requestFocus();
                    return true;
                }
                if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    return true;
                }
                return false;
            }
        });
        this.content.addView(card, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        this.cards.add(card);
    }

    private void styleCard(LinearLayout card, boolean focused) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(this.pal.card);
        bg.setCornerRadius(Ui.dp(this, 11.0f));
        if (focused) {
            bg.setStroke(Math.max(1, Ui.dp(this, 1.5f)), this.pal.ring);
        }
        card.setBackground(bg);
    }

    void reveal(int i) {
        if (i < 0 || i >= this.cards.size() || this.scroll.getHeight() <= 0) {
            return;
        }
        int top = this.heads.get(i).getTop();
        int bot = this.cards.get(i).getBottom();
        int slack = Ui.dp(this, 4.0f);
        int to = this.scroll.revealY(top, bot, slack);
        if (to != this.scroll.endScrollY()) {
            this.scroll.scrollToY(to, true);
        }
    }
}
