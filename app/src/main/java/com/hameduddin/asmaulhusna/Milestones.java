package com.hameduddin.asmaulhusna;

/** Milestones for names learned and questions answered. Pure Java so it can be unit tested. */
public final class Milestones {
    private Milestones() {}

    /** Steps for names learned. The last step is the whole list (99, 100 or 141). */
    public static int[] knownSteps(int total) {
        java.util.List<Integer> s = new java.util.ArrayList<>();
        for (int v : new int[]{1, 10, 25, 50, 75}) if (v < total) s.add(v);
        s.add(total);
        int[] out = new int[s.size()];
        for (int i = 0; i < out.length; i++) out[i] = s.get(i);
        return out;
    }

    public static String[] knownLabels(int total) {
        int[] st = knownSteps(total);
        String[] l = new String[st.length];
        for (int i = 0; i < st.length; i++)
            l[i] = L.ar ? (i == st.length - 1 ? "حفظ جميع الأسماء (" + total + ")" : st[i] == 1 ? "حفظ أول اسم" : "حفظ " + st[i] + " اسمًا")
                    : i == st.length - 1 ? "All " + total + " names learned" : st[i] == 1 ? "First name learned" : st[i] + " names learned";
        return l;
    }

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
