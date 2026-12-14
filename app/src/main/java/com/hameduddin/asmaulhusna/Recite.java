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
        for (String f : FILLER) if (norm(f).equals(w)) return true;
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

    /** Call and response: whether the words heard contain the name, its words in order, other words allowed between. */
    static boolean says(String[] heard, String[] name) {
        if (name.length == 0) return false;
        int k = 0;
        for (String w : heard) if (same(w, name[k]) && ++k == name.length) return true;
        return false;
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

    /**
     * One recitation shown as a grid. People say several names in one breath and the phone's text arrives late,
     * so a word is matched against every name not yet recited up to WINDOW names past the furthest one heard,
     * not only the next one. A name counts as missed only once LAG names after it have been heard, which leaves
     * time for the phone to catch up. No Android here, so it can be tested on its own.
     */
    static final class Grid {
        static final int TODO = 0, DONE = 1, MISSED = 2;
        static final int WINDOW = 8, LAG = 3;

        private final String[][] names;
        final int[] state;
        int furthest = -1;            // highest position recited
        private int part;             // words heard of the names of several words still open
        /** Positions that changed in the last call to hear(): newly recited, then newly missed. */
        final List<Integer> newlyDone = new ArrayList<>(), newlyMissed = new ArrayList<>();

        Grid(String[] arabicNames) {
            names = new String[arabicNames.length][];
            for (int i = 0; i < arabicNames.length; i++) names[i] = tokens(arabicNames[i]);
            state = new int[arabicNames.length];
        }

        int size() { return names.length; }
        int count(int st) { int n = 0; for (int v : state) if (v == st) n++; return n; }
        boolean finished() { return count(TODO) == 0; }
        /**
         * Where the reciter is: the first name not yet heard and not yet counted as missed. After a jump
         * (or a name the phone has not caught up with) this stays on the gap until it is filled or turns amber.
         */
        int next() {
            for (int i = 0; i < names.length; i++) if (state[i] == TODO) return i;
            return -1;
        }

        /** Takes one normalised word. Returns true if anything changed. */
        boolean hear(String w) {
            newlyDone.clear();
            newlyMissed.clear();
            if (w.isEmpty()) return false;
            // The rest of a name of several words (Malik al-Mulk, Dhu al-Jalal wa-l-Ikram). Several may be open at once.
            if (!open.isEmpty()) {
                List<Integer> still = new ArrayList<>();
                for (int i : open) if (part < names[i].length && same(w, names[i][part])) still.add(i);
                if (!still.isEmpty()) {
                    part++;
                    for (int i : still) if (part == names[i].length) { done(i); open.clear(); return true; }
                    open.clear();
                    open.addAll(still);
                    return false;
                }
                if (filler(w)) return false; // "و" written apart, "جل جلاله": the name is still open
                // Not the next word of any: a one-word name with the same first word was meant (al-Maalik).
                int single = openSingle;
                open.clear();
                if (single >= 0) done(single);
                hearAgain(w);
                return !newlyDone.isEmpty();
            }
            int limit = Math.min(names.length - 1, furthest + WINDOW);
            int best = -1;
            boolean bestExact = false;
            List<Integer> multi = new ArrayList<>();
            for (int i = 0; i <= limit; i++) {
                if (state[i] == DONE || names[i].length == 0) continue;
                String first = names[i][0];
                boolean exact = w.equals(first);
                if (!exact && !same(w, first)) continue;
                if (names[i].length > 1) { multi.add(i); continue; }
                if (best < 0 || (exact && !bestExact) || (exact == bestExact && closer(i, best))) {
                    best = i;
                    bestExact = exact;
                }
            }
            if (!multi.isEmpty()) { // wait for the next word to know which name it is
                open.addAll(multi);
                part = 1;
                openSingle = best;
                return false;
            }
            if (best < 0) return farAhead(w); // opening words, the phone mishearing, or a jump further on
            far = -1;
            done(best);
            return true;
        }

        /** The reciter jumped ahead (a whole row missed): two names in a row further on, spelled exactly, move the place there. */
        private int far = -1;

        private boolean farAhead(String w) {
            int limit = Math.min(names.length - 1, furthest + 4 * WINDOW);
            for (int j = furthest + WINDOW + 1; j <= limit; j++) {
                if (state[j] == DONE || names[j].length != 1 || !w.equals(names[j][0])) continue;
                if (far >= 0 && j == far + 1) { done(far); done(j); far = -1; return true; }
                far = j;
                return false;
            }
            return false;
        }

        private final List<Integer> open = new ArrayList<>();
        private int openSingle = -1;

        /** After closing an open name, the word that closed it may itself start a name. */
        private void hearAgain(String w) {
            List<Integer> d = new ArrayList<>(newlyDone), m = new ArrayList<>(newlyMissed);
            hear(w);
            newlyDone.addAll(0, d);
            newlyMissed.addAll(0, m);
        }

        /** Nearer the reciter's place wins: the names ahead first, then a missed one just behind. */
        private boolean closer(int a, int b) {
            int da = a > furthest ? a - furthest : 1000 + furthest - a;
            int db = b > furthest ? b - furthest : 1000 + furthest - b;
            return da < db;
        }

        private void done(int i) {
            state[i] = DONE;
            newlyDone.add(i);
            if (i > furthest) furthest = i;
            // A name passed over by LAG names that have been heard is missed.
            for (int j = 0; j < furthest; j++) {
                if (state[j] != TODO) continue;
                int after = 0;
                for (int k = j + 1; k < names.length; k++) if (state[k] == DONE) after++;
                if (after >= LAG || furthest == names.length - 1) { state[j] = MISSED; newlyMissed.add(j); }
            }
        }

        /** Ending (pause at the end, or the last name heard): everything before the reciter's place is missed. */
        void close() {
            newlyMissed.clear();
            for (int j = 0; j < furthest; j++) if (state[j] == TODO) { state[j] = MISSED; newlyMissed.add(j); }
        }

        void reset() {
            java.util.Arrays.fill(state, TODO);
            furthest = -1;
            far = -1;
            open.clear();
            newlyDone.clear();
            newlyMissed.clear();
        }
    }
}
