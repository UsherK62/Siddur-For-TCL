package com.pureflip.siddur;

import android.view.View;
import android.view.ViewParent;

/**
 * Short help for a focused Settings / Reminders row. Missing keys fall back to the
 * screen's help; items that are clear from their label have no entry of their own.
 */
final class Help {
    private Help() {
    }

    /** Soft-key label. */
    /** Sections on the full Help page, in order. */
    static final String[] PAGE_SECS = {
            "nav", "home", "reader", "place", "lists", "reminders", "yahrzeits", "settings"
    };

    static String label(String lang) {
        return Str.get(lang, "help");
    }

    static String pageHead(String lang, String id) {
        return Str.get(lang, "helpSec_" + id);
    }

    static String pageBody(String lang, String id) {
        return Str.get(lang, "helpPage_" + id);
    }

    /**
     * Body text for {@code itemKey} (a {@link SetRow#key}), or {@code null} if that
     * item has no help of its own.
     */
    static String canon(String itemKey) {
        if ("year".equals(itemKey)) {
            return "yearOptional";
        }
        return itemKey;
    }

    static String item(String lang, String itemKey) {
        itemKey = canon(itemKey);
        if (itemKey == null || itemKey.isEmpty()) {
            return null;
        }
        String key = "help_" + itemKey;
        String s = Str.get(lang, key);
        return key.equals(s) ? null : s;
    }

    static String screen(String lang, String screenKey) {
        return item(lang, screenKey);
    }

    /** Title shown above the body: the item's own label, or the screen name. */
    static String title(String lang, String itemKey, String screenKey) {
        if (item(lang, itemKey) != null) {
            String t = Str.get(lang, canon(itemKey));
            if (t != null && !canon(itemKey).equals(t)) {
                return t;
            }
        }
        if (screenKey != null) {
            String t = Str.get(lang, screenKey);
            if (t != null && !screenKey.equals(t)) {
                return t;
            }
        }
        return label(lang);
    }

    static String body(String lang, String itemKey, String screenKey) {
        String s = item(lang, itemKey);
        return s != null ? s : screen(lang, screenKey);
    }

    /** Walks up from the focused view to the enclosing {@link SetRow}. */
    static String rowKey(View focused) {
        View v = focused;
        while (v != null) {
            if (v instanceof SetRow) {
                return ((SetRow) v).key;
            }
            ViewParent p = v.getParent();
            v = p instanceof View ? (View) p : null;
        }
        return null;
    }
}
