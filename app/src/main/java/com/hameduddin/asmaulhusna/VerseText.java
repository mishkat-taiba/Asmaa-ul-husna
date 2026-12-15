package com.hameduddin.asmaulhusna;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.SpannableStringBuilder;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Verses the app refers to (assets/verses.json): Arabic, and the English of Marmaduke Pickthall
 * (1930, public domain). A tap on a reference such as 2:255 opens the verse.
 */
final class VerseText {
    private VerseText() {}

    static final String CREDIT = "English: Marmaduke Pickthall, The Meaning of the Glorious Koran (1930).";
    private static final Pattern REF = Pattern.compile("\\b(\\d{1,3}):(\\d{1,3})(?:[–-](\\d{1,3}))?\\b");
    private static JSONObject root;

    private static synchronized JSONObject root(Activity a) {
        if (root != null) return root;
        try (InputStream in = a.getAssets().open("verses.json")) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            root = new JSONObject(out.toString("UTF-8"));
        } catch (Exception e) {
            root = new JSONObject();
        }
        return root;
    }

    private static JSONArray verse(Activity a, int s, int v) {
        JSONObject vs = root(a).optJSONObject("verses");
        return vs == null ? null : vs.optJSONArray(s + ":" + v);
    }

    static boolean has(Activity a, String ref) {
        Matcher m = REF.matcher(ref);
        return m.matches() && verse(a, Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))) != null;
    }

    /** Makes every verse reference in the text tappable. Call on a TextView before showing it. */
    static void linkify(Activity a, Ui ui, TextView tv, CharSequence text) {
        if (L.ar && text instanceof String) text = L.t((String) text);
        SpannableStringBuilder sb = new SpannableStringBuilder(text);
        Matcher m = REF.matcher(text);
        boolean any = false;
        while (m.find()) {
            final String ref = m.group();
            if (!has(a, m.group(1) + ":" + m.group(2))) continue;
            any = true;
            sb.setSpan(new ClickableSpan() {
                @Override public void onClick(View w) { show(a, ui, ref); }
                @Override public void updateDrawState(TextPaint ds) {
                    ds.setColor(ui.accent);
                    ds.setUnderlineText(true);
                }
            }, m.start(), m.end(), 0);
        }
        tv.setText(sb);
        if (any) {
            tv.setMovementMethod(LinkMovementMethod.getInstance());
            tv.setHighlightColor(Color.TRANSPARENT);
        }
    }

    /** Shows one verse, or a short run such as 59:22–24, in Arabic with the English. */
    static void show(Activity a, Ui ui, String ref) {
        Matcher m = REF.matcher(ref);
        if (!m.matches()) return;
        int s = Integer.parseInt(m.group(1)), from = Integer.parseInt(m.group(2));
        int to = m.group(3) != null ? Integer.parseInt(m.group(3)) : from;
        JSONArray surahs = root(a).optJSONArray("surahs");
        if (L.ar) surahs = root(a).optJSONArray("surahs_ar");
        String surah = surahs != null && s - 1 < surahs.length() ? surahs.optString(s - 1) : "";

        LinearLayout col = ui.column();
        col.setPadding(ui.dp(20), ui.dp(18), ui.dp(20), ui.dp(12));
        col.setBackground(ui.pill(ui.card, 0, 20));
        col.addView(ui.text("Surah " + surah + "  ·  " + ref, 15, ui.accent, true));
        for (int v = from; v <= to; v++) {
            JSONArray x = verse(a, s, v);
            if (x == null) continue;
            TextView ar = ui.arabic(x.optString(0) + " ﴿" + arabicNumber(v) + "﴾", Ui.AR_BODY, ui.primary);
            ui.arabicLines(ar);
            ar.setPadding(0, ui.dp(12), 0, ui.dp(8));
            ar.setTextIsSelectable(true);
            col.addView(ar);
            if (L.ar) continue; // Arabic only
            TextView en = ui.text((to > from ? "(" + v + ") " : "") + x.optString(1), 16 * ui.scale, ui.text, false);
            en.setLineSpacing(0, Ui.LINE_SMALL);
            en.setTextIsSelectable(true);
            col.addView(en);
        }
        if (!L.ar) {
            TextView credit = ui.text(CREDIT, 11, ui.sub, false);
            credit.setPadding(0, ui.dp(12), 0, 0);
            col.addView(credit);
        }
        ScrollView scroll = new ScrollView(a);
        scroll.addView(col);

        AlertDialog d = new AlertDialog.Builder(a).setView(scroll).create();
        TextView close = ui.smallButton("Close", v -> d.dismiss());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = ui.dp(14);
        col.addView(close, lp);
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            d.getWindow().getDecorView().setLayoutDirection(L.dir());
        }
        col.setLayoutDirection(L.dir());
        d.show();
    }

    private static String arabicNumber(int n) {
        String s = String.valueOf(n);
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) b.append((char) ('٠' + (c - '0')));
        return b.toString();
    }
}
