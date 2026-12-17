package com.hameduddin.asmaulhusna;

/** Colour themes for the app and the widgets. */
public final class Theme {
    public final String name;
    public final boolean dark;
    /** Page background, card, Arabic/headings, accent (numbers, buttons), main text, secondary text, lines. */
    public final int bg, card, primary, accent, text, sub, divider;

    private Theme(String name, boolean dark, int bg, int card, int primary, int accent,
                  int text, int sub, int divider) {
        this.name = name;
        this.dark = dark;
        this.bg = bg; this.card = card; this.primary = primary; this.accent = accent;
        this.text = text; this.sub = sub; this.divider = divider;
    }

    public static final Theme[] ALL = {
        // Indices are saved in settings: change a theme in place, add new ones at the end, show them via ORDER
        new Theme("Madinah day", false, 0xFFFAF6EE, 0xFFFFFFFF, 0xFF1F4D3A, 0xFFA8803F, 0xFF1D2521, 0xFF5E6A63, 0xFFE4DCCB),
        new Theme("Classic", false, 0xFFFBF7EE, 0xFFFFFDF8, 0xFF111111, 0xFFA00D1C, 0xFFA00D1C, 0xFF8A6420, 0xFFE2D6BC),
        new Theme("Desert", false, 0xFFF4EBDD, 0xFFFFFAF2, 0xFF7A4A21, 0xFFB5832F, 0xFF2E2219, 0xFF7A6A5A, 0xFFE3D3BC),
        new Theme("Ocean", false, 0xFFEEF5F7, 0xFFFFFFFF, 0xFF0E5A6B, 0xFF2B8A8A, 0xFF14262B, 0xFF587078, 0xFFD3E3E8),
        new Theme("Rose", false, 0xFFF9F1F2, 0xFFFFFFFF, 0xFF7B2D43, 0xFFB0656F, 0xFF2B1C20, 0xFF7A6066, 0xFFEBD8DC),
        new Theme("Ink", false, 0xFFFFFFFF, 0xFFF4F4F4, 0xFF000000, 0xFF444444, 0xFF000000, 0xFF4A4A4A, 0xFFDDDDDD),
        // Madinah green, Slate, Desert night and Paper follow the Salah Time widget's themes
        // Madinah green: a dark theme in the hue of the Green Dome (#17663F, the app icon's colour)
        new Theme("Madinah green", true, 0xFF0B1F16, 0xFF11301F, 0xFF9FD8B8, 0xFFC8B47A, 0xFFEAF2EC, 0xFF8FB0A0, 0xFF1B4532),
        new Theme("Midnight", true, 0xFF0F1A2B, 0xFF182640, 0xFFE8D5A3, 0xFFC9A45C, 0xFFEEF1F6, 0xFFA7B2C4, 0xFF26344F),
        new Theme("Black", true, 0xFF000000, 0xFF141414, 0xFFFFFFFF, 0xFFD6B377, 0xFFF2F2F2, 0xFFB0B0B0, 0xFF2A2A2A),
        new Theme("Slate", true, 0xFF16181C, 0xFF22252B, 0xFFBFCADA, 0xFFF6DF94, 0xFFECEEF1, 0xFF9CA1A9, 0xFF2E3239),
        new Theme("Desert night", true, 0xFF191612, 0xFF25201A, 0xFFE6CFA3, 0xFFC9A46A, 0xFFF3EBDD, 0xFFA99C88, 0xFF332C24),
        new Theme("Paper", false, 0xFFF3F0E9, 0xFFFFFFFF, 0xFF2F5D50, 0xFFA8803F, 0xFF1D1F22, 0xFF6F7277, 0xFFE6E1D6),
    };

    /** The order themes are offered in: light ones, then dark ones. */
    public static final int[] ORDER = {0, 11, 1, 2, 3, 4, 5, 6, 9, 10, 7, 8};

    public static Theme get(int i) {
        return ALL[(i >= 0 && i < ALL.length) ? i : 0];
    }

    /** Arabic fonts for the app. Index 0 is the phone's own Arabic font. */
    public static final String[] FONT_NAMES = {"Phone default", "Naskh", "Nastaliq", "Kufi"};
    /** Line height of each font in em (from the font files), used to even out spacing between fonts. */
    public static final float[] FONT_LINE_EM = {1.7f, 2.04f, 2.5f, 1.5f};
    public static final int[] FONT_RES = {0, R.font.scheherazade, R.font.nastaliq, R.font.kufi};

    /** Text colour choices for widgets. 0 = use the widget theme's colours. */
    public static final String[] COLOR_NAMES = {"Theme", "White", "Cream", "Gold", "Mint", "Black", "Green", "Red", "Navy"};
    public static final int[] COLORS = {0, 0xFFFFFFFF, 0xFFFAF6EE, 0xFFD6B377, 0xFFA9D8BC, 0xFF000000,
            0xFF1F4D3A, 0xFFA00D1C, 0xFF0F1A2B};

    /** Text sizes: multipliers applied to every name in the app and the widgets. */
    public static final float[] TEXT_SCALES = {0.85f, 1f, 1.15f, 1.3f, 1.5f};
    public static final String[] TEXT_SCALE_LABELS = {"S", "M", "L", "XL", "XXL"};
}
