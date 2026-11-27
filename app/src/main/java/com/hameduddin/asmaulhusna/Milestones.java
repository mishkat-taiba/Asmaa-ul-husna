package com.hameduddin.asmaulhusna;

/** Milestones for names learned and questions answered. Pure Java so it can be unit tested. */
public final class Milestones {
    private Milestones() {}

    public static final int[] KNOWN_STEPS = {1, 10, 25, 50, 75, 100};
    public static final String[] KNOWN_LABELS = {
            "First name learned", "10 names learned", "25 names learned",
            "50 names learned", "75 names learned", "All names learned, with the Name Allah"};

    public static final int[] ANSWER_STEPS = {10, 100, 500, 1000};
    public static final String[] ANSWER_LABELS = {
            "10 questions answered", "100 questions answered", "500 questions answered", "1,000 questions answered"};

    /** How many steps have been reached for a count. */
    public static int reached(int[] steps, int count) {
        int r = 0;
        for (int s : steps) if (count >= s) r++;
        return r;
    }

    /** Label of a milestone newly reached when a count goes from before to after, or null. */
    public static String newlyReached(int[] steps, String[] labels, int before, int after) {
        int a = reached(steps, before), b = reached(steps, after);
        return b > a ? labels[b - 1] : null;
    }
}
