package com.hameduddin.asmaulhusna;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Builds multiple-choice questions. Pure Java so it can be unit tested. */
public final class QuizEngine {
    private QuizEngine() {}

    public static final int ARABIC_TO_MEANING = 0;
    public static final int MEANING_TO_ARABIC = 1;
    public static final int TRANSLIT_TO_ARABIC = 2;
    public static final int LISTEN_TO_ARABIC = 3;

    /** Short, equal-length labels so the four quiz buttons are the same size. "English" = transliteration. */
    public static final String[] MODE_NAMES = {"Arabic → Meaning", "Meaning → Arabic", "English → Arabic", "Listen → Arabic"};

    public static final class Question {
        public final int mode;
        public final int answer;
        public final int[] options;
        public final int correctPos;

        Question(int mode, int answer, int[] options, int correctPos) {
            this.mode = mode;
            this.answer = answer;
            this.options = options;
            this.correctPos = correctPos;
        }
    }

    /** Text shown on an option button. Used to make sure no two options look the same. */
    public static String optionText(int mode, int idx) {
        return mode == ARABIC_TO_MEANING ? Names.meaning(idx) : Names.arabic(idx);
    }

    /**
     * One question about {@code answer}. Wrong options come from {@code pool} first (the class range),
     * then from all names, and never repeat the answer's text (some meanings are shared).
     */
    public static Question make(Random r, int mode, int answer, int[] pool, int optionCount) {
        Set<String> used = new HashSet<>();
        used.add(key(mode, answer));
        List<Integer> chosen = new ArrayList<>();
        chosen.add(answer);
        addFrom(r, shuffledCopy(r, pool), mode, used, chosen, optionCount);
        int[] all = new int[Names.count()];
        for (int i = 0; i < all.length; i++) all[i] = i;
        addFrom(r, shuffledCopy(r, all), mode, used, chosen, optionCount);

        // Shuffle positions
        int[] opts = new int[chosen.size()];
        for (int i = 0; i < opts.length; i++) opts[i] = chosen.get(i);
        for (int i = opts.length - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = opts[i]; opts[i] = opts[j]; opts[j] = t;
        }
        int pos = 0;
        for (int i = 0; i < opts.length; i++) if (opts[i] == answer) pos = i;
        return new Question(mode, answer, opts, pos);
    }

    private static void addFrom(Random r, int[] src, int mode, Set<String> used, List<Integer> chosen, int n) {
        for (int idx : src) {
            if (chosen.size() >= n) return;
            String k = key(mode, idx);
            if (used.add(k)) chosen.add(idx);
        }
    }

    private static String key(int mode, int idx) {
        return Search.fold(optionText(mode, idx));
    }

    private static int[] shuffledCopy(Random r, int[] a) {
        int[] c = a.clone();
        for (int i = c.length - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = c[i]; c[i] = c[j]; c[j] = t;
        }
        return c;
    }
}
