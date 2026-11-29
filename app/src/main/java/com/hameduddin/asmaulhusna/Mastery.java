package com.hameduddin.asmaulhusna;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * How well each name is known, from quiz answers. Each name has a level from 0 (new) to 5.
 * A right answer moves it up one level, a wrong answer moves it down two.
 * Level 3 and above counts as "known". Weaker names are picked more often in the quiz.
 * Pure Java so it can be unit tested.
 */
public final class Mastery {
    public static final int MAX = 5;
    public static final int KNOWN = 3;

    private final int[] level;

    public Mastery(int count) {
        level = new int[count];
    }

    public static Mastery decode(String s, int count) {
        Mastery m = new Mastery(count);
        if (s == null) return m;
        for (int i = 0; i < count && i < s.length(); i++) {
            int v = s.charAt(i) - '0';
            m.level[i] = (v >= 0 && v <= MAX) ? v : 0;
        }
        return m;
    }

    public String encode() {
        StringBuilder sb = new StringBuilder(level.length);
        for (int v : level) sb.append((char) ('0' + v));
        return sb.toString();
    }

    public int size() { return level.length; }
    public int level(int i) { return level[i]; }
    public boolean known(int i) { return level[i] >= KNOWN; }
    public void set(int i, int v) { level[i] = Math.max(0, Math.min(MAX, v)); }

    public void record(int i, boolean correct) {
        level[i] = correct ? Math.min(MAX, level[i] + 1) : Math.max(0, level[i] - 2);
    }

    public void reset() {
        java.util.Arrays.fill(level, 0);
    }

    public int knownCount(int from, int to) {
        int c = 0;
        for (int i = Math.max(0, from); i <= to && i < level.length; i++) if (known(i)) c++;
        return c;
    }

    /** Weak names weigh up to 36 times more than fully learned ones. */
    public int weight(int i) {
        int w = MAX + 1 - level[i];
        return w * w;
    }

    /** Weighted random pick from pool, avoiding {@code avoid} when there is any other choice. */
    public int pick(Random r, int[] pool, int avoid) {
        if (pool.length == 0) throw new IllegalArgumentException("empty pool");
        long total = 0;
        for (int idx : pool) if (idx != avoid || pool.length == 1) total += weight(idx);
        long x = (long) (r.nextDouble() * total);
        for (int idx : pool) {
            if (idx == avoid && pool.length > 1) continue;
            x -= weight(idx);
            if (x < 0) return idx;
        }
        // Rounding fallback: last eligible name.
        for (int k = pool.length - 1; k >= 0; k--) if (pool[k] != avoid || pool.length == 1) return pool[k];
        return pool[0];
    }

    /** The n weakest names in pool (lowest level first; ties keep list order). */
    public int[] weakest(int[] pool, int n) {
        List<Integer> list = new ArrayList<>();
        for (int idx : pool) list.add(idx);
        list.sort((a, b) -> level[a] != level[b] ? Integer.compare(level[a], level[b]) : Integer.compare(a, b));
        int k = Math.min(n, list.size());
        int[] out = new int[k];
        for (int i = 0; i < k; i++) out[i] = list.get(i);
        return out;
    }
}
