package com.hameduddin.asmaulhusna;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Settings for one widget, with a live preview. Opens when a widget is added, and again from the
 * widget's long-press menu ("Settings" / pencil) on Android 12 and newer. Changes apply at once.
 * Opened from the app with no widget id, it edits the default look for new widgets.
 */
public class WidgetConfigActivity extends Activity {

    public static Intent forDefaults(Context c) {
        return new Intent(c, WidgetConfigActivity.class);
    }

    public static Intent forWidget(Context c, int id) {
        return new Intent(c, WidgetConfigActivity.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
    }

    private Prefs prefs;
    private Ui ui;
    private int id;
    private int size;
    private Class<? extends NamesWidgetProvider> cls;
    private FrameLayout preview;
    private LinearLayout controls;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        ui = new Ui(this);
        ui.applyWindow(this);
        id = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            // Keep the widget even if the screen is closed without pressing Done.
            setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
            cls = NamesWidgetProvider.providerOf(this, id);
        } else {
            id = -1; // defaults
        }
        if (cls == null) cls = Widget9Provider.class;
        size = NamesWidgetProvider.sizeOf(cls);

        LinearLayout root = ui.column();
        root.setBackgroundColor(ui.bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        Ui.applyInsets(root);

        LinearLayout bar = ui.row();
        bar.setPadding(ui.dp(16), ui.dp(10), ui.dp(12), ui.dp(6));
        bar.addView(ui.text(id < 0 ? "Default widget look" : size + "-name widget", 18, ui.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(ui.smallButton("Done", v -> finish()));
        root.addView(bar);

        // Live preview on a neutral background (the real one shows your wallpaper)
        preview = new FrameLayout(this);
        preview.setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(8));
        preview.setBackgroundColor(ui.dark ? 0xFF2A2F2C : 0xFFD9D4C8);
        int ph = size == 3 ? 150 : size == 5 ? 260 : 290;
        root.addView(preview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(ph)));

        ScrollView scroll = new ScrollView(this);
        controls = ui.column();
        controls.setPadding(ui.dp(18), 0, ui.dp(18), ui.dp(24));
        scroll.addView(controls);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        refresh();
    }

    private void refresh() {
        // Preview
        preview.removeAllViews();
        try {
            RemoteViews rv = NamesWidgetProvider.build(this, AppWidgetManager.getInstance(this), id, size,
                    NamesWidgetProvider.layoutOf(size), cls);
            View v = rv.apply(this, preview);
            preview.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            View shield = new View(this); // the preview is for looking only
            shield.setClickable(true);
            preview.addView(shield, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (Exception e) {
            TextView t = ui.centered("Preview not available on this phone.", 13, ui.sub, false);
            t.setGravity(Gravity.CENTER);
            preview.addView(t);
        }
        // Apply to the real widget straight away
        if (id >= 0) NamesWidgetProvider.render(this, AppWidgetManager.getInstance(this), id, size,
                NamesWidgetProvider.layoutOf(size), cls);

        int scrollY = controls.getParent() instanceof ScrollView ? ((ScrollView) controls.getParent()).getScrollY() : 0;
        controls.removeAllViews();
        Theme current = prefs.widgetTheme(id);

        controls.addView(Pickers.title(ui, "Theme"));
        controls.addView(Pickers.themes(this, ui, prefs.widgetThemeIndex(id), true, i -> {
            prefs.setWidgetThemeIndex(id, i);
            refresh();
        }));

        controls.addView(Pickers.title(ui, "Transparency"));
        controls.addView(Pickers.percent(this, ui, "Background", prefs.widgetOpacity(id), v -> {
            prefs.setWidgetOpacity(id, v);
            refresh();
        }));
        controls.addView(Pickers.percent(this, ui, "Name cards", prefs.cardOpacity(id), v -> {
            prefs.setCardOpacity(id, v);
            refresh();
        }));

        controls.addView(Pickers.title(ui, "Text colour"));
        controls.addView(Pickers.note(ui, "Helpful when the background is see-through."));
        controls.addView(Pickers.colors(ui, "Arabic", prefs.widgetArabicColor(id), current, i -> {
            prefs.setWidgetArabicColor(id, i);
            refresh();
        }));
        controls.addView(Pickers.colors(ui, "Other text", prefs.widgetTextColor(id), current, i -> {
            prefs.setWidgetTextColor(id, i);
            refresh();
        }));

        controls.addView(Pickers.title(ui, "Move to the next set"));
        controls.addView(Pickers.choice(ui, new String[]{"Manually", "Daily", "Weekly"}, prefs.rotation(id), i -> {
            prefs.setRotation(id, i);
            refresh();
        }));

        controls.addView(Pickers.title(ui, "Test mode"));
        controls.addView(Pickers.choice(ui, new String[]{"Show meanings", "Hide meanings"},
                prefs.widgetHiddenSetting(id) ? 1 : 0, i -> {
                    prefs.setWidgetHiddenSetting(id, i == 1);
                    refresh();
                }));

        if (id < 0) {
            controls.addView(Pickers.note(ui, "\nThis is the look for widgets you add from now on. "
                    + "To change a widget that is already on your screen, long-press it and tap Settings, "
                    + "or use Settings → Widgets in the app."));
        }
        controls.addView(ui.bigButton("Done", v -> finish()));
        final int y = scrollY;
        controls.post(() -> ((ScrollView) controls.getParent()).scrollTo(0, y));
    }
}
