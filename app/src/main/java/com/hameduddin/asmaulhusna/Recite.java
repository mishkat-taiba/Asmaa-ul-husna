package com.hameduddin.asmaulhusna;

import java.util.ArrayList;
import java.util.List;

/**
 * Matching what speech recognition heard against the names. Vowel marks, the different alef and ya
 * forms, ta marbuta, al- and a joining wa are ignored, and one or two letters may differ, since the
 * phone's spelling of a name it hears is not always the book spelling.
 */
final class Recite {
    private Recite() { }

    /** Words said around the names that are not mistakes: "huwa Allah alladhi la ilaha illa huwa", "ya", "jalla jalaluh". */
    private static final String[] FILLER = {"الله", "هو", "الذي", "لا", "اله", "الا", "يا", "جل", "جلاله", "سبحانه",
            "تعالي", "وتعالي", "عز", "وجل", "و", "اسم", "اللهم", "امين", "بسم"};

    static String norm(String w) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if ((c >= 'ً' && c <= 'ٟ') || c == 'ٰ' || c == 'ـ' || (c >= 'ۖ' && c <= 'ۭ')) continue;
            switch (c) {
                case 'أ': case 'إ': case 'آ': case 'ٱ': c = 'ا'; break;
                case 'ى': c = 'ي'; break;
                case 'ة': c = 'ه'; break;
                case 'ؤ': c = 'و'; break;
                case 'ئ': c = 'ي'; break;
                default: break;
            }
            if (Character.isLetter(c)) sb.append(c);
        }
        String s = sb.toString();
        if (s.equals("الله") || s.equals("اللهم")) return s;
        if (s.length() > 4 && s.startsWith("وال")) s = s.substring(1);
        if (s.length() > 3 && s.startsWith("ال")) s = s.substring(2);
        return s;
    }

    /** The words of what was heard, normalised; empty words dropped. */
    static String[] words(String text) {
        List<String> out = new ArrayList<>();
        for (String w : text.trim().split("\\s+")) {
            String n = norm(w);
            if (!n.isEmpty()) out.add(n);
        }
        return out.toArray(new String[0]);
    }

    /** The words of a name as it should be said: "ذُو الْجَلَالِ وَالْإِكْرَامِ" -> ذو, جلال, اكرام. */
    static String[] tokens(String arabicName) {
        return words(arabicName);
    }

    static boolean filler(String w) {
        for (String f : FILLER) if (f.equals(w)) return true;
        return false;
    }

    static boolean same(String a, String b) {
        if (a.equals(b)) return true;
        int n = Math.max(a.length(), b.length());
        if (a.isEmpty() || b.isEmpty()) return false;
        // The phone often writes the long vowels and hamza differently (الرؤوف / الرءوف); the consonants decide.
        String sa = skeleton(a), sb = skeleton(b);
        if (sa.length() >= 2 && sa.equals(sb)) return true;
        // In long names one other letter may be misheard, but never the first.
        return n >= 7 && a.charAt(0) == b.charAt(0) && distance(a, b) <= 1;
    }

    /** The word without its long vowels, hamza and final ha after the first letter: عليم -> علم, عظيم -> عظم, واحد -> وحد. */
    static String skeleton(String w) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (i > 0 && (c == 'ا' || c == 'و' || c == 'ي' || c == 'ء' || (c == 'ه' && i == w.length() - 1))) continue;
            sb.append(c);
        }
        return sb.toString();
    }

    private static int distance(String a, String b) {
        int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }

    /** A name other than the one due whose first word is spelled exactly like w; -1 if none. */
    static int exact(String[] firstTokens, String w, int due) {
        for (int i = 0; i < firstTokens.length; i++) if (i != due && w.equals(firstTokens[i])) return i;
        return -1;
    }

    /** Which name (offset in the range) a heard word is the start of, other than the one due; -1 if none. */
    static int matchName(String[] firstTokens, String w, int due) {
        for (int i = 0; i < firstTokens.length; i++) {
            if (i == due || firstTokens[i] == null) continue;
            if (same(w, firstTokens[i])) return i;
        }
        return -1;
    }
}
