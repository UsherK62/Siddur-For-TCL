package com.pureflip.siddur;

import com.kosherjava.zmanim.ComprehensiveZmanimCalendar;
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter;
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar;
import com.kosherjava.zmanim.hebrewcalendar.JewishDate;
import com.kosherjava.zmanim.hebrewcalendar.TefilaRules;
import com.kosherjava.zmanim.util.GeoLocation;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

final class Luach {
    static final int MAARIV = 2;
    static final int MINCHA = 1;
    static final int SHACHARIS = 0;
    final Cities.City city;
    final boolean israel;
    final ZonedDateTime now;
    /** Tests only: when set, {@link #current} uses this instant (converted to the city's zone). */
    static ZonedDateTime clockOverride;

    Luach(Cities.City city, boolean z, ZonedDateTime zonedDateTime) {
        this.city = city;
        this.israel = z;
        this.now = zonedDateTime;
    }

    static Luach current(Prefs prefs) {
        ZoneId systemDefault;
        Cities.City of = Cities.of(prefs.city());
        try {
            systemDefault = ZoneId.of(of.tz);
        } catch (Exception unused) {
            systemDefault = ZoneId.systemDefault();
        }
        ZonedDateTime now = clockOverride != null ? clockOverride.withZoneSameInstant(systemDefault)
                : ZonedDateTime.now(systemDefault);
        return new Luach(of, prefs.israel(), now);
    }

    private ComprehensiveZmanimCalendar zc(LocalDate localDate) {
        ComprehensiveZmanimCalendar comprehensiveZmanimCalendar = new ComprehensiveZmanimCalendar(new GeoLocation(this.city.en, this.city.lat, this.city.lon, this.city.elev, ZoneId.of(this.city.tz)));
        comprehensiveZmanimCalendar.setLocalDate(localDate);
        return comprehensiveZmanimCalendar;
    }

    private static boolean before(ZonedDateTime zonedDateTime, Instant instant) {
        return instant != null && zonedDateTime.toInstant().isBefore(instant);
    }

    /**
     * Home "Now" card: Shacharis / Mincha / Maariv as before, then Shema al Hamitah at night.
     * Night starts at the later of 30 minutes after tzeis (8.5°) and 9:00 PM local, and runs until
     * alos (72 minutes). If zmanim are missing, 9:00 PM to 4:00 AM local.
     * Returns an index into {@link Names#HOME_ID}.
     */
    int nowTefillah() {
        int slot = dailySlot();
        if (slot == MAARIV && isBedtime()) {
            return Names.SHEMA;
        }
        return slot;
    }

    /** 0 Shacharis, 1 Mincha, 2 Maariv — the three daily tefillos, ignoring bedtime Shema. */
    int dailySlot() {
        ComprehensiveZmanimCalendar zc = zc(this.now.toLocalDate());
        Instant alos72Minutes = zc.getAlos72Minutes();
        Instant chatzosHayom = zc.getChatzosHayom();
        Instant sunset = zc.getSunset();
        if (alos72Minutes != null && chatzosHayom != null && sunset != null) {
            if (before(this.now, alos72Minutes)) {
                return 2;
            }
            if (before(this.now, chatzosHayom)) {
                return 0;
            }
            return before(this.now, sunset) ? 1 : 2;
        }
        int hour = this.now.getHour();
        if (hour < 4 || hour >= 12) {
            return hour < 18 ? 1 : 2;
        }
        return 0;
    }

    /** True from the later of (tzeis + 30 minutes) and 9:00 PM, until alos. */
    boolean isBedtime() {
        java.time.LocalDate day = this.now.toLocalDate();
        Instant nowInst = this.now.toInstant();
        Instant alosToday = zc(day).getAlos72Minutes();
        if (alosToday != null && nowInst.isBefore(alosToday)) {
            Instant startY = bedtimeStart(day.minusDays(1));
            return startY == null || !nowInst.isBefore(startY);
        }
        Instant start = bedtimeStart(day);
        return start != null && !nowInst.isBefore(start);
    }

    private Instant bedtimeStart(java.time.LocalDate day) {
        ComprehensiveZmanimCalendar z = zc(day);
        Instant tzeis = z.getTzaisGeonim8Point5Degrees();
        Instant fromZman = null;
        if (tzeis != null) {
            fromZman = tzeis.plusSeconds(30 * 60);
        } else {
            Instant sunset = z.getSunset();
            if (sunset != null) {
                fromZman = sunset.plusSeconds(90 * 60);
            }
        }
        Instant nine = day.atTime(21, 0).atZone(this.now.getZone()).toInstant();
        if (fromZman == null) {
            return nine;
        }
        return fromZman.isAfter(nine) ? fromZman : nine;
    }

    JewishCalendar hebrewToday() {
        LocalDate localDate = this.now.toLocalDate();
        Instant tzaisGeonim8Point5Degrees = zc(localDate).getTzaisGeonim8Point5Degrees();
        if (tzaisGeonim8Point5Degrees != null && !before(this.now, tzaisGeonim8Point5Degrees)) {
            localDate = localDate.plusDays(1L);
        }
        return jc(localDate);
    }

    JewishCalendar jc(LocalDate localDate) {
        JewishCalendar jewishCalendar = new JewishCalendar(localDate);
        jewishCalendar.setInIsrael(this.israel);
        return jewishCalendar;
    }

    JewishCalendar dayFor(int i) {
        LocalDate localDate = this.now.toLocalDate();
        if (i == 2 && this.now.getHour() >= 12) {
            localDate = localDate.plusDays(1L);
        }
        if (i == -1) {
            return hebrewToday();
        }
        return jc(localDate);
    }

    String hebrewDate() {
        HebrewDateFormatter hebrewDateFormatter = new HebrewDateFormatter();
        hebrewDateFormatter.setHebrewFormat(true);
        hebrewDateFormatter.setUseGershGershayim(true);
        return hebrewDateFormatter.format(hebrewToday());
    }

    int hebrewDayOfMonth() {
        return hebrewToday().getJewishDayOfMonth();
    }

    int hebrewDow() {
        return hebrewToday().getDayOfWeek() - 1;
    }

    Set<String> active(String str) {
        return active(str, null);
    }

    Set<String> active(String str, String nusach) {
        int i = "shacharis".equals(str) ? 0 : "mincha".equals(str) ? 1 : "maariv".equals(str) ? 2 : -1;
        JewishCalendar dayFor = dayFor(i);
        TefilaRules tefilaRules = new TefilaRules();
        HashSet<String> hashSet = new HashSet<>();
        hashSet.add(tefilaRules.isMashivHaruachRecited(dayFor) ? "winter" : "summer");
        hashSet.add(tefilaRules.isVeseinTalUmatarRecited(dayFor) ? "talumatar" : "barcha");
        if (dayFor.isRoshChodesh()) {
            hashSet.add("rc");
        }
        if (dayFor.isCholHamoed()) {
            hashSet.add("ch");
        }
        if (dayFor.isPesach() || dayFor.isCholHamoedPesach()) {
            hashSet.add("pes");
        }
        if (dayFor.isSuccos() || dayFor.isCholHamoedSuccos()) {
            hashSet.add("suk");
        }
        if (dayFor.isShavuos()) {
            hashSet.add("shav");
        }
        if (dayFor.isShminiAtzeres() || dayFor.isSimchasTorah()) {
            hashSet.add("sa");
        }
        if (dayFor.isRoshHashana()) {
            hashSet.add("rh");
        }
        if (dayFor.isYomTovAssurBemelacha()) {
            hashSet.add("yt");
        }
        if (dayFor.isChanukah()) {
            hashSet.add("chan");
        }
        if (dayFor.isPurim()) {
            hashSet.add("pur");
        }
        if (dayFor.isAseresYemeiTeshuva()) {
            hashSet.add("ayt");
        }
        if ((dayFor.isTaanis() && !dayFor.isTishaBav()) || (dayFor.isTishaBav() && i == 1)) {
            hashSet.add("fast");
        }
        if (dayFor.isTishaBav()) {
            hashSet.add("9av");
        }
        int dayOfWeek = dayFor.getDayOfWeek();
        if (dayOfWeek == 7) {
            hashSet.add("shab");
        }
        if (dayOfWeek >= 1 && dayOfWeek <= 6) {
            hashSet.add("dow" + dayOfWeek);
        }
        boolean isTachanunRecitedMincha = i == 1 ? tefilaRules.isTachanunRecitedMincha(dayFor) : tefilaRules.isTachanunRecitedShacharis(dayFor);
        hashSet.add(isTachanunRecitedMincha ? "tach" : "notach");
        if (isTachanunRecitedMincha && (dayOfWeek == 2 || dayOfWeek == 5)) {
            hashSet.add("monthu");
        }
        if (dayOfWeek == 2 || dayOfWeek == 5 || dayFor.isRoshChodesh() || dayFor.isCholHamoed() || dayFor.isChanukah() || dayFor.isPurim() || dayFor.isTaanis()) {
            hashSet.add("torah");
        }
        if (dayFor.getDayOfOmer() > 0) {
            hashSet.add("omer");
            hashSet.add("omer" + dayFor.getDayOfOmer());
        }
        if (i == 2 && dayOfWeek == 1) {
            hashSet.add("motsh");
        }
        if (tefilaRules.isMizmorLesodaRecited(dayFor)) {
            hashSet.add("letoda");
        }
        int jewishMonth = dayFor.getJewishMonth();
        int jewishDayOfMonth = dayFor.getJewishDayOfMonth();
        if (jewishMonth == 6 || (jewishMonth == 7 && jewishDayOfMonth <= 21)) {
            hashSet.add("ledavid");
        }
        if (isLavanaDue(nusach)) {
            hashSet.add("levana");
        }
        addHallelTags(hashSet, dayFor, nusach);
        return hashSet;
    }

    /** True when hebrewToday() (rolls at tzeis) is inside the monthly Kiddush Levana window, at any hour. */
    boolean isLavanaDue() {
        return isLavanaDue(null);
    }

    boolean isLavanaDue(String nusach) {
        JewishCalendar day = hebrewToday();
        if (levanaRestricted(day)) {
            return false;
        }
        boolean late7 = "ari".equals(nusach) || "sefard".equals(nusach);
        java.time.Instant start = late7 ? day.getTchilasZmanKidushLevana7Days() : day.getTchilasZmanKidushLevana3Days();
        java.time.Instant end = day.getSofZmanKidushLevanaBetweenMoldos();
        java.time.Instant nowInst = this.now.toInstant();
        return start != null && end != null && !nowInst.isBefore(start) && nowInst.isBefore(end);
    }

    /** Nine Days until after Tisha B'Av (including a nidche fast), and Tishrei until after Yom Kippur. */
    static boolean levanaRestricted(JewishCalendar day) {
        if (day.getJewishMonth() == JewishDate.AV && (day.getJewishDayOfMonth() <= 9 || day.isTishaBav())) {
            return true;
        }
        return day.getJewishMonth() == JewishDate.TISHREI && day.getJewishDayOfMonth() <= 10;
    }

    boolean isOmerDue() {
        return dayFor(MAARIV).getDayOfOmer() > 0;
    }

    int omerDay() {
        return Math.max(0, dayFor(MAARIV).getDayOfOmer());
    }

    /** For Home to rebuild when the Hebrew day or due cards change. */
    String seasonSignature(String nusach) {
        JewishCalendar d = hebrewToday();
        return d.getJewishYear() + "/" + d.getJewishMonth() + "/" + d.getJewishDayOfMonth()
                + "|o" + (isOmerDue() ? omerDay() : 0)
                + "|l" + (isLavanaDue(nusach) ? 1 : 0);
    }

    /**
     * Hallel is in Shacharis on Hallel days (time of day does not matter).
     * Whole vs half follows each nusach's own siddur, not a general rule.
     * Edot marks skipped pesukim but does not list which days are whole, so we do not add hallelw.
     */
    private static void addHallelTags(Set<String> tags, JewishCalendar day, String nusach) {
        if (!isHallelDay(day)) {
            return;
        }
        if (nusach != null && !Names.hasHallel(nusach)) {
            return;
        }
        tags.add("hallel");
        boolean whole = ("ashkenaz".equals(nusach) && isAshkenazWholeHallel(day))
                || ("sefard".equals(nusach) && isSefardWholeHallel(day));
        if (whole) {
            tags.add("hallelw");
        } else if ("ashkenaz".equals(nusach) || "sefard".equals(nusach)) {
            tags.add("hallelh");
        }
    }

    static boolean isHallelDay(JewishCalendar day) {
        return day.isRoshChodesh() || day.isChanukah()
                || day.isPesach() || day.isCholHamoedPesach()
                || day.isSuccos() || day.isCholHamoedSuccos()
                || day.isShavuos() || day.isShminiAtzeres() || day.isSimchasTorah();
    }

    /** Metsudah: skip 115/116 first halves on Rosh Chodesh and Chol Hamoed Pesach only. */
    static boolean isAshkenazWholeHallel(JewishCalendar day) {
        if (day.isRoshChodesh() && !day.isChanukah()) {
            return false;
        }
        return !day.isCholHamoedPesach();
    }

    /**
     * Torat Emet 357: whole on first days of Pesach, Shavuos, all of Succos including Shmini Atzeres, and Chanukah.
     * Half on Rosh Chodesh, Chol Hamoed Pesach, and the last two days of Pesach.
     */
    static boolean isSefardWholeHallel(JewishCalendar day) {
        if (day.isRoshChodesh() && !day.isChanukah()) {
            return false;
        }
        if (day.isCholHamoedPesach()) {
            return false;
        }
        if (isLastDaysOfPesach(day)) {
            return false;
        }
        return isHallelDay(day);
    }

    /** Last two days of Pesach (21–22 Nissan in chu"l; 21 in Eretz Yisrael). */
    static boolean isLastDaysOfPesach(JewishCalendar day) {
        if (day.getJewishMonth() != JewishDate.NISSAN) {
            return false;
        }
        int d = day.getJewishDayOfMonth();
        if (day.getInIsrael()) {
            return d == 21 && day.isPesach() && day.isYomTovAssurBemelacha();
        }
        return (d == 21 || d == 22) && day.isPesach() && day.isYomTovAssurBemelacha();
    }

    String insertions(int i) {
        return insertions(i, null);
    }

    String insertions(int i, String nusach) {
        if (!Names.isDailyTefillah(i)) {
            return "";
        }
        Set<String> active = active(i == 0 ? "shacharis" : i == 1 ? "mincha" : "maariv", nusach);
        JewishCalendar dayFor = dayFor(i);
        ArrayList arrayList = new ArrayList<>();
        arrayList.add(active.contains("winter") ? "משיב הרוח" : "מוריד הטל");
        if (active.contains("talumatar")) {
            arrayList.add("טל ומטר");
        }
        if (active.contains("rc") || active.contains("ch")) {
            arrayList.add("יעלה ויבא");
        }
        if (active.contains("chan") || active.contains("pur")) {
            arrayList.add("על הנסים");
        }
        if (active.contains("ayt")) {
            arrayList.add("עשרת ימי תשובה");
        }
        if (active.contains("fast")) {
            arrayList.add("עננו");
        }
        if (i != 2) {
            arrayList.add(active.contains("tach") ? "תחנון" : "אין תחנון");
        }
        if (i == 2 && dayFor.getDayOfOmer() > 0) {
            arrayList.add("ספירת העומר " + Ui.gem(dayFor.getDayOfOmer()));
        }
        if (i == 0 && active.contains("hallel")) {
            if ("edot".equals(nusach)) {
                arrayList.add("הלל");
            } else if (active.contains("hallelw")) {
                arrayList.add("הלל שלם");
            } else {
                arrayList.add("חצי הלל");
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int i2 = 0; i2 < arrayList.size(); i2++) {
            if (i2 > 0) {
                sb.append(" · ");
            }
            sb.append((String) arrayList.get(i2));
        }
        return sb.toString();
    }

    ComprehensiveZmanimCalendar zmanimFor(LocalDate localDate) {
        return zc(localDate);
    }

    /** Hebrew date at {@code when}, rolling at tzeis (8.5°), same rule as {@link #hebrewToday()}. */
    JewishCalendar hebrewOn(Instant when) {
        ZoneId zone = this.now.getZone();
        LocalDate localDate = when.atZone(zone).toLocalDate();
        Instant tzais = zc(localDate).getTzaisGeonim8Point5Degrees();
        if (tzais != null && !when.isBefore(tzais)) {
            localDate = localDate.plusDays(1L);
        }
        return jc(localDate);
    }

    boolean isLavanaAt(Instant when, String nusach) {
        JewishCalendar day = hebrewOn(when);
        if (levanaRestricted(day)) {
            return false;
        }
        boolean late7 = "ari".equals(nusach) || "sefard".equals(nusach);
        Instant start = late7 ? day.getTchilasZmanKidushLevana7Days() : day.getTchilasZmanKidushLevana3Days();
        Instant end = day.getSofZmanKidushLevanaBetweenMoldos();
        return start != null && end != null && !when.isBefore(start) && when.isBefore(end);
    }
}
