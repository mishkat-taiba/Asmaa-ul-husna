package com.hameduddin.asmaulhusna;

/** Position arithmetic for sets, rotation and the daily name. Pure Java so it can be unit tested. */
public final class SetMath {
    private SetMath() {}

    /** v modulo len, always in 0..len-1 (also for negative v). */
    public static int wrap(int v, int len) {
        if (len <= 0) return 0;
        return ((v % len) + len) % len;
    }

    /** Name index at a position within a range that starts at {@code from} and has {@code len} names. */
    public static int nameAt(int from, int len, int offset) {
        return from + wrap(offset, len);
    }

    /** Start of the set containing offset: sets are fixed blocks 0..n-1, n..2n-1, ... */
    public static int setStart(int offset, int n, int len) {
        if (len <= 0 || n <= 0) return 0;
        int o = Math.max(0, Math.min(len - 1, offset));
        return (o / n) * n;
    }

    /** Start of the last set (which may hold fewer than n names). */
    public static int lastSetStart(int n, int len) {
        return setStart(len - 1, n, len);
    }

    /** Next set, or -1 at the end (no looping on study pages). */
    public static int nextSet(int start, int n, int len) {
        int s = setStart(start, n, len) + n;
        return s < len ? s : -1;
    }

    /** Previous set, or -1 at the beginning. */
    public static int prevSet(int start, int n, int len) {
        int s = setStart(start, n, len) - n;
        return s >= 0 ? s : -1;
    }

    /** For widgets and daily rotation: next set, going from the last back to the first. */
    public static int nextSetCycling(int start, int n, int len) {
        int s = nextSet(start, n, len);
        return s < 0 ? 0 : s;
    }

    public static int prevSetCycling(int start, int n, int len) {
        int s = prevSet(start, n, len);
        return s < 0 ? lastSetStart(n, len) : s;
    }

    /** Names in the set starting at start (the last set can be shorter). */
    public static int setLength(int start, int n, int len) {
        return Math.max(0, Math.min(n, len - setStart(start, n, len)));
    }

    /** Rotation period number for a day: the day itself, or the week (weeks start on Sunday). */
    public static long period(long epochDay, boolean weekly) {
        // Epoch day 3 (4 Jan 1970) was a Sunday.
        return weekly ? Math.floorDiv(epochDay - 3, 7) : epochDay;
    }

    /** The name of the day: walks through the study range one name per day. */
    public static int dailyName(long epochDay, int from, int len) {
        return from + (int) Math.floorMod(epochDay, (long) Math.max(1, len));
    }

    /** Box for the i-th name of a set of n. Grids of 3 across fill each row from the right, like Arabic; the 5-name list runs top to bottom. */
    public static int slot(int i, int n) {
        return n == 5 ? i : (i / 3) * 3 + (2 - i % 3);
    }
}
