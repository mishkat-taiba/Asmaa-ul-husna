package com.hameduddin.asmaulhusna;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.time.LocalDate;

/**
 * Shared logic for the 3, 5 and 9 name widgets. The same widgets work on the home screen
 * and, on devices that support it, on the lock screen (widgetCategory keyguard).
 */
public abstract class NamesWidgetProvider extends AppWidgetProvider {

    static final String ACTION_NEXT = "com.hameduddin.asmaulhusna.NEXT";
    static final String ACTION_PREV = "com.hameduddin.asmaulhusna.PREV";
    static final String ACTION_TOGGLE = "com.hameduddin.asmaulhusna.TOGGLE";

    static final int[] CELL = {R.id.cell0, R.id.cell1, R.id.cell2, R.id.cell3, R.id.cell4,
            R.id.cell5, R.id.cell6, R.id.cell7, R.id.cell8};
    static final int[] AR = {R.id.ar0, R.id.ar1, R.id.ar2, R.id.ar3, R.id.ar4,
            R.id.ar5, R.id.ar6, R.id.ar7, R.id.ar8};
    static final int[] TR = {R.id.tr0, R.id.tr1, R.id.tr2, R.id.tr3, R.id.tr4,
            R.id.tr5, R.id.tr6, R.id.tr7, R.id.tr8};
    static final int[] EN = {R.id.en0, R.id.en1, R.id.en2, R.id.en3, R.id.en4,
            R.id.en5, R.id.en6, R.id.en7, R.id.en8};
    static final int[] NUM = {R.id.num0, R.id.num1, R.id.num2, R.id.num3, R.id.num4,
            R.id.num5, R.id.num6, R.id.num7, R.id.num8};
    static final int[] CBG = {R.id.cbg0, R.id.cbg1, R.id.cbg2, R.id.cbg3, R.id.cbg4,
            R.id.cbg5, R.id.cbg6, R.id.cbg7, R.id.cbg8};

    /** Base text sizes in sp for {number, Arabic, transliteration, meaning}, by widget size. */
    private static float[] baseSizes(int n) {
        if (n == 3) return new float[]{10, 26, 12, 11};
        if (n == 5) return new float[]{11, 22, 13, 11};
        return new float[]{10, 20, 11, 9};
    }

    /** Number of names this widget shows (3, 5 or 9). */
    abstract int size();

    abstract int layoutId();

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) {
            maybeRotate(ctx, id, size());
            render(ctx, mgr, id, size(), layoutId(), getClass());
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle options) {
        render(ctx, mgr, id, size(), layoutId(), getClass());
    }

    @Override
    public void onDeleted(Context ctx, int[] ids) {
        Prefs p = new Prefs(ctx);
        for (int id : ids) p.deleteWidget(id);
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        super.onReceive(ctx, intent);
        String action = intent.getAction();
        if (action == null) return;
        int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return;

        Prefs p = new Prefs(ctx);
        int n = size();
        switch (action) {
            case ACTION_NEXT:
                p.setWidgetStart(id, SetMath.nextSetCycling(p.widgetSetStart(id, n), n, p.rangeLen()));
                break;
            case ACTION_PREV:
                p.setWidgetStart(id, SetMath.prevSetCycling(p.widgetSetStart(id, n), n, p.rangeLen()));
                break;
            case ACTION_TOGGLE:
                p.setWidgetHidden(id, !p.widgetHidden(id));
                break;
            default:
                return;
        }
        render(ctx, AppWidgetManager.getInstance(ctx), id, n, layoutId(), getClass());
    }

    // ---------------------------------------------------------------------------------------

    /** Advances the widget by one set per elapsed day or week, if rotation is switched on. */
    static void maybeRotate(Context ctx, int id, int n) {
        Prefs p = new Prefs(ctx);
        int mode = p.rotation(id);
        long now = currentPeriod(mode);
        long last = p.widgetPeriod(id);
        if (mode != Prefs.ROTATE_OFF && last >= 0 && now > last) {
            long steps = Math.min(now - last, 400);
            int start = p.widgetSetStart(id, n);
            for (long k = 0; k < steps; k++) start = SetMath.nextSetCycling(start, n, p.rangeLen());
            p.setWidgetStart(id, start);
        }
        p.setWidgetPeriod(id, now);
    }

    static long currentPeriod(int mode) {
        return SetMath.period(LocalDate.now().toEpochDay(), mode == Prefs.ROTATE_WEEKLY);
    }

    static int wrap(int v, int len) {
        return SetMath.wrap(v, len);
    }

    static void render(Context ctx, AppWidgetManager mgr, int id, int n, int layout,
                       Class<? extends NamesWidgetProvider> cls) {
        mgr.updateAppWidget(id, build(ctx, mgr, id, n, layout, cls));
    }

    /** The widget's views. id < 0 builds a preview with the default settings (for the settings screen). */
    static RemoteViews build(Context ctx, AppWidgetManager mgr, int id, int n, int layout,
                             Class<? extends NamesWidgetProvider> cls) {
        Prefs p = new Prefs(ctx);
        int start = p.widgetSetStart(id, n);
        int count = SetMath.setLength(start, n, p.rangeLen()); // the last set can be shorter
        boolean hidden = p.widgetHiddenSetting(id);
        Theme t = p.widgetTheme(id);
        int arSel = p.widgetArabicColor(id), txSel = p.widgetTextColor(id);
        int arColor = arSel > 0 && arSel < Theme.COLORS.length ? Theme.COLORS[arSel] : t.primary;
        int textColor = txSel > 0 && txSel < Theme.COLORS.length ? Theme.COLORS[txSel] : t.text;
        int subColor = txSel > 0 ? (textColor & 0x00FFFFFF) | 0xCC000000 : t.sub;
        int accentColor = txSel > 0 ? textColor : t.accent;
        float scale = p.textScale();
        float[] sz = baseSizes(n);
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), layout);

        // When the widget is resized smaller, drop the transliteration first and keep Arabic and
        // meaning; only when it gets smaller still does the meaning go too.
        Bundle o = null;
        if (id >= 0) {
            try { o = mgr.getAppWidgetOptions(id); } catch (Exception ignored) { }
        }
        int h = o == null ? 0 : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        int[] dropTranslitBelow = {0, 0, 0, 120, 0, 230, 0, 0, 0, 260};
        int[] dropMeaningBelow = {0, 0, 0, 90, 0, 170, 0, 0, 0, 190};
        float fit = Math.max(1f, scale * ctx.getResources().getConfiguration().fontScale);
        boolean noMeaning = h > 0 && h < dropMeaningBelow[n] * fit;
        boolean noTranslit = !p.translitOn() || (h > 0 && h < dropTranslitBelow[n] * fit);

        // Colours and transparency
        rv.setInt(R.id.bg_image, "setColorFilter", t.bg);
        rv.setInt(R.id.bg_image, "setImageAlpha", p.widgetOpacity(id) * 255 / 100);
        rv.setTextColor(R.id.title, subColor);
        rv.setTextColor(R.id.btn_prev, accentColor);
        rv.setTextColor(R.id.btn_next, accentColor);
        rv.setTextColor(R.id.btn_toggle, accentColor);
        int cardAlpha = p.cardOpacity(id) * 255 / 100;

        int first = -1, last = -1;
        for (int i = 0; i < n; i++) {
            int v = SetMath.slot(i, n); // the box this name goes in: rows read right to left
            if (i >= count) { // empty place in a short last set
                rv.setViewVisibility(CELL[v], View.INVISIBLE);
                continue;
            }
            rv.setViewVisibility(CELL[v], View.VISIBLE);
            int idx = p.nameAt(start + i);
            if (i == 0) first = idx;
            last = idx;
            rv.setInt(CBG[v], "setColorFilter", t.card);
            rv.setInt(CBG[v], "setImageAlpha", cardAlpha);

            rv.setTextViewText(NUM[v], Names.num(idx));
            rv.setTextViewText(AR[v], Names.arabic(idx));
            rv.setTextViewText(TR[v], Names.translit(idx));
            rv.setTextViewText(EN[v], Names.meaning(idx));
            rv.setTextColor(NUM[v], accentColor);
            rv.setTextColor(AR[v], arColor);
            rv.setTextColor(TR[v], textColor);
            rv.setTextColor(EN[v], subColor);
            rv.setTextViewTextSize(NUM[v], TypedValue.COMPLEX_UNIT_SP, sz[0] * Math.min(scale, 1.2f));
            rv.setTextViewTextSize(AR[v], TypedValue.COMPLEX_UNIT_SP, sz[1] * scale);
            rv.setTextViewTextSize(TR[v], TypedValue.COMPLEX_UNIT_SP, sz[2] * scale);
            rv.setTextViewTextSize(EN[v], TypedValue.COMPLEX_UNIT_SP, sz[3] * scale);
            rv.setViewVisibility(TR[v], L.ar || noTranslit ? View.GONE : hidden ? View.INVISIBLE : View.VISIBLE);
            rv.setViewVisibility(EN[v], L.ar || noMeaning ? View.GONE : hidden ? View.INVISIBLE : View.VISIBLE);
            // Arabic has no meanings to hide, so Hide covers the names themselves.
            rv.setViewVisibility(AR[v], L.ar && hidden ? View.INVISIBLE : View.VISIBLE);
            // With the transliteration gone, the meaning can use two lines.
            rv.setInt(EN[v], "setMaxLines", noTranslit || n == 3 ? 2 : 1);

            // Tapping a name opens the app on the same set, with that name's details on top.
            Intent[] stack = {openSet(ctx, n, start), DetailActivity.intent(ctx, idx)};
            rv.setOnClickPendingIntent(CELL[v], PendingIntent.getActivities(ctx,
                    id * 100 + 20 + v, stack,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }

        // Tapping the title opens the same set without details.
        rv.setOnClickPendingIntent(R.id.title, PendingIntent.getActivity(ctx, id * 100 + 10,
                openSet(ctx, n, start), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));

        rv.setTextViewText(R.id.title, L.t("Names " + Names.span(first, last)));
        rv.setTextViewText(R.id.btn_toggle, L.ar ? (hidden ? "إظهار" : "إخفاء") : ctx.getString(hidden ? R.string.show : R.string.hide));
        rv.setOnClickPendingIntent(R.id.btn_next, action(ctx, cls, ACTION_NEXT, id, 1));
        rv.setOnClickPendingIntent(R.id.btn_prev, action(ctx, cls, ACTION_PREV, id, 2));
        rv.setOnClickPendingIntent(R.id.btn_toggle, action(ctx, cls, ACTION_TOGGLE, id, 3));
        return rv;
    }

    /** Size and layout for a placed widget, from which provider it belongs to. */
    static int sizeOf(Class<?> cls) {
        return cls == Widget3Provider.class ? 3 : cls == Widget5Provider.class ? 5 : 9;
    }

    static int layoutOf(int n) {
        return n == 3 ? R.layout.widget_3 : n == 5 ? R.layout.widget_5 : R.layout.widget_9;
    }

    @SuppressWarnings("unchecked")
    static Class<? extends NamesWidgetProvider> providerOf(Context ctx, int id) {
        android.appwidget.AppWidgetProviderInfo info = AppWidgetManager.getInstance(ctx).getAppWidgetInfo(id);
        if (info == null) return null;
        String c = info.provider.getClassName();
        if (c.endsWith("Widget3Provider")) return Widget3Provider.class;
        if (c.endsWith("Widget5Provider")) return Widget5Provider.class;
        if (c.endsWith("Widget9Provider")) return Widget9Provider.class;
        return null;
    }

    /** All placed widgets: {id, size}. */
    static java.util.List<int[]> placed(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        java.util.List<int[]> out = new java.util.ArrayList<>();
        Class<?>[] cls = {Widget3Provider.class, Widget5Provider.class, Widget9Provider.class};
        int[] sizes = {3, 5, 9};
        for (int k = 0; k < cls.length; k++) {
            for (int id : mgr.getAppWidgetIds(new ComponentName(ctx, cls[k]))) out.add(new int[]{id, sizes[k]});
        }
        return out;
    }

    private static Intent openSet(Context ctx, int n, int start) {
        return new Intent(ctx, MainActivity.class)
                .putExtra(MainActivity.EXTRA_SET_SIZE, n)
                .putExtra(MainActivity.EXTRA_SET_START, start)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
    }

    private static PendingIntent action(Context ctx, Class<?> cls, String action, int id, int code) {
        Intent i = new Intent(ctx, cls).setAction(action)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        return PendingIntent.getBroadcast(ctx, id * 100 + code, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Redraws every placed widget of all three sizes (called after settings change). */
    static void refreshAll(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        refresh(ctx, mgr, Widget3Provider.class, 3, R.layout.widget_3);
        refresh(ctx, mgr, Widget5Provider.class, 5, R.layout.widget_5);
        refresh(ctx, mgr, Widget9Provider.class, 9, R.layout.widget_9);
    }

    private static void refresh(Context ctx, AppWidgetManager mgr,
                                Class<? extends NamesWidgetProvider> cls, int n, int layout) {
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, cls));
        Prefs p = new Prefs(ctx);
        for (int id : ids) {
            p.setWidgetStart(id, p.widgetSetStart(id, n));
            maybeRotate(ctx, id, n);
            render(ctx, mgr, id, n, layout, cls);
        }
    }
}
