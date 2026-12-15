package com.hameduddin.asmaulhusna;

import android.content.Context;
import android.content.SharedPreferences;

/** All saved settings and positions, in one place. Name indexes are positions in the active list (see Names). */
public final class Prefs {
    public static final int ROTATE_OFF = 0;
    public static final int ROTATE_DAILY = 1;
    public static final int ROTATE_WEEKLY = 2;

    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("asma_prefs", Context.MODE_PRIVATE);
        migrate();
        // The common recitation became the default in 2.9. Anyone already using the app keeps the list they
        // had (al-Tirmidhi's, the old default), so their numbers and sets do not shift under them.
        if (!sp.contains("names_list") && sp.getBoolean("intro_seen", false)) {
            sp.edit().putString("names_list", "tirmidhi").apply();
        }
        L.ar = arabic();
        Names.use(sp.getString("names_list", Names.DEFAULT_LIST));
    }

    // ---- Which list of names ----
    public String namesList() { return sp.getString("names_list", Names.DEFAULT_LIST); }

    /** Switches the list. Positions are reset; progress and notes stay with each name. */
    public void setNamesList(String id) {
        Names.use(id);
        SharedPreferences.Editor e = sp.edit().putString("names_list", Names.listId())
                .remove("range_from").remove("range_to").putInt("card_set_start", 0).putInt("card_in_set", 0)
                .putInt("grid_start", 0);
        for (String k : sp.getAll().keySet()) if (k.startsWith("w_start_")) e.remove(k);
        e.apply();
    }

    /**
     * Version 1.4 and earlier kept one list (Allah, then al-Tirmidhi's order with al-Ahad) and stored
     * progress and notes by its position. Those positions are the first 100 names of the combined list.
     */
    private void migrate() {
        if (sp.getBoolean("keys_v2", false)) return;
        int[] old = NamesData.LIST[NamesData.LIST.length - 1]; // combined list starts with the old order
        SharedPreferences.Editor e = sp.edit();
        String m = sp.getString("mastery", "");
        if (!m.isEmpty()) {
            char[] full = new char[NamesData.KEY.length];
            java.util.Arrays.fill(full, '0');
            for (int i = 0; i < m.length() && i < 100; i++) full[old[i]] = m.charAt(i);
            e.putString("mastery_v2", new String(full)).remove("mastery");
        }
        for (int i = 0; i < 100; i++) {
            String n = sp.getString("note_" + i, null);
            if (n != null) e.putString("note_" + NamesData.KEY[old[i]], n).remove("note_" + i);
        }
        e.remove("range_from").remove("range_to").putInt("card_set_start", 0).putInt("grid_start", 0);
        for (String k : sp.getAll().keySet()) if (k.startsWith("w_start_") || k.startsWith("dhikr_")) e.remove(k);
        e.putBoolean("keys_v2", true).apply();
    }

    // ---- Study range: the names covered so far. Widgets and flashcards cycle within it. ----
    /** Positions in the active list. An unnumbered Allah (position 0) is shown on its own, outside the range. */
    public int rangeFrom() { return clamp(sp.getInt("range_from", Names.first())); }
    public int rangeTo() { return Math.max(rangeFrom(), clamp(sp.getInt("range_to", Names.count() - 1))); }
    public int rangeLen() { return rangeTo() - rangeFrom() + 1; }

    public void setRange(int from, int to) {
        from = clamp(from);
        to = clamp(to);
        if (to < from) { int t = from; from = to; to = t; }
        sp.edit().putInt("range_from", from).putInt("range_to", to).apply();
    }

    /** Maps a position within the study range (wrapping around) to a name index. */
    public int nameAt(int offset) {
        return SetMath.nameAt(rangeFrom(), rangeLen(), offset);
    }

    // ---- Widget behaviour ----
    public int rotation() { return sp.getInt("rotation", ROTATE_DAILY); }
    public void setRotation(int r) { sp.edit().putInt("rotation", r).apply(); }

    public boolean hideByDefault() { return sp.getBoolean("hide_default", false); }
    public void setHideByDefault(boolean b) { sp.edit().putBoolean("hide_default", b).apply(); }

    /** A new widget starts at the set currently open in the app's flashcards. */
    public int widgetStart(int id) { return sp.getInt("w_start_" + id, cardSetStart()); }

    /** The widget's set start, snapped to a whole set of n (older versions allowed any position). */
    public int widgetSetStart(int id, int n) { return SetMath.setStart(SetMath.wrap(widgetStart(id), rangeLen()), n, rangeLen()); }
    public void setWidgetStart(int id, int v) { sp.edit().putInt("w_start_" + id, v).apply(); }

    public boolean widgetHidden(int id) { return sp.getBoolean("w_hide_" + id, hideByDefault()); }
    public void setWidgetHidden(int id, boolean b) { sp.edit().putBoolean("w_hide_" + id, b).apply(); }

    public long widgetPeriod(int id) { return sp.getLong("w_period_" + id, -1L); }
    public void setWidgetPeriod(int id, long p) { sp.edit().putLong("w_period_" + id, p).apply(); }

    public void deleteWidget(int id) {
        SharedPreferences.Editor e = sp.edit().remove("w_start_" + id).remove("w_hide_" + id).remove("w_period_" + id);
        for (String k : PER_WIDGET) e.remove(k + "@" + id);
        e.apply();
    }

    // ---- Per-widget look. id < 0 means the defaults for new widgets. ----
    private static final String[] PER_WIDGET = {"widget_theme", "widget_opacity", "card_opacity",
            "w_ar_color", "w_text_color", "rotation"};
    private static final int UNSET = Integer.MIN_VALUE;

    private int perWidget(String key, int id, int fallback) {
        if (id < 0) return fallback;
        int v = sp.getInt(key + "@" + id, UNSET);
        return v == UNSET ? fallback : v;
    }

    private void setPerWidget(String key, int id, int v) {
        sp.edit().putInt(id < 0 ? key : key + "@" + id, v).apply();
    }

    public int widgetThemeIndex(int id) { return perWidget("widget_theme", id, widgetThemeIndex()); }
    public void setWidgetThemeIndex(int id, int v) { setPerWidget("widget_theme", id, v); }
    public Theme widgetTheme(int id) {
        int i = widgetThemeIndex(id);
        return i < 0 ? theme() : Theme.get(i);
    }
    public int widgetOpacity(int id) { return perWidget("widget_opacity", id, widgetOpacity()); }
    public void setWidgetOpacity(int id, int v) { setPerWidget("widget_opacity", id, Math.max(0, Math.min(100, v))); }
    public int cardOpacity(int id) { return perWidget("card_opacity", id, cardOpacity()); }
    public void setCardOpacity(int id, int v) { setPerWidget("card_opacity", id, Math.max(0, Math.min(100, v))); }
    public int widgetArabicColor(int id) { return perWidget("w_ar_color", id, widgetArabicColor()); }
    public void setWidgetArabicColor(int id, int v) { setPerWidget("w_ar_color", id, v); }
    public int widgetTextColor(int id) { return perWidget("w_text_color", id, widgetTextColor()); }
    public void setWidgetTextColor(int id, int v) { setPerWidget("w_text_color", id, v); }
    public int rotation(int id) { return perWidget("rotation", id, rotation()); }
    public void setRotation(int id, int v) { setPerWidget("rotation", id, v); }
    /** Test mode: for a placed widget its own state; for the defaults, whether new widgets start hidden. */
    public boolean widgetHiddenSetting(int id) { return id < 0 ? hideByDefault() : widgetHidden(id); }
    public void setWidgetHiddenSetting(int id, boolean b) {
        if (id < 0) setHideByDefault(b); else setWidgetHidden(id, b);
    }

    // ---- Where the app was last left ----
    public int lastTab() { return sp.getInt("last_tab", -1); }
    public int lastPage() { return sp.getInt("last_page", 0); }
    public void setLast(int tab, int page) { sp.edit().putInt("last_tab", tab).putInt("last_page", page).apply(); }

    // ---- Flashcards in the app ----
    /** Flashcards use the same "Names per set" as the Sets page (chosen in Settings). */
    public int cardSetSize() { return gridSize(); }

    /** Position (within the study range) of the first card of the current set. */
    public int cardSetStart() { return SetMath.setStart(sp.getInt("card_set_start", 0), cardSetSize(), rangeLen()); }
    public void setCardSetStart(int v) { sp.edit().putInt("card_set_start", v).apply(); }

    public int cardInSet() { return sp.getInt("card_in_set", 0); }
    public void setCardInSet(int v) { sp.edit().putInt("card_in_set", v).apply(); }

    // ---- Sets screen (mirrors the widget grid) ----
    public int gridSize() {
        int s = sp.getInt("grid_size", 9);
        return (s == 3 || s == 5 || s == 9) ? s : 9;
    }
    public void setGridSize(int s) { sp.edit().putInt("grid_size", s).apply(); }

    /** Position (within the study range) of the first name shown on the Sets screen. */
    public int gridStart() { return sp.getInt("grid_start", 0); }
    public int gridSetStart(int n) { return SetMath.setStart(gridStart(), n, rangeLen()); }
    public void setGridStart(int v) { sp.edit().putInt("grid_start", v).apply(); }

    /** "en" or "ar". In Arabic the whole app reads right to left and English text is left out. */
    public boolean arabic() { return "ar".equals(sp.getString("lang", "en")); }
    public void setArabic(boolean on) { sp.edit().putString("lang", on ? "ar" : "en").apply(); L.ar = on; }

    /** Recite: 0 = by voice, 1 = by hand, 2 = call and response. */
    /** Take turns: the name of the phone's Arabic voice chosen ("" = the first one). */
    public String callVoice() { return sp.getString("call_voice", ""); }
    public void setCallVoice(String v) { sp.edit().putString("call_voice", v).apply(); }
    /** Recite: the instructions for a way of reciting have been seen once. */
    public boolean reciteHelpSeen(int mode) { return sp.getBoolean("recite_help_" + mode, false); }
    public void setReciteHelpSeen(int mode) { sp.edit().putBoolean("recite_help_" + mode, true).apply(); }
    /** Recite: the score of the last finished run, by way of reciting and range ("" when none). */
    public String reciteLast(String key) { return sp.getString("recite_last_" + key, ""); }
    public void setReciteLast(String key, String score) { sp.edit().putString("recite_last_" + key, score).apply(); }
    /** Names page: boxes instead of rows. */
    public boolean namesGrid() { return sp.getBoolean("names_grid", false); }
    public void setNamesGrid(boolean b) { sp.edit().putBoolean("names_grid", b).apply(); }
    /** Settings: open where the user left off instead of on Home. Off by default. */
    public boolean openWhereLeft() { return sp.getBoolean("open_where_left", false); }
    public void setOpenWhereLeft(boolean b) { sp.edit().putBoolean("open_where_left", b).apply(); }
    /** The introduction has been opened (Home stops suggesting it). */
    public boolean introOpened() { return sp.getBoolean("intro_opened", false); }
    public void setIntroOpened() { sp.edit().putBoolean("intro_opened", true).apply(); }
    /** The last finished recitation: its score, and the names missed (positions, comma separated). */
    public String reciteLastAny() { return sp.getString("recite_last_any", ""); }
    public String reciteMissed() { return sp.getString("recite_missed", ""); }
    public void setReciteFinished(String score, String missed) {
        sp.edit().putString("recite_last_any", score).putString("recite_missed", missed).apply();
    }
    public int reciteMode() { return sp.getInt("recite_mode", 0); }
    public void setReciteMode(int m) { sp.edit().putInt("recite_mode", m).apply(); }
    /** Call and response: the phone says the first name (and every other one after it). */
    public boolean callPhoneFirst() { return sp.getBoolean("call_phone_first", true); }
    public void setCallPhoneFirst(boolean b) { sp.edit().putBoolean("call_phone_first", b).apply(); }
    /** Call and response: answer by tapping instead of by voice. */
    public boolean callByTap() { return sp.getBoolean("call_by_tap", false); }
    public void setCallByTap(boolean b) { sp.edit().putBoolean("call_by_tap", b).apply(); }

    public boolean gridHidden() { return sp.getBoolean("grid_hidden", false); }
    /** Names together: false = by frequency, true = by theme. */
    public boolean combosByTheme() { return sp.getBoolean("combos_theme", false); }
    public void setCombosByTheme(boolean v) { sp.edit().putBoolean("combos_theme", v).apply(); }
    public void setGridHidden(boolean b) { sp.edit().putBoolean("grid_hidden", b).apply(); }


    // ---- Personal notes, kept only on this phone ----
    public String note(int pos) { return sp.getString("note_" + Names.key(pos), ""); }
    public void setNote(int pos, String s) { sp.edit().putString("note_" + Names.key(pos), s).apply(); }

    // ---- Appearance ----
    public int themeIndex() { return sp.getInt("theme", 0); }
    public void setThemeIndex(int i) { sp.edit().putInt("theme", i).apply(); }
    public Theme theme() { return Theme.get(themeIndex()); }

    /** -1 = same as the app. */
    public int widgetThemeIndex() { return sp.getInt("widget_theme", -1); }
    public void setWidgetThemeIndex(int i) { sp.edit().putInt("widget_theme", i).apply(); }
    public Theme widgetTheme() {
        int i = widgetThemeIndex();
        return i < 0 ? theme() : Theme.get(i);
    }

    /** Widget background opacity, 0 (fully see-through) to 100 (solid). */
    public int widgetOpacity() { return sp.getInt("widget_opacity", 95); }
    public void setWidgetOpacity(int v) { sp.edit().putInt("widget_opacity", Math.max(0, Math.min(100, v))).apply(); }

    /** Opacity of the name cards inside the widget, 0 to 100. */
    public int cardOpacity() { return sp.getInt("card_opacity", 100); }
    public void setCardOpacity(int v) { sp.edit().putInt("card_opacity", Math.max(0, Math.min(100, v))).apply(); }

    public int textScaleIndex() { return sp.getInt("text_scale", 1); }
    public void setTextScaleIndex(int i) { sp.edit().putInt("text_scale", i).apply(); }
    public float textScale() {
        int i = textScaleIndex();
        return Theme.TEXT_SCALES[(i >= 0 && i < Theme.TEXT_SCALES.length) ? i : 1];
    }

    /** Arabic font in the app (Theme.FONT_NAMES). */
    /** Default 1 = Naskh (the Scheherazade New font), with vowel marks close to the letters. */
    public int arabicFont() {
        int i = sp.getInt("arabic_font_v2", 1);
        return (i >= 0 && i < Theme.FONT_NAMES.length) ? i : 1;
    }
    public void setArabicFont(int i) { sp.edit().putInt("arabic_font_v2", i).apply(); }

    /** Widget text colours (Theme.COLORS index, 0 = theme colours). */
    public int widgetArabicColor() { return sp.getInt("w_ar_color", 0); }
    public void setWidgetArabicColor(int i) { sp.edit().putInt("w_ar_color", i).apply(); }
    public int widgetTextColor() { return sp.getInt("w_text_color", 0); }
    public void setWidgetTextColor(int i) { sp.edit().putInt("w_text_color", i).apply(); }

    // ---- Quiz progress ----
    /** Progress for the active list, by position. Stored by name, so it is shared between lists. */
    public Mastery mastery() {
        Mastery full = Mastery.decode(sp.getString("mastery_v2", ""), NamesData.KEY.length);
        Mastery m = new Mastery(Names.count());
        for (int p = 0; p < Names.count(); p++) m.set(p, full.level(Names.cat(p)));
        return m;
    }
    public void setMastery(Mastery m) {
        Mastery full = Mastery.decode(sp.getString("mastery_v2", ""), NamesData.KEY.length);
        for (int p = 0; p < Names.count() && p < m.size(); p++) full.set(Names.cat(p), m.level(p));
        sp.edit().putString("mastery_v2", full.encode()).apply();
    }
    public int answered() { return sp.getInt("answered", 0); }
    public void setAnswered(int n) { sp.edit().putInt("answered", n).apply(); }
    public int quizMode() { return sp.getInt("quiz_mode", QuizEngine.ARABIC_TO_MEANING); }
    public void setQuizMode(int m) { sp.edit().putInt("quiz_mode", m).apply(); }

    // ---- Name of the day notification ----
    public boolean dailyOn() { return sp.getBoolean("daily_on", false); }
    public void setDailyOn(boolean b) { sp.edit().putBoolean("daily_on", b).apply(); }
    /** Minutes after midnight. */
    public int dailyTime() { return sp.getInt("daily_time", 7 * 60); }
    public void setDailyTime(int m) { sp.edit().putInt("daily_time", m).apply(); }

    /** Flashcards: show transliteration and meaning without tapping. */
    public boolean cardsAlwaysShow() { return sp.getBoolean("cards_always_show", false); }
    public void setCardsAlwaysShow(boolean b) { sp.edit().putBoolean("cards_always_show", b).apply(); }

    public boolean introSeen() { return sp.getBoolean("intro_seen", false); }
    public void setIntroSeen() { sp.edit().putBoolean("intro_seen", true).apply(); }

    public boolean inRange(int idx) { return idx >= rangeFrom() && idx <= rangeTo(); }

    private static int clamp(int i) { return Math.max(Names.first(), Math.min(Names.count() - 1, i)); }
}
