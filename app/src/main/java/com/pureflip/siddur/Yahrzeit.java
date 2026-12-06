package com.pureflip.siddur;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One yahrzeit record. Year 0 means the year of passing is not recorded.
 * Old saves were {@code id \\t day \\t month \\t year \\t name}; extra fields after
 * that are optional so those lines still load.
 */
final class Yahrzeit {
    static final String[] REL_KEYS = {
        "father", "mother", "grandfather", "grandmother", "husband", "wife",
        "son", "daughter", "brother", "sister", "other"
    };

    final String id;
    String name;
    int day;
    int month;
    int year;
    String benBas;   // "בן", "בת", or ""
    String father;
    String relation; // one of REL_KEYS, or ""
    String place;
    String notes;
    boolean kaddish;

    Yahrzeit(String id, String name, int day, int month, int year) {
        this.id = id;
        this.name = name;
        this.day = day;
        this.month = month;
        this.year = year;
        this.benBas = "";
        this.father = "";
        this.relation = "";
        this.place = "";
        this.notes = "";
    }

    static Yahrzeit create(String name, int day, int month, int year) {
        return new Yahrzeit(UUID.randomUUID().toString(), name, day, month, year);
    }

    private static String clean(String s) {
        if (s == null) {
            return "";
        }
        return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }

    String enc() {
        return id + "\t" + day + "\t" + month + "\t" + year + "\t" + clean(name)
                + "\t" + clean(benBas) + "\t" + clean(father) + "\t" + clean(relation)
                + "\t" + clean(place) + "\t" + clean(notes) + "\t" + (kaddish ? "1" : "0");
    }

    static Yahrzeit dec(String line) {
        String[] p = line.split("\t", -1);
        if (p.length < 5) {
            return null;
        }
        try {
            Yahrzeit y = new Yahrzeit(p[0], p[4], Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
            if (p.length > 5) {
                y.benBas = p[5];
            }
            if (p.length > 6) {
                y.father = p[6];
            }
            if (p.length > 7) {
                y.relation = p[7];
            }
            if (p.length > 8) {
                y.place = p[8];
            }
            if (p.length > 9) {
                y.notes = p[9];
            }
            if (p.length > 10) {
                y.kaddish = "1".equals(p[10]) || "true".equalsIgnoreCase(p[10]);
            }
            return y;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Name with בן/בת and the father's name when a father's name is set. */
    String displayName() {
        String n = this.name == null ? "" : this.name.trim();
        String f = this.father == null ? "" : this.father.trim();
        if (f.isEmpty()) {
            return n;
        }
        String bb = this.benBas == null ? "" : this.benBas.trim();
        if (bb.isEmpty()) {
            bb = "בן";
        }
        return n + " " + bb + " " + f;
    }

    String notifyText() {
        return "יארצייט · " + displayName();
    }

    static String relLabel(String lang, String key) {
        if (key == null || key.isEmpty()) {
            return "";
        }
        return Str.get(lang, "rel_" + key);
    }

    static List<Yahrzeit> load(Prefs prefs) {
        List<Yahrzeit> out = new ArrayList<>();
        for (String line : prefs.yahrzeitsRaw().split("\n")) {
            if (line.isEmpty()) {
                continue;
            }
            Yahrzeit y = dec(line);
            if (y != null) {
                out.add(y);
            }
        }
        return out;
    }

    static void save(Prefs prefs, List<Yahrzeit> list) {
        StringBuilder sb = new StringBuilder();
        for (Yahrzeit y : list) {
            sb.append(y.enc()).append('\n');
        }
        prefs.yahrzeitsRaw(sb.toString());
    }

    static Yahrzeit find(List<Yahrzeit> list, String id) {
        if (id == null) {
            return null;
        }
        for (Yahrzeit y : list) {
            if (id.equals(y.id)) {
                return y;
            }
        }
        return null;
    }

    static void remove(Prefs prefs, String id) {
        List<Yahrzeit> keep = new ArrayList<>();
        for (Yahrzeit y : load(prefs)) {
            if (!y.id.equals(id)) {
                keep.add(y);
            }
        }
        save(prefs, keep);
    }
}
