package com.pureflip.siddur;

/** When a saved reader place may be offered again. Pure logic, no Android. */
final class PlaceMemory {
    static final long WINDOW_MS = 30L * 60L * 1000L;

    private PlaceMemory() {}

    static boolean isDaily(String doc) {
        return "shacharis".equals(doc) || "mincha".equals(doc) || "maariv".equals(doc);
    }

    static int slotForDoc(String doc) {
        if ("shacharis".equals(doc)) {
            return 0;
        }
        if ("mincha".equals(doc)) {
            return 1;
        }
        if ("maariv".equals(doc)) {
            return 2;
        }
        return -1;
    }

    static boolean withinWindow(long savedAt, long now) {
        return savedAt > 0 && now >= savedAt && now - savedAt <= WINDOW_MS;
    }

    static boolean sameDay(String savedHe, String todayHe) {
        return savedHe != null && savedHe.length() > 0 && savedHe.equals(todayHe);
    }

    /** Daily tefillos are only offered if it is still that tefillah's slot (not yet the next zman). */
    static boolean stillSameSlot(String doc, int savedSlot, int currentSlot) {
        if (!isDaily(doc)) {
            return true;
        }
        return savedSlot == currentSlot;
    }

    static boolean canResume(String savedDoc, String openDoc, int para, String savedHe, String todayHe,
            long savedAt, long now, int savedSlot, int currentSlot) {
        if (savedDoc == null || openDoc == null || !savedDoc.equals(openDoc) || para < 0) {
            return false;
        }
        return withinWindow(savedAt, now) && sameDay(savedHe, todayHe)
                && stillSameSlot(openDoc, savedSlot, currentSlot);
    }
}
