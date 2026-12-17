package com.hameduddin.asmaulhusna;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Settings controls shared by the app's Settings and the widget settings screen. */
final class Pickers {
    private Pickers() {}

    /** Theme swatches, three per row. withSame adds "Same as app" (value -1). */
    static View themes(Activity a, Ui ui, int current, boolean withSame, IntConsumer onPick) {
        List<View> items = new ArrayList<>();
        if (withSame) {
            TextView same = ui.chip("Same as app", current < 0, ui.accent, v -> onPick.accept(-1));
            same.setPadding(ui.dp(4), ui.dp(18), ui.dp(4), ui.dp(18));
            items.add(same);
        }
        for (int i : Theme.ORDER) {
            final int k = i;
            Theme t = Theme.ALL[i];
            boolean sel = i == current;
            LinearLayout sw = ui.column();
            sw.setGravity(Gravity.CENTER);
            sw.setPadding(ui.dp(4), ui.dp(8), ui.dp(4), ui.dp(8));
            GradientDrawable g = new GradientDrawable();
            g.setColor(t.bg);
            g.setCornerRadius(ui.dp(14));
            g.setStroke(ui.dp(sel ? 3 : 1), sel ? ui.selected() : ui.divider);
            sw.setBackground(g);
            sw.addView(ui.centered("الله", 20, t.primary, false));
            sw.addView(ui.centered(t.name, 13, Ui.contrast(t.accent, t.bg) >= 4.5 ? t.accent : t.text, true)); // readable on its own colour
            sw.setOnClickListener(v -> onPick.accept(k));
            items.add(sw);
        }
        return ui.grid(items, 3);
    }

    /** Colour dots, five per row. Index 0 = the theme's own colours (shown using preview). */
    static View colors(Ui ui, String label, int current, Theme preview, IntConsumer onPick) {
        LinearLayout wrap = ui.column();
        TextView l = ui.text(label, 14, ui.text, true);
        l.setPadding(0, ui.dp(6), 0, ui.dp(2));
        wrap.addView(l);
        List<View> items = new ArrayList<>();
        for (int i = 0; i < Theme.COLORS.length; i++) {
            final int k = i;
            boolean sel = i == current;
            LinearLayout sw = ui.column();
            sw.setGravity(Gravity.CENTER);
            sw.setPadding(ui.dp(2), ui.dp(4), ui.dp(2), ui.dp(4));
            View dot = new View(wrap.getContext());
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            if (i == 0) g.setColors(new int[]{preview.primary, preview.bg});
            else g.setColor(Theme.COLORS[i]);
            g.setStroke(ui.dp(sel ? 3 : 1), sel ? ui.selected() : ui.divider);
            dot.setBackground(g);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ui.dp(32), ui.dp(32));
            dlp.gravity = Gravity.CENTER_HORIZONTAL;
            sw.addView(dot, dlp);
            sw.addView(ui.centered(Theme.COLOR_NAMES[i], 11, sel ? ui.selected() : ui.sub, sel));
            sw.setOnClickListener(v -> onPick.accept(k));
            items.add(sw);
        }
        wrap.addView(ui.grid(items, 5));
        return wrap;
    }

    /** 0–100% slider in steps of 10. onChange runs when the finger lifts. */
    static View percent(Activity a, Ui ui, String label, int value, IntConsumer onChange) {
        LinearLayout row = ui.row();
        row.addView(ui.text(label, 14, ui.text, false), new LinearLayout.LayoutParams(ui.dp(104), ViewGroup.LayoutParams.WRAP_CONTENT));
        SeekBar bar = new SeekBar(a);
        bar.setMax(10);
        bar.setProgress(Math.round(value / 10f));
        TextView pct = ui.text(value + "%", 14, ui.sub, true);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int p, boolean user) { pct.setText((p * 10) + "%"); }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { onChange.accept(b.getProgress() * 10); }
        });
        row.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(pct, new LinearLayout.LayoutParams(ui.dp(48), ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    /** A row of equal buttons, one selected. */
    static View choice(Ui ui, String[] labels, int current, IntConsumer onPick) {
        List<View> items = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            final int k = i;
            TextView c = ui.chip(labels[i], i == current, ui.accent, v -> onPick.accept(k));
            c.setPadding(ui.dp(4), ui.dp(10), ui.dp(4), ui.dp(10));
            items.add(c);
        }
        return ui.grid(items, labels.length);
    }

    /**
     * Two settings in one button: it shows the one in use, and a tap switches to the other.
     * Used in place of two side-by-side buttons wherever a setting has only two states.
     */
    static TextView toggle(Ui ui, String[] labels, int current, IntConsumer onPick) {
        return toggle(ui, null, labels, current, onPick);
    }

    /**
     * A setting with two states in one button. With a caption, the button reads as the setting and its
     * value ("On a miss" over "Vibrate"), so it is clear what the value is about. A tap switches the value.
     */
    static TextView toggle(Ui ui, String caption, String[] labels, int current, IntConsumer onPick) {
        TextView t = ui.chip("", false, ui.accent, v -> onPick.accept(1 - current));
        String value = L.t(labels[current]);
        if (caption == null) {
            t.setText("⇆ " + value);
        } else {
            // One line, the same 48 dp as every other control: "Names: Hidden", the setting in grey, its value bold
            String cap = L.t(caption);
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder("⇆ " + cap + ": " + value);
            int c0 = 2, c1 = c0 + cap.length() + 1;
            sb.setSpan(new android.text.style.ForegroundColorSpan(ui.sub), c0, c1, 0);
            sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), c1, sb.length(), 0);
            t.setText(sb);
        }
        t.setSingleLine(true);
        // If a phone is too narrow for the whole label, shorten the setting's name, never its value
        if (caption != null) t.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        t.setContentDescription((caption == null ? "" : L.t(caption) + ": ") + value);
        t.setPadding(ui.dp(Ui.PAD_CHOICE), ui.dp(8), ui.dp(Ui.PAD_CHOICE), ui.dp(8));
        Ui.fitOneLine(t, 11); // smaller text before a cut name
        return t;
    }

    static TextView title(Ui ui, String s) {
        TextView tv = ui.text(s, 16, ui.primary, true);
        tv.setPadding(0, ui.dp(18), 0, ui.dp(4));
        return tv;
    }

    static TextView note(Ui ui, String s) {
        TextView tv = ui.text(s, 14, ui.sub, false);
        tv.setLineSpacing(0, Ui.LINE_SMALL);
        tv.setPadding(0, 0, 0, ui.dp(6));
        return tv;
    }
}
