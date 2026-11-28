package com.hameduddin.asmaulhusna;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Random;

/**
 * Main screen with five tabs: Sets (the same grid as the widgets), Cards (flashcards), Quiz,
 * All (with search) and More (introduction, names by need, progress, settings).
 * Built in code, so there are no layout files to keep in sync.
 */
public class MainActivity extends Activity implements AudioPlayer.Listener {

    /** Sent by the widgets so the app opens on the same names. */
    public static final String EXTRA_SET_SIZE = "set_size";
    public static final String EXTRA_SET_START = "set_start";

    private static final int TAB_SETS = 0, TAB_CARDS = 1, TAB_QUIZ = 2, TAB_LIST = 3, TAB_MORE = 4;
    /** Pages inside the More tab. */
    private static final int PAGE_MENU = 0, PAGE_INTRO = 1, PAGE_GROUPS = 2, PAGE_GROUP = 3,
            PAGE_PROGRESS = 4, PAGE_SETTINGS = 5;
    private static final int REQ_NOTIFY = 7;

    private Prefs prefs;
    private Ui ui;
    private FrameLayout content;
    private TextView subtitle;
    private TextView pageTitle;
    private LinearLayout drawer;
    private View scrim;
    private boolean drawerOpen;
    /** Set size from a widget tap, used until the user leaves the Sets page; 0 = use Settings. */
    private int widgetSetSize;
    private int tab = TAB_SETS;
    private int morePage = PAGE_MENU;
    private int groupIndex = 0;
    private String query = "";
    private QuizPage quiz;
    private Object backCallback; // OnBackInvokedCallback on Android 13+

    // Flashcard state
    private boolean revealed = false;
    private int[] order = null; // shuffled order within the set, or null for natural order

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        ui = new Ui(this);
        ui.applyWindow(this);

        // Layout: a top bar with the menu button, the page, and a slide-in menu on top.
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(ui.bg);
        frame.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        Ui.applyInsets(frame);

        LinearLayout root = ui.column();
        LinearLayout bar = ui.row();
        bar.setPadding(ui.dp(8), ui.dp(6), ui.dp(12), ui.dp(2));
        TextView menuButton = ui.centered("\u2630", 24, ui.primary, false);
        menuButton.setContentDescription("Menu");
        menuButton.setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4));
        menuButton.setOnClickListener(v -> openDrawer(true));
        bar.addView(menuButton);
        pageTitle = ui.text("", 18, ui.text, true);
        pageTitle.setPadding(ui.dp(6), 0, 0, 0);
        bar.addView(pageTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView mark = ui.arabic("أَسْمَاءُ اللّٰهِ الْحُسْنَى", 18 / ui.scale, ui.primary);
        bar.addView(mark);
        root.addView(bar);
        subtitle = ui.text("", 12, ui.sub, false);
        subtitle.setPadding(ui.dp(20), 0, ui.dp(20), ui.dp(6));
        root.addView(subtitle);

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        frame.addView(root, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        scrim = new View(this);
        scrim.setBackgroundColor(0x66000000);
        scrim.setVisibility(View.GONE);
        scrim.setOnClickListener(v -> openDrawer(false));
        frame.addView(scrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        drawer = buildDrawer();
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(ui.dp(290), ViewGroup.LayoutParams.MATCH_PARENT);
        dlp.gravity = Gravity.START;
        drawer.setVisibility(View.GONE);
        frame.addView(drawer, dlp);
        setContentView(frame);

        quiz = new QuizPage(this, () -> showTab(TAB_QUIZ));
        int keepTab = savedInstanceState != null ? savedInstanceState.getInt("tab", -1)
                : getIntent().getIntExtra("tab", -1);
        if (keepTab >= 0) {
            morePage = savedInstanceState != null ? savedInstanceState.getInt("page", PAGE_MENU)
                    : getIntent().getIntExtra("page", PAGE_MENU);
            groupIndex = savedInstanceState != null ? savedInstanceState.getInt("group", 0) : 0;
            getIntent().removeExtra("tab");
            getIntent().removeExtra("page");
            showTab(keepTab);
        } else if (!handleIntent(getIntent())) {
            if (!prefs.introSeen()) {
                prefs.setIntroSeen();
                showMore(PAGE_INTRO);
            } else {
                showTab(TAB_SETS);
            }
        }
    }

    private static final String[] MENU_LABELS = {"Sets", "Flashcards", "Quiz", "All names",
            "Introduction", "Names by need", "My progress", "Settings"};

    private LinearLayout buildDrawer() {
        LinearLayout d = ui.column();
        d.setBackgroundColor(ui.card);
        d.setElevation(ui.dp(12));
        d.setPadding(ui.dp(8), ui.dp(16), ui.dp(8), ui.dp(16));
        d.setClickable(true); // taps on empty space don't fall through to the page
        TextView head = ui.arabic("أَسْمَاءُ اللّٰهِ الْحُسْنَى", 26 / ui.scale, ui.primary);
        head.setPadding(0, ui.dp(8), 0, ui.dp(16));
        d.addView(head);
        for (int i = 0; i < MENU_LABELS.length; i++) {
            final int item = i;
            if (i == 4) {
                View line = new View(this);
                line.setBackgroundColor(ui.divider);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(1));
                lp.setMargins(ui.dp(12), ui.dp(8), ui.dp(12), ui.dp(8));
                d.addView(line, lp);
            }
            TextView t = ui.text(MENU_LABELS[i], 17, ui.text, false);
            t.setPadding(ui.dp(16), ui.dp(13), ui.dp(16), ui.dp(13));
            t.setTag(i);
            t.setOnClickListener(v -> { openDrawer(false); goToMenuItem(item); });
            d.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        return d;
    }

    private void goToMenuItem(int item) {
        switch (item) {
            case 0: showTab(TAB_SETS); break;
            case 1: showTab(TAB_CARDS); break;
            case 2: showTab(TAB_QUIZ); break;
            case 3: showTab(TAB_LIST); break;
            case 4: showMore(PAGE_INTRO); break;
            case 5: showMore(PAGE_GROUPS); break;
            case 6: showMore(PAGE_PROGRESS); break;
            default: showMore(PAGE_SETTINGS); break;
        }
    }

    private int currentMenuItem() {
        if (tab == TAB_MORE) {
            switch (morePage) {
                case PAGE_INTRO: return 4;
                case PAGE_GROUPS: case PAGE_GROUP: return 5;
                case PAGE_PROGRESS: return 6;
                default: return 7;
            }
        }
        return tab; // TAB_SETS..TAB_LIST are 0..3
    }

    private void openDrawer(boolean open) {
        if (open == drawerOpen) return;
        drawerOpen = open;
        int w = ui.dp(290);
        if (open) {
            for (int i = 0; i < drawer.getChildCount(); i++) {
                View c = drawer.getChildAt(i);
                if (c.getTag() instanceof Integer) {
                    boolean sel = (Integer) c.getTag() == currentMenuItem();
                    ((TextView) c).setTextColor(sel ? ui.primary : ui.text);
                    ((TextView) c).setTypeface(sel ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
                    c.setBackground(sel ? ui.pill((ui.primary & 0x00FFFFFF) | 0x1A000000, 0, 12) : null);
                }
            }
            drawer.setVisibility(View.VISIBLE);
            scrim.setVisibility(View.VISIBLE);
            drawer.setTranslationX(-w);
            scrim.setAlpha(0f);
            drawer.animate().translationX(0).setDuration(180).start();
            scrim.animate().alpha(1f).setDuration(180).start();
        } else {
            drawer.animate().translationX(-w).setDuration(160).withEndAction(() -> drawer.setVisibility(View.GONE)).start();
            scrim.animate().alpha(0f).setDuration(160).withEndAction(() -> scrim.setVisibility(View.GONE)).start();
        }
        updateBackHandling();
    }

    private void showMore(int page) {
        morePage = page;
        showTab(TAB_MORE);
    }

    /** Back closes the menu, goes up from a group to the list of groups, else returns to Sets. On Sets it leaves the app. */
    private boolean goBackInMore() {
        if (drawerOpen) { openDrawer(false); return true; }
        if (tab == TAB_MORE && morePage == PAGE_GROUP) { showMore(PAGE_GROUPS); return true; }
        if (tab != TAB_SETS) { showTab(TAB_SETS); return true; }
        return false;
    }

    private void updateBackHandling() {
        boolean wantBack = drawerOpen || tab != TAB_SETS;
        if (Build.VERSION.SDK_INT >= 33) {
            android.window.OnBackInvokedDispatcher d = getOnBackInvokedDispatcher();
            if (wantBack && backCallback == null) {
                android.window.OnBackInvokedCallback cb = this::goBackInMore;
                d.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
                backCallback = cb;
            } else if (!wantBack && backCallback != null) {
                d.unregisterOnBackInvokedCallback((android.window.OnBackInvokedCallback) backCallback);
                backCallback = null;
            }
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        // Used before Android 13 only; newer versions use the callback above.
        if (!goBackInMore()) super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
        out.putInt("page", morePage);
        out.putInt("group", groupIndex);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        NamesWidgetProvider.refreshAll(this);
        AudioPlayer.get(this).setListener(this);
        Content.refreshFromWeb(this, null);
        DailyNotifier.schedule(this);
        showTab(tab);
    }

    @Override
    protected void onPause() {
        super.onPause();
        AudioPlayer.get(this).setListener(null);
    }

    @Override
    public void onPlaybackChanged(boolean playing, int nameIndex) {
        if (tab == TAB_SETS) showTab(TAB_SETS);
    }

    /** Opens the same set the widget was showing. */
    private boolean handleIntent(Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_SET_SIZE)) return false;
        int size = intent.getIntExtra(EXTRA_SET_SIZE, 9);
        widgetSetSize = (size == 3 || size == 5 || size == 9) ? size : 0; // just for this visit
        prefs.setGridStart(intent.getIntExtra(EXTRA_SET_START, 0));
        intent.removeExtra(EXTRA_SET_SIZE);
        showTab(TAB_SETS);
        return true;
    }

    private void showTab(int t) {
        // Keep the scroll position when redrawing the same page (e.g. after changing a setting).
        int keepScroll = 0;
        if (t == tab && content.getChildCount() > 0 && content.getChildAt(0) instanceof ScrollView) {
            keepScroll = content.getChildAt(0).getScrollY();
        }
        tab = t;
        if (t != TAB_SETS) widgetSetSize = 0;
        pageTitle.setText(t == TAB_MORE && morePage == PAGE_GROUP ? "Names by need" : MENU_LABELS[currentMenuItem()]);
        content.removeAllViews();
        View page;
        if (t == TAB_SETS) page = buildSets();
        else if (t == TAB_CARDS) page = buildCards();
        else if (t == TAB_QUIZ) page = quiz.build(ui);
        else if (t == TAB_LIST) page = buildList();
        else page = buildMore();
        content.addView(page);
        if (keepScroll > 0) {
            final int y = keepScroll;
            page.post(() -> page.scrollTo(0, y));
        }
        updateBackHandling();
        subtitle.setText("Class range: " + Names.label(prefs.rangeFrom()) + " to " + Names.label(prefs.rangeTo())
                + "  ·  " + prefs.rangeLen() + " names");
    }

    private void openDetail(int idx) {
        startActivity(DetailActivity.intent(this, idx));
    }

    private ScrollView scrollColumn(LinearLayout col, int hPad) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        col.setPadding(ui.dp(hPad), ui.dp(4), ui.dp(hPad), ui.dp(24));
        scroll.addView(col);
        return scroll;
    }

    private View sizeChooser(int current, java.util.function.IntConsumer onPick) {
        LinearLayout row = ui.row();
        row.addView(ui.text("Names per set", 14, ui.sub, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        for (int size : new int[]{3, 5, 9}) {
            TextView chip = ui.chip(String.valueOf(size), size == current, ui.accent, v -> onPick.accept(size));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ui.dp(52), ui.dp(40));
            lp.setMargins(ui.dp(6), 0, 0, 0);
            row.addView(chip, lp);
        }
        return row;
    }

    // ================================ Introduction ================================

    private View buildIntro() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 18);
        org.json.JSONObject in = Content.intro(this);

        String title = in == null ? "Al-Asma ul-Husna" : in.optString("title", "Al-Asma ul-Husna");
        String sub = in == null ? "The Most Beautiful Names of Allah" : in.optString("subtitle", "");
        col.addView(ui.centered(title, 22, ui.primary, true));
        if (!sub.isEmpty()) col.addView(ui.centered(sub, 15, ui.sub, false));

        org.json.JSONArray sections = in == null ? null : in.optJSONArray("sections");
        for (int i = 0; sections != null && i < sections.length(); i++) {
            org.json.JSONObject sec = sections.optJSONObject(i);
            if (sec == null) continue;
            LinearLayout c = ui.column();
            c.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
            c.setBackground(ui.pill(ui.card, ui.divider, 16));
            String heading = sec.optString("heading", "");
            String arabic = sec.optString("arabic", "");
            String text = sec.optString("text", "");
            String ref = sec.optString("reference", "");
            if (!heading.isEmpty()) {
                TextView h = ui.text(heading, 16, ui.accent, true);
                h.setPadding(0, 0, 0, ui.dp(6));
                c.addView(h);
            }
            if (!arabic.isEmpty()) {
                TextView ar = ui.arabic(arabic, 28, ui.primary);
                ar.setLineSpacing(0, 1.3f);
                ar.setPadding(0, ui.dp(4), 0, ui.dp(8));
                c.addView(ar);
            }
            if (!text.isEmpty()) {
                TextView tv = ui.text(text, 16 * ui.scale, ui.text, false);
                tv.setLineSpacing(0, 1.35f);
                c.addView(tv);
            }
            if (!ref.isEmpty()) {
                TextView r = ui.text(ref, 13, ui.sub, false);
                r.setTypeface(android.graphics.Typeface.defaultFromStyle(android.graphics.Typeface.ITALIC));
                r.setPadding(0, ui.dp(6), 0, 0);
                c.addView(r);
            }
            col.addView(c, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));
        }
        col.addView(ui.bigButton("Begin with the Names", v -> showTab(TAB_SETS)));
        return scroll;
    }

    // ================================ Sets (same grid as widgets) ================================

    private View buildSets() {
        int n = widgetSetSize > 0 ? widgetSetSize : prefs.gridSize();
        int len = prefs.rangeLen();
        int start = NamesWidgetProvider.wrap(prefs.gridStart(), len);
        boolean hidden = prefs.gridHidden();
        int playing = AudioPlayer.get(this).currentIndex();

        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 14);


        int[] names = new int[n];
        for (int i = 0; i < n; i++) names[i] = prefs.nameAt(start + i);

        // Navigation row, laid out like the widget header
        LinearLayout nav = ui.row();
        nav.setPadding(0, ui.dp(12), 0, ui.dp(6));
        nav.addView(ui.smallButton("‹", v -> {
            prefs.setGridStart(NamesWidgetProvider.wrap(start - n, len));
            showTab(TAB_SETS);
        }));
        nav.addView(ui.centered(Names.span(names[0], names[n - 1]), 15, ui.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        nav.addView(ui.chip(hidden ? "Show" : "Hide", hidden, ui.accent, v -> {
            prefs.setGridHidden(!hidden);
            showTab(TAB_SETS);
        }));
        LinearLayout.LayoutParams nextLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nextLp.setMargins(ui.dp(6), 0, 0, 0);
        nav.addView(ui.smallButton("›", v -> {
            prefs.setGridStart(NamesWidgetProvider.wrap(start + n, len));
            showTab(TAB_SETS);
        }), nextLp);
        col.addView(nav);

        // The grid
        if (n == 5) {
            for (int idx : names) col.addView(listTile(idx, hidden, idx == playing),
                    ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 4));
        } else {
            int perRow = 3;
            float arSize = n == 3 ? 30 : 22;
            for (int r = 0; r < n / perRow; r++) {
                LinearLayout row = ui.row();
                for (int c = 0; c < perRow; c++) {
                    int idx = names[r * perRow + c];
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
                    lp.setMargins(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
                    row.addView(gridTile(idx, arSize, n == 3, hidden, idx == playing), lp);
                }
                col.addView(row);
            }
        }

        TextView hint = ui.centered("Tap a name for its details", 13, ui.sub, false);
        hint.setPadding(0, ui.dp(8), 0, ui.dp(8));
        col.addView(hint);

        View listen = audioBar(names, "Listen to this set");
        if (listen != null) col.addView(listen);
        return scroll;
    }

    private View gridTile(int idx, float arSize, boolean roomy, boolean hidden, boolean playing) {
        LinearLayout t = ui.column();
        t.setGravity(Gravity.CENTER);
        t.setPadding(ui.dp(6), ui.dp(roomy ? 18 : 10), ui.dp(6), ui.dp(roomy ? 18 : 10));
        t.setBackground(ui.pill(ui.card, playing ? ui.accent : ui.divider, 16));
        t.addView(ui.centered(Names.num(idx), 11, ui.accent, true));
        TextView ar = ui.arabic(Names.arabic(idx), arSize, ui.primary);
        ar.setPadding(0, ui.dp(4), 0, ui.dp(4));
        t.addView(ar);
        TextView tr = ui.name(Names.translit(idx), roomy ? 14 : 12, ui.text, true);
        TextView en = ui.name(Names.meaning(idx), roomy ? 13 : 11, ui.sub, false);
        if (!roomy) { en.setMaxLines(2); }
        tr.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
        en.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
        t.addView(tr);
        t.addView(en);
        t.setOnClickListener(v -> openDetail(idx));
        return t;
    }

    private View listTile(int idx, boolean hidden, boolean playing) {
        LinearLayout row = ui.row();
        row.setPadding(ui.dp(12), ui.dp(12), ui.dp(14), ui.dp(12));
        row.setBackground(ui.pill(ui.card, playing ? ui.accent : ui.divider, 16));
        row.addView(ui.text(Names.num(idx), 13, ui.accent, true),
                new LinearLayout.LayoutParams(ui.dp(32), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout mid = ui.column();
        TextView tr = ui.text(Names.translit(idx), 16 * ui.scale, ui.text, true);
        TextView en = ui.text(Names.meaning(idx), 13 * ui.scale, ui.sub, false);
        tr.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
        en.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
        mid.addView(tr);
        mid.addView(en);
        row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView ar = ui.arabic(Names.arabic(idx), 28, ui.primary);
        ar.setPadding(ui.dp(8), 0, 0, 0);
        row.addView(ar);
        row.setOnClickListener(v -> openDetail(idx));
        return row;
    }

    /** Small "listen" button for a group of names; null when none of them has a recording yet. */
    private View audioBar(int[] names, String playLabel) {
        boolean any = false;
        for (int idx : names) if (AudioPlayer.hasAudio(this, idx)) { any = true; break; }
        if (!any) return null;
        AudioPlayer player = AudioPlayer.get(this);
        String label = player.isPlaying() ? "\u25A0\uFE0E Stop" : "\u25B6\uFE0E " + playLabel;
        TextView b = ui.smallButton(label, v -> {
            if (player.isPlaying()) player.stop();
            else player.play(names, 1);
            showTab(tab);
        });
        b.setLayoutParams(ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 6));
        return b;
    }

    // ================================ Flashcards ================================

    private int setCount() {
        int n = prefs.cardSetSize();
        return (prefs.rangeLen() + n - 1) / n;
    }

    private int cardsInCurrentSet() {
        int n = prefs.cardSetSize();
        int remaining = prefs.rangeLen() - prefs.cardSetStart();
        return Math.max(1, Math.min(n, remaining));
    }

    /** Offset (within the class range) of the card currently shown. */
    private int currentOffset() {
        int pos = prefs.cardInSet();
        int inSet = order != null ? order[pos] : pos;
        return prefs.cardSetStart() + Math.min(inSet, prefs.cardSetSize() - 1);
    }

    private void jumpCardsTo(int idx) {
        if (!prefs.inRange(idx)) return;
        int n = prefs.cardSetSize();
        int off = idx - prefs.rangeFrom();
        prefs.setCardSetStart((off / n) * n);
        prefs.setCardInSet(off % n);
        order = null;
        revealed = false;
    }

    private void moveSet(int delta) {
        int n = prefs.cardSetSize();
        int sets = setCount();
        int s = prefs.cardSetStart() / n;
        s = ((s + delta) % sets + sets) % sets;
        prefs.setCardSetStart(s * n);
        prefs.setCardInSet(0);
        order = null;
        revealed = false;
    }

    private void moveCard(int delta) {
        int pos = prefs.cardInSet() + delta;
        if (pos >= cardsInCurrentSet()) { moveSet(1); return; }
        if (pos < 0) { moveSet(-1); prefs.setCardInSet(cardsInCurrentSet() - 1); return; }
        prefs.setCardInSet(pos);
        revealed = false;
    }

    private View buildCards() {
        int n = prefs.cardSetSize();
        if (prefs.cardSetStart() >= prefs.rangeLen() || prefs.cardSetStart() % n != 0) {
            prefs.setCardSetStart(0);
            prefs.setCardInSet(0);
            order = null;
        }
        if (prefs.cardInSet() >= cardsInCurrentSet()) prefs.setCardInSet(0);
        if (order != null && order.length != cardsInCurrentSet()) order = null;

        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);


        // Set navigation
        int firstName = prefs.nameAt(prefs.cardSetStart());
        int lastName = prefs.nameAt(prefs.cardSetStart() + cardsInCurrentSet() - 1);
        LinearLayout setRow = ui.row();
        setRow.setPadding(0, ui.dp(12), 0, ui.dp(8));
        setRow.addView(ui.smallButton("‹ Set", v -> { moveSet(-1); showTab(TAB_CARDS); }));
        setRow.addView(ui.centered("Set " + (prefs.cardSetStart() / n + 1) + " of " + setCount()
                        + "\n" + Names.span(firstName, lastName), 14, ui.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        setRow.addView(ui.smallButton("Set ›", v -> { moveSet(1); showTab(TAB_CARDS); }));
        col.addView(setRow);

        // Card chips: jump within the set
        java.util.List<View> chips = new java.util.ArrayList<>();
        for (int pos = 0; pos < cardsInCurrentSet(); pos++) {
            final int p = pos;
            int inSet = order != null ? order[pos] : pos;
            int idx = prefs.nameAt(prefs.cardSetStart() + inSet);
            TextView chip = ui.chip(idx == 0 ? "\u0627\u0644\u0644\u0647" : Names.num(idx), pos == prefs.cardInSet(), ui.primary,
                    v -> { prefs.setCardInSet(p); revealed = false; showTab(TAB_CARDS); });
            chip.setPadding(0, ui.dp(8), 0, ui.dp(8));
            chips.add(chip);
        }
        col.addView(ui.grid(chips, chips.size() <= 5 ? chips.size() : 5));

        // The card
        int idx = prefs.nameAt(currentOffset());
        LinearLayout card = ui.column();
        card.setGravity(Gravity.CENTER);
        card.setPadding(ui.dp(18), ui.dp(24), ui.dp(18), ui.dp(24));
        card.setMinimumHeight(ui.dp(320));
        card.setBackground(ui.pill(ui.card, ui.divider, 24));
        card.setElevation(ui.dp(2));
        card.addView(ui.centered(Names.position(idx), 13, ui.accent, true));
        TextView ar = ui.arabic(Names.arabic(idx), 52, ui.primary);
        ar.setPadding(0, ui.dp(18), 0, ui.dp(18));
        ar.setLineSpacing(0, 1.15f);
        card.addView(ar);
        if (revealed) {
            card.addView(ui.name(Names.translit(idx), 26, ui.text, true));
            TextView en = ui.name(Names.meaning(idx), 19, ui.sub, false);
            en.setPadding(0, ui.dp(6), 0, 0);
            card.addView(en);
        } else {
            card.addView(ui.centered("Tap to reveal  ·  swipe for next", 14, ui.sub, false));
        }

        GestureDetector gd = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onSingleTapUp(MotionEvent e) {
                revealed = !revealed;
                showTab(TAB_CARDS);
                return true;
            }
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null) return false;
                float dx = e2.getX() - e1.getX();
                if (Math.abs(dx) < ui.dp(60) || Math.abs(dx) < Math.abs(e2.getY() - e1.getY())) return false;
                moveCard(dx < 0 ? 1 : -1);
                showTab(TAB_CARDS);
                return true;
            }
        });
        card.setOnTouchListener((v, e) -> {
            boolean handled = gd.onTouchEvent(e);
            if (e.getAction() == MotionEvent.ACTION_UP) v.performClick();
            return handled;
        });
        col.addView(card, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 12));

        LinearLayout ctl = ui.row();
        ctl.addView(ui.bigButton("‹ Prev", v -> { moveCard(-1); showTab(TAB_CARDS); }), ui.weight());
        ctl.addView(ui.bigButton(order == null ? "Shuffle" : "In order", v -> {
            order = order == null ? shuffled(cardsInCurrentSet()) : null;
            prefs.setCardInSet(0);
            revealed = false;
            showTab(TAB_CARDS);
        }), ui.weight());
        ctl.addView(ui.bigButton("Next ›", v -> { moveCard(1); showTab(TAB_CARDS); }), ui.weight());
        col.addView(ctl);
        col.addView(ui.smallButton("Open details for this name", v -> openDetail(idx)),
                ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 8));
        return scroll;
    }

    private int[] shuffled(int count) {
        int[] a = new int[count];
        for (int i = 0; i < count; i++) a[i] = i;
        Random r = new Random();
        for (int i = count - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = a[i]; a[i] = a[j]; a[j] = t;
        }
        return a;
    }

    // ================================ All 99 ================================

    private View buildList() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);

        android.widget.EditText search = new android.widget.EditText(this);
        search.setHint("Search: name, meaning, Arabic or number");
        search.setSingleLine(true);
        search.setTextColor(ui.text);
        search.setHintTextColor(ui.sub);
        search.setText(query);
        search.setPadding(ui.dp(14), ui.dp(10), ui.dp(14), ui.dp(10));
        search.setBackground(ui.pill(ui.card, ui.divider, 22));
        col.addView(search, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));

        LinearLayout results = ui.column();
        col.addView(results);
        fillList(results);
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void afterTextChanged(android.text.Editable e) {
                query = e.toString();
                fillList(results);
            }
        });

        TextView src = ui.centered("Sequence follows the class handout. Faded names are outside your class range. ✓ = learned in the quiz.",
                12, ui.sub, false);
        src.setPadding(0, ui.dp(12), 0, 0);
        col.addView(src);
        return scroll;
    }

    private void fillList(LinearLayout results) {
        results.removeAllViews();
        Mastery m = prefs.mastery();
        int shown = 0;
        for (int i = 0; i < Names.count(); i++) {
            if (!Search.matches(i, query)) continue;
            View row = listTile(i, false, false);
            row.setAlpha(prefs.inRange(i) ? 1f : 0.5f);
            if (m.known(i) && row instanceof LinearLayout) {
                TextView num = (TextView) ((LinearLayout) row).getChildAt(0);
                num.setText(Names.num(i) + (i == 0 ? "✓" : " ✓"));
            }
            results.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 4));
            shown++;
        }
        if (shown == 0) {
            TextView none = ui.centered("No names match.", 15, ui.sub, false);
            none.setPadding(0, ui.dp(24), 0, ui.dp(24));
            results.addView(none);
        }
    }

    // ================================ More tab ================================

    private View buildMore() {
        switch (morePage) {
            case PAGE_INTRO: return buildIntro();
            case PAGE_GROUPS: return buildGroups();
            case PAGE_GROUP: return buildGroup();
            case PAGE_PROGRESS: return buildProgress();
            case PAGE_SETTINGS: return buildSettings();
            default: return buildSettings();
        }
    }

    private View backLink() {
        TextView b = ui.smallButton("‹ Names by need", v -> goBackInMore());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, ui.dp(8));
        b.setLayoutParams(lp);
        return b;
    }

    // ---- Names by need ----

    private int[] groupNames(org.json.JSONObject g) {
        org.json.JSONArray arr = g.optJSONArray("names");
        java.util.List<Integer> ok = new java.util.ArrayList<>();
        for (int k = 0; arr != null && k < arr.length(); k++) {
            int n = arr.optInt(k, -1);
            if (n >= 0 && n < Names.count()) ok.add(n);
        }
        int[] out = new int[ok.size()];
        for (int k = 0; k < out.length; k++) out[k] = ok.get(k);
        return out;
    }

    private View buildGroups() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        col.addView(ui.text("Names by need", 20, ui.primary, true));
        TextView intro = ui.text("\"To Allah belong the most beautiful names, so call upon Him by them.\" (7:180) "
                + "Tap a group to see its names.", 14, ui.sub, false);
        intro.setPadding(0, ui.dp(4), 0, ui.dp(8));
        col.addView(intro);
        org.json.JSONArray groups = Content.groups(this);
        for (int i = 0; groups != null && i < groups.length(); i++) {
            org.json.JSONObject g = groups.optJSONObject(i);
            if (g == null) continue;
            final int gi = i;
            int[] names = groupNames(g);
            LinearLayout c = ui.column();
            c.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
            c.setBackground(ui.pill(ui.card, ui.divider, 16));
            c.addView(ui.text(g.optString("title", ""), 17, ui.primary, true));
            String note = g.optString("note", "");
            if (!note.isEmpty()) c.addView(ui.text(note, 14, ui.sub, false));
            StringBuilder preview = new StringBuilder();
            for (int k = 0; k < names.length && k < 4; k++) {
                if (k > 0) preview.append("  ·  ");
                preview.append(Names.translit(names[k]));
            }
            if (names.length > 4) preview.append("  …");
            TextView pv = ui.text(preview.toString(), 13, ui.accent, false);
            pv.setPadding(0, ui.dp(6), 0, 0);
            c.addView(pv);
            c.setOnClickListener(v -> { groupIndex = gi; showMore(PAGE_GROUP); });
            col.addView(c, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 5));
        }
        if (groups == null || groups.length() == 0) col.addView(ui.text("No groups added yet.", 15, ui.sub, false));
        return scroll;
    }

    private View buildGroup() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        col.addView(backLink());
        org.json.JSONArray groups = Content.groups(this);
        org.json.JSONObject g = groups == null ? null : groups.optJSONObject(groupIndex);
        if (g == null) {
            col.addView(ui.text("This group is no longer available.", 15, ui.sub, false));
            return scroll;
        }
        col.addView(ui.text(g.optString("title", ""), 20, ui.primary, true));
        String note = g.optString("note", "");
        if (!note.isEmpty()) {
            TextView n = ui.text(note, 14, ui.sub, false);
            n.setPadding(0, ui.dp(4), 0, ui.dp(8));
            col.addView(n);
        }
        int[] names = groupNames(g);
        int playing = AudioPlayer.get(this).currentIndex();
        for (int idx : names) col.addView(listTile(idx, false, idx == playing),
                ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 4));
        View listen = names.length > 0 ? audioBar(names, "Listen to these names") : null;
        if (listen != null) col.addView(listen);
        return scroll;
    }

    // ---- Progress and milestones ----

    private View buildProgress() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        Mastery m = prefs.mastery();
        int knownAll = m.knownCount(0, Names.count() - 1);
        int knownRange = m.knownCount(prefs.rangeFrom(), prefs.rangeTo());

        col.addView(ui.text("My progress", 20, ui.primary, true));
        col.addView(progressBar("Class range", knownRange, prefs.rangeLen()));
        col.addView(progressBar("All names", knownAll, Names.count()));
        TextView answered = ui.text(prefs.answered() + " quiz questions answered", 14, ui.sub, false);
        answered.setPadding(0, ui.dp(4), 0, ui.dp(8));
        col.addView(answered);

        // Grid of all names, coloured by level. Tap for details.
        TextView key = ui.text("Each square is a name: empty = new, light = practising, full = learned.", 13, ui.sub, false);
        key.setPadding(0, ui.dp(8), 0, ui.dp(4));
        col.addView(key);
        int perRow = 10;
        for (int r = 0; r * perRow < Names.count(); r++) {
            LinearLayout row = ui.row();
            for (int c = 0; c < perRow; c++) {
                int idx = r * perRow + c;
                TextView sq = ui.centered(idx < Names.count() ? (idx == 0 ? "ﷲ" : String.valueOf(idx)) : "", 11, ui.text, false);
                if (idx < Names.count()) {
                    int lvl = m.level(idx);
                    int fill = lvl >= Mastery.KNOWN ? ui.primary : lvl > 0 ? (ui.accent & 0x00FFFFFF) | 0x55000000 : ui.card;
                    sq.setTextColor(lvl >= Mastery.KNOWN ? (ui.dark ? Color.BLACK : Color.WHITE) : ui.text);
                    sq.setBackground(ui.pill(fill, ui.divider, 6));
                    sq.setOnClickListener(v -> openDetail(idx));
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ui.dp(32), 1);
                lp.setMargins(ui.dp(2), ui.dp(2), ui.dp(2), ui.dp(2));
                row.addView(sq, lp);
            }
            col.addView(row);
        }

        col.addView(ui.text("Milestones", 17, ui.primary, true), ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 14));
        int kr = Milestones.reached(Milestones.KNOWN_STEPS, knownAll);
        for (int i = 0; i < Milestones.KNOWN_LABELS.length; i++) col.addView(milestone(Milestones.KNOWN_LABELS[i], i < kr));
        int ar = Milestones.reached(Milestones.ANSWER_STEPS, prefs.answered());
        for (int i = 0; i < Milestones.ANSWER_LABELS.length; i++) col.addView(milestone(Milestones.ANSWER_LABELS[i], i < ar));

        col.addView(ui.bigButton("Practise in the quiz", v -> showTab(TAB_QUIZ)));
        TextView reset = ui.smallButton("Reset my progress", v -> new android.app.AlertDialog.Builder(this)
                .setTitle("Reset progress?")
                .setMessage("This clears all quiz levels and milestones on this phone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reset", (d, w) -> {
                    Mastery fresh = prefs.mastery();
                    fresh.reset();
                    prefs.setMastery(fresh);
                    prefs.setAnswered(0);
                    showMore(PAGE_PROGRESS);
                })
                .show());
        col.addView(reset, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 10));
        return scroll;
    }

    private View progressBar(String label, int value, int total) {
        LinearLayout c = ui.column();
        c.setPadding(0, ui.dp(8), 0, 0);
        c.addView(ui.text(label + ": " + value + " of " + total + " learned", 14, ui.text, true));
        LinearLayout bar = ui.row();
        bar.setBackground(ui.pill(ui.card, ui.divider, 8));
        TextView fillV = new TextView(this);
        fillV.setBackground(ui.pill(ui.primary, 0, 8));
        TextView rest = new TextView(this);
        float frac = total == 0 ? 0 : Math.min(1f, value / (float) total);
        bar.addView(fillV, new LinearLayout.LayoutParams(0, ui.dp(12), frac));
        bar.addView(rest, new LinearLayout.LayoutParams(0, ui.dp(12), 1f - frac));
        c.addView(bar, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 4));
        return c;
    }

    private View milestone(String label, boolean done) {
        TextView t = ui.text((done ? "✓  " : "○  ") + label, 15, done ? ui.primary : ui.sub, done);
        t.setPadding(0, ui.dp(4), 0, ui.dp(4));
        return t;
    }

    // ================================ Settings ================================

    private TextView sectionTitle(String s) {
        TextView tv = ui.text(s, 18, ui.primary, true);
        tv.setPadding(0, ui.dp(22), 0, ui.dp(4));
        return tv;
    }

    private TextView body(String s) {
        TextView tv = ui.text(s, 14, ui.sub, false);
        tv.setLineSpacing(0, 1.2f);
        tv.setPadding(0, 0, 0, ui.dp(8));
        return tv;
    }

    private View buildSettings() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 20);

        // ---- Names per set ----
        col.addView(sectionTitle("Names per set"));
        col.addView(body("Used on the Sets page and in Flashcards. Each widget keeps its own size, and tapping a widget opens the same size."));
        col.addView(sizeChooser(prefs.gridSize(), size -> {
            prefs.setGridSize(size);
            prefs.setCardSetStart(0);
            prefs.setCardInSet(0);
            order = null;
            showMore(PAGE_SETTINGS);
        }));

        // ---- Name of the day ----
        col.addView(sectionTitle("Name of the day"));
        col.addView(body("A daily notification with one name from your class range. It may arrive a few minutes after the time you choose."));
        LinearLayout dailyRow = ui.row();
        android.widget.Switch daily = new android.widget.Switch(this);
        daily.setText("Daily notification");
        daily.setTextColor(ui.text);
        daily.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        daily.setChecked(prefs.dailyOn() && DailyNotifier.canNotify(this));
        daily.setOnCheckedChangeListener((b, on) -> setDaily(on));
        dailyRow.addView(daily, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        int t = prefs.dailyTime();
        dailyRow.addView(ui.smallButton(String.format(java.util.Locale.US, "%02d:%02d", t / 60, t % 60), v ->
                new android.app.TimePickerDialog(this, (tp, h, min) -> {
                    prefs.setDailyTime(h * 60 + min);
                    DailyNotifier.schedule(this);
                    showMore(PAGE_SETTINGS);
                }, t / 60, t % 60, android.text.format.DateFormat.is24HourFormat(this)).show()));
        col.addView(dailyRow);

        // ---- Appearance ----
        col.addView(sectionTitle("Colour theme"));
        col.addView(themeChooser(prefs.themeIndex(), false, i -> {
            prefs.setThemeIndex(i);
            NamesWidgetProvider.refreshAll(this);
            recreateKeepingTab();
        }));

        col.addView(sectionTitle("Widget theme"));
        col.addView(body("Use a different theme on the widgets, for example a dark one for the lock screen."));
        col.addView(themeChooser(prefs.widgetThemeIndex(), true, i -> {
            prefs.setWidgetThemeIndex(i);
            NamesWidgetProvider.refreshAll(this);
            showMore(PAGE_SETTINGS);
        }));

        col.addView(sectionTitle("Widget transparency"));
        col.addView(opacitySlider("Background", prefs.widgetOpacity(), prefs::setWidgetOpacity));
        col.addView(opacitySlider("Name cards", prefs.cardOpacity(), prefs::setCardOpacity));
        col.addView(body("At 0% the wallpaper shows through. Pick a dark widget theme on dark wallpapers so the text stays readable."));

        col.addView(sectionTitle("Arabic font"));
        col.addView(body("Used in the app. Widgets always use the phone's own Arabic font, because Android does not let widgets use other fonts."));
        java.util.List<View> fontItems = new java.util.ArrayList<>();
        for (int i = 0; i < Theme.FONT_NAMES.length; i++) {
            final int k = i;
            boolean sel = i == prefs.arabicFont();
            LinearLayout sw = ui.column();
            sw.setGravity(Gravity.CENTER);
            sw.setPadding(ui.dp(4), ui.dp(6), ui.dp(4), ui.dp(8));
            sw.setBackground(ui.pill(ui.card, sel ? ui.accent : ui.divider, 14));
            sw.addView(ui.arabicIn(i, "الرَّحْمَٰنُ", 26, ui.primary));
            sw.addView(ui.centered(Theme.FONT_NAMES[i], 12, sel ? ui.accent : ui.sub, true));
            sw.setOnClickListener(v -> { prefs.setArabicFont(k); recreateKeepingTab(); });
            fontItems.add(sw);
        }
        col.addView(ui.grid(fontItems, 3));

        col.addView(sectionTitle("Widget text colour"));
        col.addView(body("Useful when the widget background is see-through. Theme uses the widget theme's colours."));
        col.addView(colorChooser("Arabic", prefs.widgetArabicColor(), i -> {
            prefs.setWidgetArabicColor(i);
            NamesWidgetProvider.refreshAll(this);
            showMore(PAGE_SETTINGS);
        }));
        col.addView(colorChooser("Other text", prefs.widgetTextColor(), i -> {
            prefs.setWidgetTextColor(i);
            NamesWidgetProvider.refreshAll(this);
            showMore(PAGE_SETTINGS);
        }));

        col.addView(sectionTitle("Text size"));
        col.addView(body("Changes the names in the app and on the widgets. To resize a widget, long-press it and drag its edges; it hides meanings, then transliterations, when it gets small."));
        LinearLayout sizes = ui.row();
        for (int i = 0; i < Theme.TEXT_SCALE_LABELS.length; i++) {
            final int k = i;
            sizes.addView(ui.chip(Theme.TEXT_SCALE_LABELS[i], i == prefs.textScaleIndex(), ui.accent, v -> {
                prefs.setTextScaleIndex(k);
                NamesWidgetProvider.refreshAll(this);
                recreateKeepingTab();
            }), ui.weight());
        }
        col.addView(sizes);

        col.addView(sectionTitle("Class range"));
        col.addView(body("Choose the names covered in class so far. Sets, cards and widgets cycle only through these."));
        String[] labels = new String[Names.count()];
        for (int i = 0; i < labels.length; i++) labels[i] = i == 0 ? "Allah" : i + "  " + Names.translit(i);
        NumberPicker from = picker(labels, prefs.rangeFrom());
        NumberPicker to = picker(labels, prefs.rangeTo());
        LinearLayout pickers = ui.row();
        pickers.addView(labelled("From", from), ui.weight());
        pickers.addView(labelled("To", to), ui.weight());
        col.addView(pickers);
        col.addView(ui.bigButton("Apply range", v -> {
            prefs.setRange(from.getValue(), to.getValue());
            prefs.setCardSetStart(0);
            prefs.setCardInSet(0);
            prefs.setGridStart(0);
            order = null;
            NamesWidgetProvider.refreshAll(this);
            showMore(PAGE_SETTINGS);
            Toast.makeText(this, "Range saved. Widgets updated.", Toast.LENGTH_SHORT).show();
        }));

        col.addView(sectionTitle("Widget rotation"));
        col.addView(body("Widgets move to the next set automatically. You can always tap ‹ and › on the widget."));
        RadioGroup rg = new RadioGroup(this);
        String[] opts = {"Off (manual only)", "Daily", "Weekly (each Sunday)"};
        for (int i = 0; i < opts.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(opts[i]);
            rb.setTextColor(ui.text);
            rb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            rb.setId(View.generateViewId());
            rg.addView(rb);
            if (i == prefs.rotation()) rb.setChecked(true);
            final int mode = i;
            rb.setOnCheckedChangeListener((b, checked) -> {
                if (checked) {
                    prefs.setRotation(mode);
                    NamesWidgetProvider.refreshAll(this);
                }
            });
        }
        col.addView(rg);

        CheckBox hide = new CheckBox(this);
        hide.setText("New widgets start in test mode (meanings hidden)");
        hide.setTextColor(ui.text);
        hide.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        hide.setChecked(prefs.hideByDefault());
        hide.setOnCheckedChangeListener((b, c) -> prefs.setHideByDefault(c));
        col.addView(hide, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 8));

        col.addView(sectionTitle("Add a widget"));
        col.addView(body("Tap a button and confirm to place the widget on your home screen. "
                + "Tapping a name on the widget opens the same set here, with that name's details."));
        col.addView(ui.bigButton("Add 3-name widget", v -> pinWidget(Widget3Provider.class)));
        col.addView(ui.bigButton("Add 5-name widget", v -> pinWidget(Widget5Provider.class)));
        col.addView(ui.bigButton("Add 9-name widget", v -> pinWidget(Widget9Provider.class)));

        col.addView(sectionTitle("Lock screen"));
        col.addView(body("On phones with Android 16 lock screen widgets (for example recent Pixel updates): "
                + "on the lock screen, open the widget area, tap Edit or Customize, then add Asma ul Husna.\n\n"
                + "On Samsung Galaxy phones, lock screen widgets are limited to apps Samsung allows. "
                + "If Asma ul Husna is not offered there, use the home screen widget."));
        return scroll;
    }

    private void setDaily(boolean on) {
        if (on && !DailyNotifier.canNotify(this) && Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
            return; // continues in onRequestPermissionsResult
        }
        prefs.setDailyOn(on);
        DailyNotifier.schedule(this);
        if (on) Toast.makeText(this, "Name of the day is on.", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code != REQ_NOTIFY) return;
        boolean granted = results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
        prefs.setDailyOn(granted);
        DailyNotifier.schedule(this);
        if (!granted) Toast.makeText(this, "Notifications are blocked. Allow them in the phone's Settings → Apps → Asma ul Husna.",
                Toast.LENGTH_LONG).show();
        showMore(PAGE_SETTINGS);
    }

    private void recreateKeepingTab() {
        getIntent().putExtra("tab", tab);
        getIntent().putExtra("page", morePage);
        recreate();
    }

    /** Row of theme swatches. withSame adds a "Same as app" option (value -1). */
    private View themeChooser(int current, boolean withSame, java.util.function.IntConsumer onPick) {
        java.util.List<View> items = new java.util.ArrayList<>();
        if (withSame) items.add(ui.chip("Same as app", current < 0, ui.accent, v -> onPick.accept(-1)));
        for (int i = 0; i < Theme.ALL.length; i++) {
            final int k = i;
            Theme t = Theme.ALL[i];
            boolean sel = i == current;
            LinearLayout sw = ui.column();
            sw.setGravity(Gravity.CENTER);
            sw.setPadding(ui.dp(4), ui.dp(8), ui.dp(4), ui.dp(8));
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setColor(t.bg);
            g.setCornerRadius(ui.dp(14));
            g.setStroke(ui.dp(sel ? 3 : 1), sel ? ui.accent : ui.divider);
            sw.setBackground(g);
            TextView ar = ui.centered("\u0627\u0644\u0644\u0647", 20, t.primary, false);
            sw.addView(ar);
            sw.addView(ui.centered(t.name, 12, t.accent, true));
            sw.setOnClickListener(v -> onPick.accept(k));
            items.add(sw);
        }
        return ui.grid(items, 3);
    }

    private View colorChooser(String label, int current, java.util.function.IntConsumer onPick) {
        LinearLayout wrap = ui.column();
        TextView l = ui.text(label, 14, ui.text, true);
        l.setPadding(0, ui.dp(6), 0, ui.dp(2));
        wrap.addView(l);
        java.util.List<View> items = new java.util.ArrayList<>();
        for (int i = 0; i < Theme.COLORS.length; i++) {
            final int k = i;
            boolean sel = i == current;
            LinearLayout sw = ui.column();
            sw.setGravity(Gravity.CENTER);
            sw.setPadding(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
            TextView dot = new TextView(this);
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            if (i == 0) {
                g.setColors(new int[]{prefs.widgetTheme().primary, prefs.widgetTheme().bg});
            } else {
                g.setColor(Theme.COLORS[i]);
            }
            g.setStroke(ui.dp(sel ? 3 : 1), sel ? ui.accent : ui.divider);
            dot.setBackground(g);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ui.dp(34), ui.dp(34));
            dlp.gravity = Gravity.CENTER_HORIZONTAL;
            sw.addView(dot, dlp);
            sw.addView(ui.centered(Theme.COLOR_NAMES[i], 11, sel ? ui.accent : ui.sub, sel));
            sw.setOnClickListener(v -> onPick.accept(k));
            items.add(sw);
        }
        wrap.addView(ui.grid(items, 5));
        return wrap;
    }


    private View opacitySlider(String label, int value, java.util.function.IntConsumer onSave) {
        LinearLayout row = ui.row();
        TextView name = ui.text(label, 14, ui.text, false);
        row.addView(name, new LinearLayout.LayoutParams(ui.dp(100), ViewGroup.LayoutParams.WRAP_CONTENT));
        android.widget.SeekBar bar = new android.widget.SeekBar(this);
        bar.setMax(10);
        bar.setProgress(Math.round(value / 10f));
        TextView pct = ui.text(value + "%", 14, ui.sub, true);
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar b, int p, boolean user) {
                pct.setText((p * 10) + "%");
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar b) { }
            @Override public void onStopTrackingTouch(android.widget.SeekBar b) {
                onSave.accept(b.getProgress() * 10);
                NamesWidgetProvider.refreshAll(MainActivity.this);
            }
        });
        row.addView(bar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(pct, new LinearLayout.LayoutParams(ui.dp(48), ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private void pinWidget(Class<?> cls) {
        AppWidgetManager mgr = getSystemService(AppWidgetManager.class);
        if (mgr != null && mgr.isRequestPinAppWidgetSupported()) {
            mgr.requestPinAppWidget(new ComponentName(this, cls), null, null);
        } else {
            Toast.makeText(this, "Long-press an empty spot on your home screen, tap Widgets, then find Asma ul Husna.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private NumberPicker picker(String[] labels, int value) {
        NumberPicker p = new NumberPicker(this);
        p.setMinValue(0);
        p.setMaxValue(labels.length - 1);
        p.setDisplayedValues(labels);
        p.setValue(value);
        p.setWrapSelectorWheel(false);
        p.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        return p;
    }

    private LinearLayout labelled(String label, View v) {
        LinearLayout c = ui.column();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(ui.centered(label, 13, ui.sub, true));
        c.addView(v);
        return c;
    }
}
