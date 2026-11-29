package com.hameduddin.asmaulhusna;

/** Forgiving search over the names. Pure Java so it can be unit tested. */
public final class Search {
    private Search() {}

    /**
     * Folds text for matching: lower case; Arabic vowel marks removed and letter variants unified;
     * apostrophes, hyphens and spaces removed; "ee", "oo", "aa" treated as "i", "u", "a".
     * So "raheem", "Rahim", "Ar-Raheem" and "الرحيم" all match.
     */
    public static String fold(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toLowerCase(s.charAt(i));
            if ((c >= 'ً' && c <= 'ٟ') || c == 'ٰ' || (c >= 'ۖ' && c <= 'ۭ') || c == 'ـ') continue;
            switch (c) {
                case 'أ': case 'إ': case 'آ': case 'ٱ': c = 'ا'; break; // alef forms
                case 'ى': c = 'ي'; break; // alef maqsura -> ya
                case 'ة': c = 'ه'; break; // ta marbuta -> ha
                case 'ؤ': c = 'و'; break; // waw with hamza
                case 'ئ': c = 'ي'; break; // ya with hamza
                default: break;
            }
            if (c == '\'' || c == '’' || c == '‘' || c == 'ʿ' || c == 'ʾ' || c == '`'
                    || c == '-' || c == ' ' || c == '.' || c == ',') continue;
            sb.append(c);
        }
        return sb.toString().replace("ee", "i").replace("oo", "u").replace("aa", "a");
    }

    public static boolean matches(int idx, String query) {
        if (query == null) return true;
        String q = query.trim();
        if (q.isEmpty()) return true;
        if (q.matches("\\d{1,3}")) return String.valueOf(Integer.parseInt(q)).equals(Names.num(idx));
        String f = fold(q);
        if (f.isEmpty()) return true;
        return fold(Names.translit(idx)).contains(f)
                || fold(Names.meaning(idx)).contains(f)
                || fold(Names.arabic(idx)).contains(f);
    }
}
