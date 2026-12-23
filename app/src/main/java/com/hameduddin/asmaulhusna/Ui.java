package com.hameduddin.asmaulhusna;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small helpers for building screens in code, with the app's colours. */
public final class Ui {
    public final int bg, card, primary, accent, text, sub, divider;
    /**
     * Gold for text: the theme's gold, deepened on light themes until it reads at 4.5:1 or more on both the page
     * and the cards (WCAG AA for normal text). Fills keep the brighter gold.
     */
    public final int link;
    /** The edge of an option not selected: deepened until it shows at 3:1 on the page and cards (WCAG 1.4.11). */
    public final int outline;
    /**
     * One colour rule for controls across the app. Gold (the theme's accent) marks what does something when
     * tapped: main buttons (gold fill), minor buttons (gold outline and text), the Continue card. Green (the
     * theme's primary) marks what is selected or on: the chosen option, a section switch, the current card,
     * the list in use. White with a thin grey border is an option not selected. Text on a fill is white or
     * near-black, whichever reads better on it.
     */
    public int action() { return actionFill; }
    /** The gold of main buttons: on light themes deepened until white text reads at 4.5:1; light gold on dark ones. */
    private final int actionFill;
    public int selected() { return primary; }

    /** The colour, darkened on a light page (lightened on a dark one) until it has the given contrast on bg and card. */
    private int readable(int c, double target) {
        int out = c;
        for (int i = 0; i < 40 && (contrast(out, bg) < target || contrast(out, card) < target); i++) {
            float f = dark ? 1.06f : 0.94f;
            int r = Math.min(255, Math.round(((out >> 16) & 0xFF) * f + (dark ? 4 : 0)));
            int g = Math.min(255, Math.round(((out >> 8) & 0xFF) * f + (dark ? 4 : 0)));
            int b = Math.min(255, Math.round((out & 0xFF) * f + (dark ? 4 : 0)));
            out = 0xFF000000 | (r << 16) | (g << 8) | b;
        }
        return out;
    }

    private static int scale(int c, float f) {
        return 0xFF000000 | (Math.round(((c >> 16) & 0xFF) * f) << 16) | (Math.round(((c >> 8) & 0xFF) * f) << 8) | Math.round((c & 0xFF) * f);
    }

    public static double contrast(int a, int b) {
        double x = lum(a), y = lum(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    /** White or near-black, whichever has more contrast on the given fill. */
    public static int on(int fill) {
        double l = lum(fill);
        double withWhite = 1.05 / (l + 0.05), withDark = (l + 0.05) / (lum(0xFF1A1A1A) + 0.05);
        return withWhite >= withDark ? Color.WHITE : 0xFF1A1A1A;
    }

    private static double lum(int c) {
        double r = ch((c >> 16) & 0xFF), g = ch((c >> 8) & 0xFF), b = ch(c & 0xFF);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double ch(int v) {
        double x = v / 255.0;
        return x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
    }

    // One set of Arabic sizes (sp) used everywhere; the Text size setting scales them together.
    public static final float AR_DETAIL = 40, AR_CARD = 38, AR_QUIZ = 36, AR_INTRO_TITLE = 32,
            AR_GRID_3 = 26, AR_LIST = 22, AR_BODY = 22, AR_OPTION = 22, AR_GRID_9 = 20, AR_SAMPLE = 22;
    public final boolean dark;
    /** Multiplier for name text (the Text size setting). */
    public final float scale;
    private final Context ctx;
    private android.graphics.Typeface arabicFace;

    public Ui(Context c) {
        ctx = c;
        Prefs p = new Prefs(c);
        Theme t = p.theme();
        bg = t.bg; card = t.card; primary = t.primary; accent = t.accent;
        text = t.text; sub = t.sub; divider = t.divider; dark = t.dark;
        link = readable(accent, 4.5);
        int af = accent;
        for (int i = 0; !dark && i < 40 && contrast(af, Color.WHITE) < 4.5; i++) af = scale(af, 0.94f);
        actionFill = af;
        outline = readable(divider, 3.0);
        scale = p.textScale();
        int f = p.arabicFont();
        arabicFont = f;
        if (f > 0 && f < Theme.FONT_RES.length) {
            try { arabicFace = c.getResources().getFont(Theme.FONT_RES[f]); } catch (Exception ignored) { }
        }
    }

    /**
     * The Asma ul Husna logo: gold star with "Asma ul Husna" and "أسماء الله الحسنى".
     * stacked = star above the words (opening page); otherwise star beside them (menu, headers).
     */
    public LinearLayout logo(boolean stacked, float englishSp) {
        LinearLayout box = stacked ? column() : row();
        box.setLayoutDirection(View.LAYOUT_DIRECTION_LTR); // the logo is not mirrored in Arabic
        box.setGravity(Gravity.CENTER);
        android.widget.ImageView star = new android.widget.ImageView(ctx);
        star.setImageResource(R.drawable.logo_star);
        star.setColorFilter(accent);
        star.setContentDescription(null);
        int starPx = dp(stacked ? englishSp * 3.2f : englishSp * 2.6f);
        LinearLayout words = column();
        words.setGravity(stacked ? Gravity.CENTER_HORIZONTAL : Gravity.START);
        TextView en = new TextView(ctx);
        en.setText("Asma ul Husna");
        en.setTextSize(TypedValue.COMPLEX_UNIT_SP, englishSp);
        en.setTextColor(primary);
        en.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        en.setIncludeFontPadding(false);
        TextView ar = new TextView(ctx);
        ar.setText("أسماء الله الحسنى");
        ar.setTextSize(TypedValue.COMPLEX_UNIT_SP, englishSp * 1.1f);
        ar.setTextColor(accent);
        try { ar.setTypeface(ctx.getResources().getFont(R.font.naskh_bold)); } catch (Exception ignored) { }
        ar.setIncludeFontPadding(false);
        ar.setPadding(0, dp(englishSp * 0.3f), 0, dp(englishSp * 0.06f));
        words.addView(en); // the same logo in English and Arabic
        if (stacked) { en.setGravity(Gravity.CENTER); ar.setGravity(Gravity.CENTER); } // each line fills the width
        words.addView(ar);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(starPx, starPx);
        if (stacked) slp.bottomMargin = dp(englishSp * 0.8f); else slp.setMarginEnd(dp(englishSp * 0.7f));
        box.addView(star, slp);
        box.addView(words);
        return box;
    }

    /** The chosen Arabic font, or null for the phone default. */
    public android.graphics.Typeface arabicFace() { return arabicFace; }

    /**
     * Text mixing English and Arabic on one line ("Language · اللغة"). At the same point size Arabic letters
     * look smaller than Latin ones, and the phone's fallback Arabic font is taller, which pushes the line apart.
     * So each Arabic run is drawn in the app's Arabic font about 18% larger, and the line keeps the height of
     * the Latin text (fallback line spacing off). Common practice for bilingual Latin/Arabic interfaces.
     */
    public void bilingual(TextView tv) {
        CharSequence t = tv.getText();
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(t);
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("[\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF][\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF\\s]*")
                .matcher(t);
        while (m.find()) {
            sb.setSpan(new android.text.style.RelativeSizeSpan(1.18f), m.start(), m.end(), 0);
            if (arabicFace != null && Build.VERSION.SDK_INT >= 28) {
                sb.setSpan(new android.text.style.TypefaceSpan(arabicFace), m.start(), m.end(), 0);
            }
        }
        tv.setText(sb);
        tv.setIncludeFontPadding(false);
        if (Build.VERSION.SDK_INT >= 28) tv.setFallbackLineSpacing(false);
    }

    /** Arabic text in the chosen font, scaled by the Text size setting. */
    public TextView arabic(String s, float sp, int color) {
        TextView tv = name(s, sp, color, false);
        if (arabicFace != null) tv.setTypeface(arabicFace);
        // Arabic fonts carry tall built-in line spacing; trim it so gaps around Arabic match the rest.
        tv.setIncludeFontPadding(false);
        tv.setPadding(0, dp(4), 0, dp(2));
        return tv;
    }

    /** Font chosen for Arabic in the app (index into Theme.FONT_NAMES). */
    private int arabicFont = 0;

    /**
     * Line spacing for Arabic over several lines. Fonts differ a lot in built-in line height
     * (Nastaliq 2.5 em, Kufi 1.5 em), so each is scaled to about the same gap between lines.
     */
    public void arabicLines(TextView tv) { arabicLines(tv, arabicFont); }

    public void arabicLines(TextView tv, int font) {
        float em = Theme.FONT_LINE_EM[Math.max(0, Math.min(Theme.FONT_LINE_EM.length - 1, font))];
        // Vowelled Arabic needs about twice its size from one line to the next, so marks above and below
        // never crowd the next line; each font is scaled to that, whatever its own built-in line height.
        tv.setLineSpacing(0, Math.max(0.8f, Math.min(1.3f, ARABIC_LINE_EM / em)));
    }

    /*
     * Vertical rhythm, the same everywhere:
     *   lines of English: 1.3 × for body text (15 sp and up), 1.25 × for notes; 1.5 × for rows of tappable
     *   verse numbers (room for a finger); Arabic over several lines: about 2 em (arabicLines);
     *   space between parts: 4 dp from a heading to its text, 8 dp between related lines (a note, a source),
     *   12 dp between blocks (the Arabic and its translation).
     */
    public static final float LINE_BODY = 1.3f, LINE_SMALL = 1.25f, LINE_LINKS = 1.5f, ARABIC_LINE_EM = 2.0f;
    public static final int GAP_TIGHT = 4, GAP = 8, GAP_BLOCK = 12;

    /**
     * Puts one line of Arabic in a box of fixed height, centred, so that boxes holding different
     * fonts are the same size. Tall marks may draw just outside the box; nothing is cut off.
     */
    public View arabicBox(TextView tv, float sp) {
        android.widget.FrameLayout box = new android.widget.FrameLayout(ctx);
        box.setClipChildren(false);
        box.setClipToPadding(false);
        int h = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp * 1.9f, ctx.getResources().getDisplayMetrics()));
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        box.addView(tv, lp);
        box.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h));
        box.setMinimumHeight(h);
        return box;
    }

    /** Same, with an explicit font (for previews in Settings). */
    public TextView arabicIn(int font, String s, float sp, int color) {
        TextView tv = centered(s, sp, color, false);
        if (font > 0 && font < Theme.FONT_RES.length) {
            try { tv.setTypeface(ctx.getResources().getFont(Theme.FONT_RES[font])); } catch (Exception ignored) { }
        }
        return tv;
    }

    /** Colours the window and status/navigation bar icons to match the theme. */
    @SuppressWarnings("deprecation")
    public void applyWindow(android.app.Activity a) {
        android.view.Window w = a.getWindow();
        w.getDecorView().setBackgroundColor(bg);
        w.getDecorView().setLayoutDirection(L.dir());
        if (Build.VERSION.SDK_INT < 35) {
            w.setStatusBarColor(bg);
            w.setNavigationBarColor(bg);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                int mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                c.setSystemBarsAppearance(dark ? 0 : mask, mask);
            }
        } else {
            int f = 0;
            if (!dark) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            w.getDecorView().setSystemUiVisibility(f);
        }
    }

    /** Text for names (Arabic, transliteration, meaning), scaled by the Text size setting. */
    public TextView name(String s, float sp, int color, boolean bold) {
        TextView tv = centered(s, sp * scale, color, bold);
        return tv;
    }

    public int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                ctx.getResources().getDisplayMetrics()));
    }

    public TextView text(String s, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(L.t(s));
        // Arabic reads better a little larger than Latin text of the same size.
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, L.ar ? sp * 1.12f : sp);
        // Text long enough to run over several lines gets the standard spacing between its lines
        if (s != null && s.length() > 36) tv.setLineSpacing(0, sp >= 15 ? LINE_BODY : LINE_SMALL);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    public TextView centered(String s, float sp, int color, boolean bold) {
        TextView tv = text(s, sp, color, bold);
        tv.setGravity(Gravity.CENTER);
        return tv;
    }

    public GradientDrawable pill(int fill, int stroke, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(dp(stroke == accent ? 2 : 1), stroke);
        return g;
    }

    /*
     * Type scale used across the app (sp): 11 small labels in boxes · 13 notes and secondary lines ·
     * 14 controls (chips, switches, small buttons, search) · 15 body and big buttons · 16 row and section titles ·
     * 18 and 20 page and card headings · 24 to 28 a name shown large. Arabic is drawn 12% larger throughout.
     */

    /**
     * Standard heights, so controls side by side line up and do not change size when their label changes:
     * every choice, switch, setting, small button and search field is 44 dp; a main button is 52 dp.
     * Labels stay on one line (shortened with … if they must) instead of wrapping.
     */
    public static final int CONTROL_DP = 48, BUTTON_DP = 52;
    /** The space either side of a label in every button, choice and switch, so text never touches the edge. */
    public static final int PAD_H = 16;
    /** Choices sit three or four to a row, so they keep 12 dp either side, still clear of the edge. */
    public static final int PAD_CHOICE = 12;

    /** A choice or switch: 14 sp, bold only when selected, so the controls do not outweigh the content. */
    /** An option: green when selected, whatever colour the caller passes (kept so callers need not change). */
    public TextView chip(String label, boolean selected, int selectedColor, View.OnClickListener l) {
        selectedColor = selected();
        TextView c = centered(label, 14, selected ? on(selectedColor) : text, selected);
        c.setPadding(dp(PAD_CHOICE), dp(6), dp(PAD_CHOICE), dp(6));
        c.setMinHeight(dp(CONTROL_DP)); // comfortable touch target
        c.setSingleLine(true);
        c.setEllipsize(android.text.TextUtils.TruncateAt.END);
        c.setBackground(pill(selected ? selectedColor : card, selected ? 0 : outline, 22));
        c.setSelected(selected); // read out as "selected" by TalkBack
        buttonRole(c);
        c.setOnClickListener(l);
        return c;
    }

    /** Gives a button the width of its longest label, so it does not resize when its label changes. */
    public void widthFor(TextView tv, String... labels) {
        float w = 0;
        for (String l : labels) w = Math.max(w, tv.getPaint().measureText(L.t(l)));
        tv.setWidth((int) Math.ceil(w) + tv.getPaddingLeft() + tv.getPaddingRight() + dp(2));
    }

    /** Text size multiplier from both the app's Text size and the phone's own font size. */
    /**
     * A short screen for its text size (a small phone, or large text): pages with actions at the bottom
     * (Cards, Quiz) draw a more compact card so the actions stay on screen.
     */
    public boolean shortScreen() {
        android.content.res.Configuration c = ctx.getResources().getConfiguration();
        return c.screenHeightDp / Math.max(1f, c.fontScale * scale) < 720;
    }

    public float fit() {
        return Math.max(1f, scale * ctx.getResources().getConfiguration().fontScale);
    }

    public TextView smallButton(String label, View.OnClickListener l) {
        TextView b = centered(label, 14, link, true); // a minor action: gold text and outline, unlike an option
        b.setMinHeight(dp(CONTROL_DP));
        b.setSingleLine(true);
        b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.setPadding(dp(PAD_H), dp(8), dp(PAD_H), dp(8));
        b.setBackground(pill(card, link, 22));
        buttonRole(b);
        b.setOnClickListener(l);
        return b;
    }

    /**
     * A main button of lower emphasis (Material's outlined button): the same size as bigButton, gold outline
     * and text. Used beside a filled button, so each screen has one filled main action.
     */
    public TextView outlineButton(String label, View.OnClickListener l) {
        TextView b = centered(label, 15, link, true);
        b.setPadding(dp(PAD_H), dp(10), dp(PAD_H), dp(10));
        b.setMinHeight(dp(BUTTON_DP));
        b.setSingleLine(true);
        b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(card);
        g.setCornerRadius(dp(22));
        g.setStroke(dp(2), link);
        b.setBackground(g);
        buttonRole(b);
        b.setOnClickListener(l);
        b.setLayoutParams(margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 6));
        return b;
    }

    /** Screen readers say "button" for it (custom controls are TextViews). */
    public static void buttonRole(View v) {
        v.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(android.widget.Button.class.getName());
            }
        });
    }

    public TextView bigButton(String label, View.OnClickListener l) {
        TextView b = centered(label, 15, on(action()), true);
        b.setPadding(dp(PAD_H), dp(10), dp(PAD_H), dp(10));
        b.setMinHeight(dp(BUTTON_DP));
        b.setSingleLine(true);
        b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.setBackground(pill(action(), 0, 22));
        buttonRole(b);
        b.setOnClickListener(l);
        b.setLayoutParams(margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 6));
        return b;
    }

    public LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.setMargins(dp(4), dp(6), dp(4), dp(6));
        return lp;
    }

    public LinearLayout.LayoutParams margins(int width, int h, int v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(h), dp(v), dp(h), dp(v));
        return lp;
    }

    /** Lays views out in rows of perRow, equal widths, so nothing needs sideways scrolling. */
    public LinearLayout grid(java.util.List<? extends View> items, int perRow) {
        LinearLayout col = column();
        for (int i = 0; i < items.size(); i += perRow) {
            LinearLayout r = row();
            r.setGravity(Gravity.CENTER);
            r.setBaselineAligned(false);
            for (int k = 0; k < perRow; k++) {
                // An empty cell must be a Space: a plain View stretches to all the height it is offered.
                View v = i + k < items.size() ? items.get(i + k) : new android.widget.Space(ctx);
                // MATCH_PARENT makes every cell in a row as tall as the tallest one.
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
                lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                r.addView(v, lp);
            }
            col.addView(r);
        }
        return col;
    }

    public LinearLayout row() {
        LinearLayout r = new LinearLayout(ctx);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    /** Widest a page of reading gets on a large screen, in px: longer lines are harder to read. */
    public int readableWidth() { return dp(640); }

    /**
     * How many boxes fit across the screen at the same size as on a phone, so a bigger screen shows more
     * boxes rather than bigger ones. At least min; with fives, a multiple of five (easier to count).
     */
    public int columns(int boxDp, int min, boolean fives) {
        int w = ctx.getResources().getConfiguration().screenWidthDp - 24;
        int n = Math.max(min, w / boxDp);
        if (fives) n = Math.max(min, n - n % 5);
        return n;
    }

    public LinearLayout column() {
        LinearLayout c = new LinearLayout(ctx);
        c.setOrientation(LinearLayout.VERTICAL);
        return c;
    }

    /** Pads a full-screen root view so content clears the status and navigation bars. */
    public static void applyInsets(View root) { applyInsets(root, true); }

    /**
     * capWidth: on wide screens (tablets, unfolded foldables) keep the whole screen in a readable column.
     * The main screen passes false and caps each page itself, so grids can use the full width for more boxes.
     */
    public static void applyInsets(View root, boolean capWidth) {
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int screenDp = v.getResources().getConfiguration().screenWidthDp;
            int extra = capWidth && screenDp > 680 ? Math.round((screenDp - 640) / 2f
                    * v.getResources().getDisplayMetrics().density) : 0;
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left + extra, i.top, i.right + extra, i.bottom);
            } else {
                @SuppressWarnings("deprecation")
                int l = insets.getSystemWindowInsetLeft(), t = insets.getSystemWindowInsetTop(),
                        r = insets.getSystemWindowInsetRight(), b = insets.getSystemWindowInsetBottom();
                v.setPadding(l + extra, t, r + extra, b);
            }
            return insets;
        });
    }

    /**
     * Keeps a one-line label whole: if it does not fit (a large font size, a narrow phone), the text is made a
     * little smaller, down to minSp, before anything is cut. Follows later text changes too.
     */
    public static void fitOneLine(TextView t, float minSp) {
        final float base = t.getTextSize();
        final float min = minSp * t.getResources().getDisplayMetrics().scaledDensity;
        Runnable fit = () -> {
            int avail = t.getWidth() - t.getTotalPaddingLeft() - t.getTotalPaddingRight();
            if (avail <= 0) return;
            android.text.TextPaint p = new android.text.TextPaint(t.getPaint());
            p.setFakeBoldText(true); // part of the label may be bold: measure as if all of it were
            String s = t.getText().toString();
            float size = base;
            while (size > min) {
                p.setTextSize(size);
                if (p.measureText(s) <= avail) break;
                size -= 0.5f;
            }
            if (Math.abs(t.getTextSize() - size) > 0.1f) t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
        };
        t.addOnLayoutChangeListener((v, l, tp, r, b, ol, ot, or, ob) -> { if (r - l != or - ol) fit.run(); });
        t.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void afterTextChanged(android.text.Editable e) { t.post(fit); }
        });
        t.post(fit);
    }
}
