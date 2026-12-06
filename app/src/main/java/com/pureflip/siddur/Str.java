package com.pureflip.siddur;

import java.util.HashMap;
import java.util.Map;

final class Str {
    static final String CREDITS = "Ashkenaz and Sefard weekday tefillos and Birkas Hamazon: The Metsudah Siddur, 1981 (Avrohom Davis), via Sefaria, CC BY.\nAshkenaz brachos: Daat Siddur Ashkenaz (daat.ac.il), Public Domain.\nSefard brachos: Torat Emet 357, Public Domain.\nSefard Kiddush Levana: Torat Emet 357, Public Domain, via Sefaria (the rest of Sefard Maariv stays Metsudah).\nEdot HaMizrach: Siddur Edot HaMizrach, Shaliehsaboo Edition, CC0, including Hallel and Birkat HaLevana from that edition.\nNusach Ari weekday text from Siddur Chabad, Hebrew Wikisource via Sefaria, CC BY-SA 4.0.\nNusach Ari Sefiras HaOmer from Siddur Torah Ohr, Schulzinger Bros. 1940, pages 373-375, transcribed on Hebrew Wikisource, CC BY-SA 4.0; the 1940 scan is Public Domain in the United States.\nAshkenaz Hallel: psalms and the closing bracha from The Metsudah Siddur, 1981, CC BY; the opening bracha from Daat Siddur Ashkenaz, Public Domain (the Metsudah opening-bracha node is not on Sefaria).\nSefard Hallel: Torat Emet 357, Public Domain (Sefaria has no Metsudah text for Siddur Sefard Hallel).\nTehillim: Tanach with Nikkud (tanach.us), Public Domain.\nZmanim and calendar: KosherJava Zmanim 3.0.0, LGPL 2.1.\nFonts: Frank Ruhl Libre, David Libre, IBM Plex Sans Hebrew, Inter and Heebo, SIL Open Font License 1.1. Vilna Sofer (soferbooks/sofer-fonts; letters from Culmus Drugulin CLM, nikud from Frank Sofer / Taamey D / Taamey Frank CLM), GNU GPL 2.0 with the font exception.";
    private static final Map<String, String[]> M = new HashMap<>();
    static final String[] WEEK_EN;
    static final String[] WEEK_HE;

    private Str() {
    }

    static {
        p("app", "Siddur", "סידור");
        p("settings", "Settings", "הגדרות");
        p("layout", "Layout", "צורה");
        p("whichLayout", "Which layout?", "איזו צורה?");
        p("theme", "Theme", "צבעים");
        p("whichTheme", "Which theme?", "אילו צבעים?");
        p("fontSize", "Font size", "גודל אותיות");
        p("fontSizeSub", "Tefillah text size", "גודל אותיות התפילה");
        p("tefillahFont", "Tefillah type", "כתב התפילה");
        p("whichFont", "Which type?", "איזה כתב?");
        p("f_frank", "Frank Ruhl", "פרנק ריהל");
        p("f_vilna", "Vilna", "ווילנא");
        p("f_david", "David", "דוד");
        p("homeCards", "Home cards", "כרטיסים במסך הבית");
        p("whichCards", "Which cards?", "אילו כרטיסים?");
        p("keepOneCard", "Keep at least one card", "צריך להשאיר לפחות כרטיס אחד");
        p("cardsAll", "All", "הכל");
        p("hideNotes", "Hide the small print", "הסתר את האותיות הקטנות");
        p("useLocation", "Use my location", "קבע לפי המקום שלי");
        p("lookingPlace", "Looking for your place…", "מחפש את המקום…");
        p("noPlace", "Couldn't find your place", "לא נמצא המקום");
        p("placeDenied", "Location wasn't allowed", "לא ניתן לגשת למקום");
        p("nusach", "Nusach", "נוסח");
        p("whichNusach", "Which nusach?", "איזה נוסח?");
        p("city", "City", "עיר");
        p("israel", "In Israel", "בארץ ישראל");
        p("language", "Language", "שפה");
        p("about", "About", "אודות");
        p("on", "On", "כן");
        p("off", "Off", "לא");
        p("small", "Small", "קטן");
        p("medium", "Medium", "בינוני");
        p("large", "Large", "גדול");
        p("l_carousel", "Carousel", "אחד בכל פעם");
        p("l_split", "Split", "שני צדדים");
        p("l_toc", "Table of contents", "תוכן העניינים");
        p("l_list", "List", "שורות");
        p("t_forest", "Green", "ירוק");
        p("t_cream", "Cream", "שמנת");
        p("t_amber", "Black and gold", "שחור וזהב");
        p("t_ar_light", "White", "לבן");
        p("t_ar_dark", "Black", "שחור");
        p("t_teal", "Dark green", "ירוק כהה");
        p("t_sky", "Sky blue", "תכלת");
        p("t_coffee", "Brown", "חום");
        p("t_lavender", "Purple", "סגול");
        p("t_peach", "Peach", "אפרסק");
        p("themesLight", "Light", "בהיר");
        p("themesDark", "Dark", "כהה");
        p("menu", "Menu", "אפשרויות");
        p("ok", "OK", "OK");
        p("back", "Back", "חזרה");
        p("pressAgainToExit", "Press again to exit", "לחץ שוב ליציאה");
        p("notSaid", "Not said today", "לא אומרים היום");
        p("sections", "Sections", "חלקי התפילה");
        p("addBookmark", "Add bookmark", "הוסף סימניה");
        p("bookmarkAdded", "Bookmark added", "נוספה סימניה");
        p("deleteBookmark", "Delete bookmark", "מחק סימניה");
        p("noBookmarks", "No bookmarks yet", "אין סימניות עדיין");
        p("toStart", "Back to the start", "לתחילת התפילה");
        p("todayTehillim", "Today's Tehillim", "תהילים של היום");
        p("byMonth", "By day of month", "לפי ימי החודש");
        p("byWeek", "By day of week", "לפי ימי השבוע");
        p("byPerek", "By kapitel", "לפי פרק");
        p("day", "Day", "יום");
        p("kapitel", "Kapitel", "פרק");
        p("delete", "Delete", "מחק");
        p("cancel", "Cancel", "ביטול");
        p("version", "Version", "גרסה");
        p("b_netilas", "Netilas Yadayim", "");
        p("b_food", "Brachos on food", "");
        p("b_achrona", "After-brachos", "");
        p("b_sights", "Sights and sounds", "");
        p("b_derech", "Tefillas Haderech", "");
        p("b_hamita", "Shema al Hamitah", "");
        p("rememberPlace", "Remember my place", "זכור את המקום");
        p("continueHere", "Continue", "המשך");
        p("fromStart", "From the start", "מההתחלה");
        p("reminders", "Reminders", "תזכורות");
        p("remindShema", "Krias Shema", "קריאת שמע");
        p("remindMincha", "Mincha", "מנחה");
        p("remindOmer", "Sefiras HaOmer", "ספירת העומר");
        p("remindLevana", "Kiddush Levana", "ברכת הלבנה");
        p("yahrzeit", "Yahrzeit", "יארצייט");
        p("yahrzeits", "Yahrzeits", "יארצייטן");
        p("add", "Add", "הוסף");
        p("name", "Name", "שם");
        p("month", "Month", "חודש");
        p("year", "Year", "שנה");
        p("yearOptional", "Year (optional)", "שנה (אם יודעים)");
        p("unknownYear", "Unknown", "לא ידוע");
        p("save", "Save", "שמור");
        p("autoScroll", "Auto-scroll", "גלילה");
        p("edit", "Edit", "ערוך");
        p("benBas", "Ben / bas", "בן/בת");
        p("fatherName", "Father's name", "שם האב");
        p("relation", "Relation", "קרבה");
        p("burialPlace", "Beis olam", "מקום מנוחה");
        p("notes", "Notes", "הערות");
        p("sayKaddish", "I say Kaddish", "אומר קדיש");
        p("yahrzeitEve", "Yahrzeit evening", "יארצייט בערב");
        p("yahrzeitDay", "Yahrzeit morning", "יארצייט בבוקר");
        p("rel_father", "Father", "אב");
        p("rel_mother", "Mother", "אם");
        p("rel_grandfather", "Grandfather", "זיידע");
        p("rel_grandmother", "Grandmother", "באבע");
        p("rel_husband", "Husband", "בעל");
        p("rel_wife", "Wife", "אשה");
        p("rel_son", "Son", "בן");
        p("rel_daughter", "Daughter", "בת");
        p("rel_brother", "Brother", "אח");
        p("rel_sister", "Sister", "אחות");
        p("rel_other", "Other", "אחר");

        WEEK_EN = new String[]{"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Shabbos"};
        WEEK_HE = new String[]{"יום ראשון", "יום שני", "יום שלישי", "יום רביעי", "יום חמישי", "יום שישי", "שבת"};
    }

    /** key, English, Hebrew (an empty Hebrew falls back to English). */
    private static void p(String key, String en, String he) {
        M.put(key, new String[]{en, he});
    }

    /** 0 = English, 1 = Hebrew. (Yiddish was dropped as a UI language; Prefs migrates "yi" to "he".) */
    static int idx(String str) {
        return "he".equals(str) ? 1 : 0;
    }

    static String get(String str, String str2) {
        String[] strArr = M.get(str2);
        if (strArr == null) {
            return str2;
        }
        String str3 = strArr[idx(str)];
        return str3.isEmpty() ? strArr[0] : str3;
    }

    static boolean rtl(String str) {
        return !"en".equals(str);
    }

    static String week(String str, int i) {
        int idx = idx(str);
        return (idx == 1 ? WEEK_HE : WEEK_EN)[i];
    }

    static String aboutBody(String str) {
        return idx(str) == 1
                ? "סידור פיורפליפ. תפילות ימי החול, ברכת המזון, ברכות ותהילים, ללא אינטרנט.\n\nזוהי מהדורה דיגיטלית ואינה פסק הלכה. הנוסח עשוי להיות שונה מעט מהסידור המודפס שלכם."
                : "PureFlip Siddur. Weekday tefillos, Birkas Hamazon, brachos and Tehillim, fully offline.\n\nThis is a digital edition, not a posek. Wording may differ slightly from the printed siddur you use.";
    }
}
