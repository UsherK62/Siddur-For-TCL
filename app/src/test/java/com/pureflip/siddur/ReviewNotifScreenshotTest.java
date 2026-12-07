package com.pureflip.siddur;

import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.LooperMode;

/**
 * Review images of the reminder notifications. The cards are the real Android 11 notification templates
 * (collapsed and expanded) filled with what Reminders.build produces; the status bar and the shade
 * background around them are a MOCK drawn here, at the phone's 240x320, 160 dpi.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "w240dp-h320dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public class ReviewNotifScreenshotTest {
    private static final ZoneId NY = ZoneId.of("America/New_York");
    private Context ctx;
    private Prefs prefs;
    private File dir;

    @Before
    public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("siddur", 0).edit().clear().commit();
        prefs = new Prefs(ctx);
        prefs.setSetupDone();
        prefs.theme("forest");
        prefs.city("brooklyn");
        prefs.israel(false);
        dir = new File(System.getProperty("review.notif.dir", "/workspace/siddur/review-notif"));
        dir.mkdirs();
    }

    private ReminderDue due(String kind) {
        java.util.Set<String> none = Collections.emptySet();
        switch (kind) {
            case Reminders.KIND_SHEMA: {
                Luach l = new Luach(Cities.of("brooklyn"), false, ZonedDateTime.of(2026, 12, 6, 6, 0, 0, 0, NY));
                return ReminderPlans.shema(l, 15, l.now.toInstant(), NY, none);
            }
            case Reminders.KIND_MINCHA: {
                Luach l = new Luach(Cities.of("brooklyn"), false, ZonedDateTime.of(2026, 12, 6, 6, 0, 0, 0, NY));
                return ReminderPlans.mincha(l, 20, l.now.toInstant(), NY, none);
            }
            case Reminders.KIND_OMER: {
                Luach l = new Luach(Cities.of("brooklyn"), false, ZonedDateTime.of(2026, 4, 11, 16, 0, 0, 0, NY));
                return ReminderPlans.omer(l, l.now.toInstant(), NY, "", 0, none);
            }
            case Reminders.KIND_LEVANA: {
                Luach l = new Luach(Cities.of("brooklyn"), false, ZonedDateTime.of(2026, 1, 2, 12, 0, 0, 0, NY));
                Instant last = ReminderTimes.lastLevanaNight(l, "ashkenaz", l.now.toInstant(), NY);
                Luach at = new Luach(Cities.of("brooklyn"), false, last.minusSeconds(3600).atZone(NY));
                return ReminderPlans.levana(at, "ashkenaz", at.now.toInstant(), NY, 0, none);
            }
            default: {
                Luach l = new Luach(Cities.of("brooklyn"), false, ZonedDateTime.of(2026, 12, 6, 11, 20, 0, 0, NY));
                List<ReminderDue> d = ReminderPlans.yahrzeit(l, yahrzeit(), true, true, l.now.toInstant(), none);
                return Reminders.KIND_YAHRZEIT_EVE.equals(kind) ? d.get(0) : d.get(1);
            }
        }
    }

    private Yahrzeit yahrzeit() {
        Luach l = new Luach(Cities.of("brooklyn"), false, ZonedDateTime.of(2026, 12, 6, 11, 20, 0, 0, NY));
        com.kosherjava.zmanim.hebrewcalendar.JewishCalendar jc = l.hebrewOn(
                LocalDate.of(2026, 12, 7).atTime(12, 0).atZone(NY).toInstant());
        Yahrzeit y = Yahrzeit.create("משה", jc.getJewishDayOfMonth(), jc.getJewishMonth(), 5760);
        y.father = "יעקב";
        y.benBas = "בן";
        y.relation = "father";
        return y;
    }

    private RemoteViews views(Notification.Builder b, boolean big) throws Exception {
        Method m = Notification.Builder.class.getMethod(big ? "createBigContentView" : "createContentView");
        return (RemoteViews) m.invoke(b);
    }

    private Bitmap card(RemoteViews rv, int width) {
        FrameLayout parent = new FrameLayout(ctx);
        View v = rv.apply(ctx, parent);
        v.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        fixFloating(v);
        v.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(v.getMeasuredWidth(), v.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.WHITE);
        v.draw(new Canvas(b));
        return b;
    }

    /**
     * Robolectric quirks, test rendering only: the template's floating text view is measured one line
     * high (give it its real line count), and the system font has no Hebrew (the phone's does, so use
     * Liberation Sans as a stand-in).
     */
    private static void fixFloating(View v) {
        if (v instanceof android.widget.TextView && v.getVisibility() == View.VISIBLE) {
            android.widget.TextView t = (android.widget.TextView) v;
            boolean hebrew = t.getText().toString().matches("(?s).*[\\u0590-\\u05FF].*");
            if (hebrew || t.getText().toString().contains("\n")) {
                boolean bold = t.getTypeface() != null && t.getTypeface().isBold() || t.getId() == android.R.id.title;
                t.setSingleLine(false);
                t.setHorizontallyScrolling(false);
                if (t.getMaxLines() == 1 || t.getLayout() != null && t.getLayout().getWidth() > 100000) {
                    t.setMaxLines(1);
                } else {
                    t.setMaxLines(Integer.MAX_VALUE);
                }
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                File ff = new File("/usr/share/fonts/truetype/liberation/LiberationSans-" + (bold ? "Bold" : "Regular") + ".ttf");
                if (hebrew && ff.exists()) {
                    t.setTypeface(Typeface.createFromFile(ff));
                }
            }
            if ((t.getLineCount() > 1 || t.getText().toString().contains("\n")) && t.getMaxLines() > 1 && t.getLayoutParams() != null) {
                int lines = Math.max(t.getLineCount(), t.getText().toString().split("\n").length);
                t.setLines(lines);
                t.getLayoutParams().height = -2;
            }
        }
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                fixFloating(((ViewGroup) v).getChildAt(i));
            }
        }
    }

    private Bitmap sheet(List<Bitmap> cards, String clock, Notification first, String footer) {
        int w = 240;
        int h = 320;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF3A3F44);
        c.drawRect(0, 0, w, h, p);
        // MOCK status bar
        p.setColor(0xFF1B1E21);
        c.drawRect(0, 0, w, 24, p);
        Drawable icon = ctx.getResources().getDrawable(first.icon, null).mutate();
        icon.setBounds(4, 0, 28, 24);
        icon.setTint(Color.WHITE);
        icon.draw(c);
        p.setColor(Color.WHITE);
        p.setTextSize(12);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        c.drawText(clock, w - 36, 16, p);
        int y = 30;
        for (Bitmap card : cards) {
            if (y >= h) {
                break;
            }
            p.setColor(Color.WHITE);
            c.drawRoundRect(new RectF(6, y, w - 6, y + card.getHeight()), 4, 4, p);
            c.drawBitmap(card, 6, y, null);
            y += card.getHeight() + 4;
        }
        p.setColor(0xCC000000);
        c.drawRect(0, h - 21, w, h, p);
        p.setColor(0xFFFFD54F);
        p.setTextSize(8f);
        p.setTypeface(Typeface.DEFAULT);
        String[] parts = footer.split("\\|", 2);
        c.drawText(parts[0], 3, h - 11, p);
        c.drawText(parts.length > 1 ? parts[1] : "", 3, h - 2, p);
        return out;
    }

    private void save(Bitmap b, String name) throws Exception {
        File f = new File(dir, name + ".png");
        try (FileOutputStream out = new FileOutputStream(f)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        assertTrue(name, f.length() > 0);
    }

    private Notification.Builder make(String kind, String lang) {
        prefs.lang(lang);
        ReminderDue d = due(kind);
        Yahrzeit y = d.isYahrzeit() ? yahrzeit() : null;
        return Reminders.builder(ctx, d, new Prefs(ctx), y, d.fireMs);
    }

    private static final String MOCK = "|MOCK status bar + shade; cards = real Android 11 templates";

    @Test
    public void renderShade() throws Exception {
        String[] kinds = {Reminders.KIND_SHEMA, Reminders.KIND_MINCHA, Reminders.KIND_OMER, Reminders.KIND_LEVANA,
            Reminders.KIND_YAHRZEIT_EVE, Reminders.KIND_YAHRZEIT_DAY};
        for (String lang : new String[] {"en", "he"}) {
            List<Bitmap> small = new ArrayList<>();
            List<Bitmap> big = new ArrayList<>();
            Notification first = null;
            for (String k : kinds) {
                Notification.Builder n = make(k, lang);
                if (first == null) {
                    first = n.build();
                }
                small.add(card(views(n, false), 228));
                big.add(card(views(n, true), 228));
            }
            save(sheet(small.subList(0, 4), "9:41", first, "Collapsed (" + lang + ")" + MOCK), lang + "-1-collapsed-a");
            save(sheet(small.subList(4, 6), "9:41", first, "Collapsed (" + lang + "), yahrzeit" + MOCK), lang + "-1-collapsed-b");
            save(sheet(big.subList(0, 2), "9:41", first, "Expanded (" + lang + "): Krias Shema, Mincha" + MOCK), lang + "-2-expanded-a");
            save(sheet(big.subList(2, 4), "9:41", first, "Expanded (" + lang + "): Omer, Levana" + MOCK), lang + "-2-expanded-b");
            save(sheet(big.subList(4, 6), "9:41", first, "Expanded (" + lang + "): yahrzeit" + MOCK), lang + "-2-expanded-c");
        }
    }
}
