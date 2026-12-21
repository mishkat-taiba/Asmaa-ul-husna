package com.hameduddin.asmaulhusna;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * The Qur'an study in assets/quran.json (made by tools/quran_study.py): how often each name appears
 * referring to Allah, the names that come together, passages and descriptive phrases.
 */
final class QuranData {
    private QuranData() {}

    static final class Pair {
        String a, b, theme;
        String[] refs;
    }

    static final class Phrase {
        String arabic, translit, meaning, title, ref;
        String[] refs;
        String[] keys; // for passages
    }

    private static JSONObject root;
    private static List<Pair> pairs;
    private static String[] themes;

    private static synchronized JSONObject root(Context c) {
        if (root != null) return root;
        try (InputStream in = c.getAssets().open("quran.json")) {
            byte[] buf = new byte[in.available()];
            int off = 0, n;
            while (off < buf.length && (n = in.read(buf, off, buf.length - off)) > 0) off += n;
            root = new JSONObject(new String(buf, 0, off, "UTF-8"));
        } catch (Exception e) {
            root = new JSONObject();
        }
        return root;
    }

    private static String[] strings(JSONArray a) {
        if (a == null) return new String[0];
        String[] s = new String[a.length()];
        for (int i = 0; i < s.length; i++) s[i] = a.optString(i, "");
        return s;
    }

    /** Times the name appears referring to Allah; -1 when the study has no entry. */
    static int count(Context c, String key) {
        JSONObject n = root(c).optJSONObject("names");
        JSONObject e = n == null ? null : n.optJSONObject(key);
        return e == null ? -1 : e.optInt("count", 0);
    }

    /** True when only a few example verses are listed (the Name Allah, with thousands). */
    static boolean sample(Context c, String key) {
        JSONObject n = root(c).optJSONObject("names");
        JSONObject e = n == null ? null : n.optJSONObject(key);
        return e != null && e.optBoolean("sample", false);
    }

    static String[] refs(Context c, String key) {
        JSONObject n = root(c).optJSONObject("names");
        JSONObject e = n == null ? null : n.optJSONObject(key);
        return e == null ? new String[0] : strings(e.optJSONArray("refs"));
    }

    private static JSONObject verbs(Context c, String key) {
        JSONObject n = root(c).optJSONObject("names");
        JSONObject e = n == null ? null : n.optJSONObject(key);
        return e == null ? null : e.optJSONObject("verbs");
    }

    /** Times a verb from the name's root has Allah as its doer. */
    static int verbCount(Context c, String key) {
        JSONObject v = verbs(c, key);
        return v == null ? 0 : v.optInt("count", 0);
    }

    static String[] verbRefs(Context c, String key) {
        JSONObject v = verbs(c, key);
        return v == null ? new String[0] : strings(v.optJSONArray("refs"));
    }

    /** "يَقْبِضُ (2:245), قَبَضْنَٰهُ (25:46)" */
    static String verbExamples(Context c, String key) {
        JSONObject v = verbs(c, key);
        JSONArray a = v == null ? null : v.optJSONArray("examples");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            if (sb.length() > 0) sb.append(",  ");
            sb.append(o.optString("word")).append(" (").append(o.optString("ref")).append(")");
        }
        return sb.toString();
    }

    static String note(Context c, String key) {
        JSONObject n = root(c).optJSONObject("names");
        JSONObject e = n == null ? null : n.optJSONObject(key);
        return e == null ? "" : e.optString(L.ar ? "note_ar" : "note", "");
    }

    static synchronized String[] themes(Context c) {
        if (themes == null) themes = strings(root(c).optJSONArray("themes"));
        return themes;
    }

    /** A theme's name for display (the pairs keep the English name as their id). */
    static String themeLabel(Context c, String theme) {
        if (!L.ar) return theme;
        String[] en = themes(c), ar = strings(root(c).optJSONArray("themes_ar"));
        for (int i = 0; i < en.length && i < ar.length; i++) if (en[i].equals(theme)) return ar[i];
        return theme;
    }

    static synchronized List<Pair> pairs(Context c) {
        if (pairs != null) return pairs;
        pairs = new ArrayList<>();
        JSONArray a = root(c).optJSONArray("pairs");
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            Pair p = new Pair();
            p.a = o.optString("a");
            p.b = o.optString("b");
            p.theme = o.optString("theme");
            p.refs = strings(o.optJSONArray("refs"));
            pairs.add(p);
        }
        return pairs;
    }

    static List<Phrase> phrases(Context c, String section) {
        List<Phrase> out = new ArrayList<>();
        JSONArray a = root(c).optJSONArray(section);
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            Phrase p = new Phrase();
            p.arabic = o.optString("arabic");
            p.translit = o.optString("translit");
            p.meaning = o.optString("meaning");
            p.title = o.optString(L.ar && o.has("title_ar") ? "title_ar" : "title");
            p.ref = o.optString("ref");
            p.refs = strings(o.optJSONArray("refs"));
            p.keys = strings(o.optJSONArray("keys"));
            out.add(p);
        }
        return out;
    }

    // ---- Names by key, including the Qur'anic forms that are not in the lists ----

    static String arabic(Context c, String key) {
        int cat = Names.catOfKey(key);
        if (cat >= 0) return NamesData.AR[cat];
        JSONObject e = extra(c, key);
        return e == null ? key : e.optString("arabic", key);
    }

    static String translit(Context c, String key) {
        int cat = Names.catOfKey(key);
        if (cat >= 0) return NamesData.TR[cat];
        JSONObject e = extra(c, key);
        return e == null ? key : e.optString("translit", key);
    }

    static String meaning(Context c, String key) {
        int cat = Names.catOfKey(key);
        if (cat >= 0) return NamesData.EN[cat];
        JSONObject e = extra(c, key);
        return e == null ? "" : e.optString("meaning", "");
    }

    private static JSONObject extra(Context c, String key) {
        JSONObject x = root(c).optJSONObject("extra");
        return x == null ? null : x.optJSONObject(key);
    }

    /** "Al-Ghafur ar-Rahim", or "الغفور الرحيم" in Arabic */
    static String pairName(Context c, Pair p) {
        if (L.ar) return plain(arabic(c, p.a)) + " " + plain(arabic(c, p.b));
        if (!new Prefs(c).translitOn()) { // no transliteration: the two meanings
            String m = meaning(c, p.b);
            if (m.startsWith("The ")) m = "the " + m.substring(4);
            return meaning(c, p.a) + ", " + m;
        }
        String b = translit(c, p.b);
        if (!b.isEmpty()) b = Character.toLowerCase(b.charAt(0)) + b.substring(1);
        return translit(c, p.a) + " " + b;
    }

    static String plain(String ar) { return ar.replaceAll("[\\u064B-\\u0652\\u0670]", ""); }

    /** Verse references as one line: 2:173 · 2:182 · ... */
    static String refLine(String[] refs, int max) {
        StringBuilder sb = new StringBuilder();
        int n = max > 0 ? Math.min(max, refs.length) : refs.length;
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append("  ·  ");
            sb.append(refs[i]);
        }
        if (n < refs.length) sb.append("  ·  and ").append(refs.length - n).append(" more");
        return sb.toString();
    }
}
