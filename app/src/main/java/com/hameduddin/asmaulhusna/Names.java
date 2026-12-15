package com.hameduddin.asmaulhusna;

/**
 * The names in the list the user has chosen (Settings, Study, Which list).
 * A "position" is the place of a name in the active list. Position 0 is always Allah.
 * Each name also has a catalogue index (NamesData), which never changes between lists,
 * so progress, notes and content stay with the name when the list is switched.
 * The data and the lists are generated from tools/catalogue.py.
 */
public final class Names {
    private Names() {}

    /** The order most widely printed and recited: al-Tirmidhi's, Allah unnumbered, al-Ahad after al-Wahid. */
    public static final String DEFAULT_LIST = "common";
    private static int active = 0;

    /** Switches the active list. Unknown ids fall back to the default list. */
    public static void use(String id) {
        active = 0;
        for (int i = 0; i < NamesData.LIST_ID.length; i++) if (NamesData.LIST_ID[i].equals(id)) active = i;
    }

    public static int lists() { return NamesData.LIST_ID.length; }
    public static int activeList() { return active; }
    public static String listId() { return NamesData.LIST_ID[active]; }
    public static String listTitle(int l) { return L.ar ? NamesData.LIST_TITLE_AR[l] : NamesData.LIST_TITLE[l]; }
    public static String listShort(int l) { return NamesData.LIST_SHORT[l]; }
    public static String listSource(int l) { return L.ar ? NamesData.LIST_SOURCE_AR[l] : NamesData.LIST_SOURCE[l]; }
    /** Names counted in a list: Allah is counted in the narrations, not in the custom and combined lists. */
    public static int listTotal(int l) { return NamesData.LIST[l].length - (NamesData.LIST_ALLAH_NUMBERED[l] ? 0 : 1); }

    // ---- The active list ----
    public static int count() { return NamesData.LIST[active].length; }
    /** Number of counted names (99, 100 or 141). */
    public static int total() { return listTotal(active); }
    /** Whether Allah carries number 1 in this list. */
    public static boolean allahNumbered() { return NamesData.LIST_ALLAH_NUMBERED[active]; }
    /** First position that can be studied in sets: 0 when Allah is numbered, else 1. */
    public static int first() { return allahNumbered() ? 0 : 1; }

    public static int cat(int pos) { return NamesData.LIST[active][pos]; }
    public static String key(int pos) { return NamesData.KEY[cat(pos)]; }
    public static String arabic(int pos) { return NamesData.AR[cat(pos)]; }
    public static String translit(int pos) { return NamesData.TR[cat(pos)]; }
    public static String meaning(int pos) { return NamesData.EN[cat(pos)]; }
    /** The name as a label: the Arabic in Arabic mode, the transliteration in English. */
    public static String title(int pos) { return L.ar ? arabicPlain(pos) : translit(pos); }
    /** The Arabic without vowel marks, for short labels. */
    public static String arabicPlain(int pos) { return arabic(pos).replaceAll("[\u064B-\u0652\u0670]", ""); }
    /** "Tirmidhi, Ibn Majah": the narrations that list this name. */
    public static String listedIn(int pos) {
        String s = NamesData.LISTED_IN[cat(pos)];
        return L.ar ? s.replace("Tirmidhi", "الترمذي").replace("Ibn Majah", "ابن ماجه").replace("Ibn Hajar", "ابن حجر").replace("Mishkat Taiba", "مشكاة طيبة").replace(", ", "، ") : s;
    }

    /** Position of a catalogue name in the active list, or -1 when the list does not have it. */
    public static int posOfCat(int c) {
        int[] l = NamesData.LIST[active];
        for (int i = 0; i < l.length; i++) if (l[i] == c) return i;
        return -1;
    }

    public static int posOfKey(String key) {
        for (int c = 0; c < NamesData.KEY.length; c++) if (NamesData.KEY[c].equals(key)) return posOfCat(c);
        return -1;
    }

    public static int catOfKey(String key) {
        for (int c = 0; c < NamesData.KEY.length; c++) if (NamesData.KEY[c].equals(key)) return c;
        return -1;
    }

    /** Number shown on cards: blank for an unnumbered Allah. */
    public static String num(int pos) {
        if (allahNumbered()) return String.valueOf(pos + 1);
        return pos == 0 ? "" : String.valueOf(pos);
    }

    /** Short label for ranges and pickers. */
    public static String label(int pos) {
        if (allahNumbered()) return String.valueOf(pos + 1);
        return pos == 0 ? (L.ar ? "الله" : "Allah") : String.valueOf(pos);
    }

    /** Header line on a card or details page. */
    public static String position(int pos) {
        if (!allahNumbered() && pos == 0) return "The Greatest Name";
        return "Name " + num(pos) + " of " + total();
    }

    /** "Names 1–9", or "Allah, 1–8" when an unnumbered Allah starts the run. */
    public static String span(int firstPos, int lastPos) {
        if (firstPos == lastPos) return num(firstPos).isEmpty() ? "Allah" : num(firstPos);
        if (!allahNumbered() && firstPos == 0) return "Allah, " + (lastPos == 1 ? "1" : "1–" + lastPos);
        return num(firstPos) + "–" + num(lastPos);
    }
}
