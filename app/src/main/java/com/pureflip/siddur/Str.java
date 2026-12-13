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
        p("themesLightColors", "Light colors", "צבעים בהירים");
        p("themesDarkColors", "Dark colors", "צבעים כהים");
        p("menu", "Menu", "תפריט");
        p("ok", "OK", "אישור");
        p("back", "Back", "חזרה");
        p("pressAgainToExit", "Press again to exit", "לחץ שוב ליציאה");
        p("notSaid", "Not said today", "לא אומרים היום");
        p("sections", "Sections", "חלקי התפילה");
        p("addBookmark", "Add bookmark", "הוסף סימן");
        p("bookmarkAdded", "Bookmark added", "נוסף סימן");
        p("deleteBookmark", "Delete bookmark", "מחק סימן");
        p("noBookmarks", "No bookmarks yet", "אין סימנים עדיין");
        p("toStart", "Back to the start", "לתחילת התפילה");
        p("todayTehillim", "Today's Tehillim", "תהלים של היום");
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
        p("b_achrona", "Brachos achronos", "");
        p("b_sights", "Sights and sounds", "");
        p("b_derech", "Tefillas Haderech", "");
        p("b_hamita", "Shema al Hamitah", "");
        p("rememberPlace", "Remember my place", "זכור את המקום");
        p("continueHere", "Continue", "המשך");
        p("fromStart", "From the start", "מההתחלה");
        p("continueQ", "Continue?", "להמשיך?");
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
        p("notSet", "Not set", "לא נבחר");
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
        p("setTime", "Set time", "קבע זמן");
        p("help", "Help", "עזרה");
        p("help_settings", "These settings change how the siddur looks, which nusach it uses, your city for zmanim, and reminders.", "כאן משנים את מראה הסידור, את הנוסח, את העיר לזמנים, ואת התזכורות.");
        p("help_hideNotes", "Hides the small instructions and notes that appear in a smaller type in the tefillah.", "מסתיר את ההוראות וההערות שנכתבות באותיות קטנות בתוך התפילה.");
        p("help_rememberPlace", "If you leave in the middle of a tefillah, the siddur asks when you come back whether to continue from there or start over. It only asks if it is still the same tefillah, and not too long after.", "אם יוצאים באמצע התפילה, הסידור שואל כשחוזרים אם להמשיך משם או להתחיל מההתחלה. הוא שואל רק אם זו עדיין אותה תפילה, ולא עבר יותר מדי זמן.");
        p("help_israel", "Turn this on if you daven in Eretz Yisrael. It changes the luach, such as one day of Yom Tov instead of two, and when you say v'sein tal umatar.", "כשזה דלוק, הלוח הוא לפי ארץ ישראל: יום טוב של יום אחד, ומתי אומרים ותן טל ומטר.");
        p("help_city", "The city used to figure zmanim, such as neitz and shkiah, and the reminder times.", "העיר שבה מחשבים את הזמנים, כמו הנץ והשקיעה, ואת התזכורות.");
        p("help_homeCards", "Which tefillos show as cards on the home screen. At least one card has to stay on.", "אילו תפילות מופיעות ככרטיסים בדף הראשי. צריך להשאיר לפחות כרטיס אחד.");
        p("help_language", "The language of the menus and buttons.", "שפת התפריטים והכפתורים.");
        p("help_reminders", "Reminders for Krias Shema, Mincha, Sefiras HaOmer, Kiddush Levana and yahrzeits, at the zmanim for your city.", "תזכורות לקריאת שמע, מנחה, ספירת העומר, ברכת הלבנה ויארצייטן, לפי הזמנים של העיר.");
        p("help_remindShema", "A reminder before sof zman Krias Shema, according to the GRA. You can set how many minutes before.", "תזכורת לפני סוף זמן קריאת שמע, לפי הגר״א. אפשר לבחור כמה דקות לפני.");
        p("help_remindMincha", "A reminder before shkiah, so there is time for Mincha. You can set how many minutes before.", "תזכורת לפני השקיעה, שיהיה זמן למנחה. אפשר לבחור כמה דקות לפני.");
        p("help_remindOmer", "A reminder after tzeis (8.5 degrees) on nights when we count Sefiras HaOmer. You can set how many minutes after.", "תזכורת אחרי צאת הכוכבים (ח׳ וחצי מעלות) בלילות שסופרים ספירת העומר. אפשר לבחור כמה דקות אחרי.");
        p("help_remindLevana", "A reminder after tzeis on the last night of the Kiddush Levana window. You can set how many minutes after. (Not used in Nusach Ari.)", "תזכורת אחרי צאת הכוכבים בלילה האחרון של זמן ברכת הלבנה. אפשר לבחור כמה דקות אחרי. (לא בשימוש בנוסח ארי.)");
        p("help_yahrzeitEve", "A reminder at shkiah on the evening the yahrzeit begins.", "תזכורת בשקיעה בערב שהיארצייט מתחיל.");
        p("help_yahrzeitDay", "A reminder at alos on the morning of the yahrzeit.", "תזכורת בעלות השחר בבוקר היארצייט.");
        p("help_nusach", "The wording of the tefillos.", "נוסח התפילות.");
        p("help_home", "Today's tefillos and zmanim, for your city.", "התפילות והזמנים של היום, לפי העיר.");
        p("help_reader", "The weekday tefillah, with the day's additions according to the luach.", "תפילת ימי החול, עם ההוספות של היום לפי הלוח.");
        p("help_autoScroll", "4 slows the scroll, 6 speeds it up, and OK pauses or continues.", "4 מאיט את הגלילה, 6 מאיץ, ואישור עוצר או ממשיך.");
        p("help_resume", "The siddur remembered where you were in this tefillah. Continue from there, or start from the beginning.", "הסידור זכר את המקום בתפילה. אפשר להמשיך משם, או להתחיל מההתחלה.");
        p("help_tehillim", "Tehillim by day of the month, day of the week, or kapitel.", "תהלים לפי ימי החודש, ימי השבוע, או לפי פרק.");
        p("help_brachos", "Brachos and other short tefillos, outside of the three daily tefillos.", "ברכות ותפילות קצרות, מחוץ לשלוש התפילות.");
        p("help_bookmarks", "Places you saved while davening. Open one to continue from there.", "מקומות ששמרתם באמצע התפילה. אפשר לפתוח כדי להמשיך משם.");
        p("help_yahrzeits", "Yahrzeits you saved, by the Hebrew date, with a reminder on the day.", "יארצייטן ששמרתם, לפי התאריך העברי, עם תזכורת ביום.");
        p("help_yahrzeit", "A yahrzeit you saved, by the Hebrew date.", "יארצייט ששמרתם, לפי התאריך העברי.");
        p("help_yahrzeitEdit", "Name and the Hebrew date are needed. The other fields are optional.", "צריך שם ותאריך עברי. שאר הפרטים הם לפי הרצון.");
        p("help_about", "The app version, what it contains, and where the texts and fonts come from.", "גרסת האפליקציה, מה יש בה, ומאיפה הנוסחאות והגופנים.");
        p("yahrzeitEdit", "Yahrzeit", "יארצייט");
        p("home", "Siddur", "סידור");
        p("reader", "Tefillah", "תפילה");
        p("tehillim", "Tehillim", "תהלים");
        p("brachos", "Brachos", "ברכות");
        p("bookmarks", "Bookmarks", "סימנים");
        p("help_yearOptional", "If you don't know the year, leave it as Unknown. The yahrzeit still comes up every year.", "אם אין יודעים את השנה, משאירים על לא ידוע. היארצייט עולה בכל שנה.");
        p("help_sayKaddish", "A note for yourself that you say Kaddish for this niftar.", "הערה לעצמכם שאומרים קדיש על הנפטר.");
        p("fullHelp", "Full help", "עזרה מלאה");
        p("helpSec_nav", "Getting around", "איך עוברים");
        p("helpSec_home", "Home", "דף ראשי");
        p("helpSec_reader", "Davening", "התפילה");
        p("helpSec_place", "Remember my place", "זכור את המקום");
        p("helpSec_lists", "Tehillim and Brachos", "תהלים וברכות");
        p("helpSec_reminders", "Reminders", "תזכורות");
        p("helpSec_yahrzeits", "Yahrzeits", "יארצייטן");
        p("helpSec_settings", "Settings", "הגדרות");
        p("helpPage_nav", "Up and Down move from one item to the next. OK opens it, and Back goes back. In a tefillah, Left and Right jump between sections.", "למעלה ולמטה עוברים משורה לשורה. אישור פותח, וחזרה חוזר אחורה. בתפילה, שמאלה וימינה עוברים בין חלקי התפילה.");
        p("helpPage_home", "The Now card opens the tefillah for this time of day, by the zmanim of your city. Under it is the list of tefillos; which ones show is set in Home cards in Settings.", "כרטיס עכשיו פותח את התפילה של עכשיו, לפי הזמנים של העיר שלך. מתחתיו רשימת התפילות; בהגדרות, בכרטיסים, בוחרים מה יופיע.");
        p("helpPage_reader", "The menu has sections, a bookmark, font size, back to the start, and auto-scroll. While it is scrolling, 4 slows it, 6 speeds it up, and OK pauses or continues; Up or Down stops it.", "בתפריט יש חלקי התפילה, סימן, גודל אותיות, חזרה להתחלה, וגלילה. בזמן גלילה, 4 מאט, 6 מאיץ, ואישור עוצר או ממשיך; למעלה או למטה מפסיק את הגלילה.");
        p("helpPage_place", "If Remember my place is on, leaving in the middle of a tefillah lets the siddur ask when you come back whether to continue or start over. It only asks if it is still the same tefillah, and not too long after.", "אם «זכור את המקום» פועל, כשיוצאים באמצע תפילה הסידור שואל בחזרה אם להמשיך משם או להתחיל מההתחלה. הוא שואל רק אם זו עדיין אותה תפילה, ולא יותר מדי זמן אחרי.");
        p("helpPage_lists", "Tehillim can be opened by day of the month, day of the week, or kapitel. Brachos are short tefillos outside of the three daily tefillos.", "תהלים אפשר לפתוח לפי יום בחודש, לפי יום בשבוע, או לפי פרק. ברכות הן תפילות קצרות מחוץ לשלוש התפילות.");
        p("helpPage_reminders", "OK turns a reminder on or off. For Krias Shema, Mincha, Sefiras HaOmer and Kiddush Levana, the left key (Set time) picks how long before the zman; yahrzeit evening and morning have no Set time.", "אישור מדליק או מכבה תזכורת. לקריאת שמע, מנחה, ספירת העומר וברכת הלבנה, הכפתור משמאל (קבע זמן) בוחר כמה זמן לפני הזמן; ליארצייט בערב ובבוקר אין קבע זמן.");
        p("helpPage_yahrzeits", "When the list has items, the Menu adds, edits or deletes; when it is empty, Add is on the screen. Name and the Hebrew date are needed, and evening and morning reminders are in Reminders.", "כשיש פריטים, התפריט מוסיף, עורך או מוחק; כשהרשימה ריקה, הוספה היא על המסך. צריכים שם ותאריך עברי, ותזכורות לערב ולבוקר נמצאות בתזכורות.");
        p("helpPage_settings", "The left key, Help, explains the setting you are on.", "הכפתור משמאל, עזרה, מסביר את ההגדרה שעליה עומדים.");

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
                ? "סידור פיורפליפ. תפילות ימי החול, ברכת המזון, ברכות ותהלים, ללא אינטרנט.\n\nזוהי מהדורה דיגיטלית ואינה פסק הלכה. הנוסח עשוי להיות שונה מעט מהסידור המודפס שלכם."
                : "PureFlip Siddur. Weekday tefillos, Birkas Hamazon, brachos and Tehillim, fully offline.\n\nThis is a digital edition, not a posek. Wording may differ slightly from the printed siddur you use.";
    }
}
