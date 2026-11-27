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

    /** Rotation period number for a day: the day itself, or the week (weeks start on Sunday). */
    public static long period(long epochDay, boolean weekly) {
        // Epoch day 3 (4 Jan 1970) was a Sunday.
        return weekly ? Math.floorDiv(epochDay - 3, 7) : epochDay;
    }

    /** The name of the day: walks through the class range one name per day. */
    public static int dailyName(long epochDay, int from, int len) {
        return from + (int) Math.floorMod(epochDay, (long) Math.max(1, len));
    }
}
