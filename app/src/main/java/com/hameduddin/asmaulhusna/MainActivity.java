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

    private static final int TAB_SETS = 0, TAB_CARDS = 1, TAB_QUIZ = 2, TAB_LIST = 3, TAB_MORE = 4, TAB_RECITE = 5, TAB_HOME = 6;
    /** Pages inside the More tab. */
    private static final int PAGE_MENU = 0, PAGE_INTRO = 1, PAGE_GROUPS = 2, PAGE_GROUP = 3,
            PAGE_PROGRESS = 4, PAGE_SETTINGS = 5,
            PAGE_S_CLASS = 6, PAGE_S_LOOK = 7, PAGE_S_WIDGETS = 8, PAGE_S_DAILY = 9, PAGE_S_ABOUT = 10, PAGE_S_LISTS = 11,
            PAGE_COMBOS = 12, PAGE_COMBO = 13, PAGE_THEME = 14, PAGE_PASSAGES = 15, PAGE_DESCS = 16, PAGE_WELCOME = 17, PAGE_S_BACKUP = 18, PAGE_S_LISTPICK = 19;
    private int introPage = 0;
    /** First run: 0 = set up (language, names at a time, list), 1 = where to start. */
    private int welcomeStep = 0;
    private String shownKey = "";
    /** Set when the user navigates (menu, back, links) so the next page opens at the top. */
    private boolean navigating;
    private static final int REQ_NOTIFY = 7;
    static final int REQ_MIC = 8;

    private Prefs prefs;
    private Ui ui;
    private FrameLayout content;
    private TextView pageTitle;
    private android.widget.ImageView menuButton;   // the back arrow on pages reached from another page
    private LinearLayout nav;                      // the bottom bar
    private static final boolean drawerOpen = false;
    /** Set size from a widget tap, used until the user leaves the Sets page; 0 = use Settings. */
    private int widgetSetSize;
    private int tab = TAB_SETS;
    private int morePage = PAGE_MENU;
    private int groupIndex = 0;
    private int comboIndex = 0, themeIndex = 0, comboFrom = 12;
    private LinearLayout topBar;
    // Back goes to the page that was on screen before, like a browser: {tab, page, group, combo, theme, comboFrom}
    private final java.util.ArrayDeque<int[]> history = new java.util.ArrayDeque<>();
    private int[] lastShown;
    private boolean goingBack;
    private String query = "";
    private QuizPage quiz;
    private RecitePage recite;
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

        // Layout: a top bar (title, and a back arrow on inner pages), the page, and a bottom bar
        // with the five main places. Everything else is under More.
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(ui.bg);
        frame.setLayoutDirection(L.dir());
        Ui.applyInsets(frame, false); // pages cap their own width, so grids can use a wide screen

        LinearLayout root = ui.column();
        LinearLayout bar = ui.row();
        topBar = bar;
        // Fixed height and a one-line title, so the bar never moves between pages.
        bar.setPadding(ui.dp(6), 0, ui.dp(10), 0);
        menuButton = new android.widget.ImageView(this);
        menuButton.setImageResource(R.drawable.ic_back);
        menuButton.setColorFilter(ui.primary);
        menuButton.setContentDescription(L.t("Back"));
        menuButton.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
        menuButton.setOnClickListener(v -> goBackInMore());
        bar.addView(menuButton, new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)));
        pageTitle = ui.text("", 20, ui.text, true);
        pageTitle.setPaddingRelative(ui.dp(10), 0, 0, 0);
        pageTitle.setSingleLine(true);
        pageTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        pageTitle.setIncludeFontPadding(false);
        pageTitle.setGravity(Gravity.CENTER_VERTICAL);
        pageTitle.setAccessibilityHeading(true);
        bar.addView(pageTitle, new LinearLayout.LayoutParams(0, ui.dp(48), 1));
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(52)));

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        nav = buildNav();
        root.addView(nav, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        frame.addView(root, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);

        quiz = new QuizPage(this, () -> showTab(TAB_QUIZ));
        recite = new RecitePage(this, () -> { if (tab == TAB_RECITE) showTab(TAB_RECITE); });
        int keepTab = savedInstanceState != null ? savedInstanceState.getInt("tab", -1)
                : getIntent().getIntExtra("tab", -1);
        // Test builds only (never in the Play Store build): the screenshot run opens a name's page directly.
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
                && getIntent().hasExtra("open_name")) {
            int open = getIntent().getIntExtra("open_name", 0);
            getIntent().removeExtra("open_name");
            content.post(() -> openDetail(open));
        }
        if (keepTab >= 0) {
            morePage = savedInstanceState != null ? savedInstanceState.getInt("page", PAGE_MENU)
                    : getIntent().getIntExtra("page", PAGE_MENU);
            groupIndex = savedInstanceState != null ? savedInstanceState.getInt("group", 0) : 0;
            welcomeStep = savedInstanceState != null ? savedInstanceState.getInt("welcome", 0) : getIntent().getIntExtra("step", 0);
            getIntent().removeExtra("tab");
            getIntent().removeExtra("page");
            showTab(keepTab);
        } else if (!handleIntent(getIntent())) {
            if (!prefs.introSeen()) {
                showMore(PAGE_WELCOME); // first run: language, list, and where to start
            } else if (prefs.openWhereLeft() && prefs.lastTab() >= 0) {
                // The setting "Open where I left off"
                morePage = prefs.lastPage();
                showTab(prefs.lastTab());
            } else {
                showTab(TAB_HOME); // the usual behaviour, and the default
            }
        }
    }

    private static final String[] MENU_LABELS = {"Introduction", "All names", "Names by need", "Names together",
            "Study in sets", "Flashcards", "Quiz", "Recite", "My progress", "Settings"};
    private static final int MENU_SETTINGS = 9;

    /**
     * The bottom bar, in the order the app is used: start, browse, study, test. Mirrored in Arabic.
     * Names holds All names, By need and Together; Learn holds Sets, Cards and Quiz; More holds the rest.
     */
    private static final String[] NAV_LABELS = {"Home", "Names", "Learn", "Recite", "More"};
    private static final int[] NAV_ICONS = {R.drawable.ic_nav_home, R.drawable.ic_nav_names, R.drawable.ic_nav_learn,
            R.drawable.ic_nav_recite, R.drawable.ic_nav_more};

    private LinearLayout buildNav() {
        LinearLayout n = ui.row();
        n.setBackgroundColor(ui.card);
        n.setElevation(ui.dp(8));
        n.setPadding(ui.dp(4), ui.dp(6), ui.dp(4), ui.dp(8));
        for (int i = 0; i < NAV_LABELS.length; i++) {
            final int k = i;
            LinearLayout item = ui.column();
            item.setGravity(Gravity.CENTER);
            android.widget.ImageView icon = new android.widget.ImageView(this);
            icon.setImageResource(NAV_ICONS[i]);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            icon.setPadding(ui.dp(16), ui.dp(3), ui.dp(16), ui.dp(3));
            item.addView(icon, new LinearLayout.LayoutParams(ui.dp(60), ui.dp(30)));
            TextView label = ui.centered(NAV_LABELS[i], 13, ui.sub, false);
            label.setSingleLine(true);
            item.addView(label);
            item.setContentDescription(L.t(NAV_LABELS[i]));
            item.setMinimumHeight(ui.dp(56));
            item.setOnClickListener(v -> { navigating = true; goToNav(k); });
            n.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        return n;
    }

    /** Each bar item opens the part of its section last used (Learn reopens Cards if that was last). */
    private int lastLearn = TAB_SETS, lastNames = -1;
    private View currentPage;

    private void goToNav(int k) {
        switch (k) {
            case 0: showTab(TAB_HOME); break;
            case 1: if (lastNames >= 0) showMore(lastNames); else showTab(TAB_LIST); break;
            case 2: showTab(lastLearn == TAB_QUIZ && L.ar ? TAB_SETS : lastLearn); break;
            case 3: showTab(TAB_RECITE); break;
            default: showMore(PAGE_MENU); break;
        }
    }

    private boolean inNames() {
        return tab == TAB_LIST || (tab == TAB_MORE && (morePage == PAGE_GROUPS || morePage == PAGE_GROUP
                || morePage == PAGE_COMBOS || morePage == PAGE_COMBO || morePage == PAGE_THEME
                || morePage == PAGE_PASSAGES || morePage == PAGE_DESCS));
    }

    /** Which bar item the page belongs to. */
    private int navIndex() {
        if (tab == TAB_HOME) return 0;
        if (inNames()) return 1;
        if (tab == TAB_SETS || tab == TAB_CARDS || tab == TAB_QUIZ) return 2;
        if (tab == TAB_RECITE) return 3;
        return 4;
    }

    /** The switch at the top of Names and of Learn, between the parts of that section. */
    private View sectionSwitch() {
        if (tab == TAB_SETS || tab == TAB_CARDS || tab == TAB_QUIZ) {
            String[] parts = L.ar ? new String[]{"Sets", "Cards"} : new String[]{"Sets", "Cards", "Quiz"};
            int sel = tab == TAB_SETS ? 0 : tab == TAB_CARDS ? 1 : 2;
            int[] tabs = {TAB_SETS, TAB_CARDS, TAB_QUIZ};
            return Pickers.choice(ui, parts, sel, i -> { navigating = true; showTab(tabs[i]); });
        }
        boolean top = tab == TAB_LIST || (tab == TAB_MORE && (morePage == PAGE_GROUPS || morePage == PAGE_COMBOS));
        if (top) {
            int sel = tab == TAB_LIST ? 0 : morePage == PAGE_GROUPS ? 1 : 2;
            return Pickers.choice(ui, new String[]{"All names", "By need", "Together"}, sel, i -> {
                navigating = true;
                if (i == 0) showTab(TAB_LIST); else showMore(i == 1 ? PAGE_GROUPS : PAGE_COMBOS);
            });
        }
        return null;
    }

    private void paintNav() {
        int sel = navIndex();
        for (int i = 0; i < nav.getChildCount(); i++) {
            LinearLayout item = (LinearLayout) nav.getChildAt(i);
            android.widget.ImageView icon = (android.widget.ImageView) item.getChildAt(0);
            TextView label = (TextView) item.getChildAt(1);
            boolean on = i == sel;
            icon.setColorFilter(on ? ui.primary : ui.sub);
            icon.setBackground(on ? ui.pill((ui.primary & 0x00FFFFFF) | 0x1F000000, 0, 15) : null);
            label.setTextColor(on ? ui.primary : ui.sub);
            label.setTypeface(on ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
            item.setSelected(on);
        }
    }

    private int currentMenuItem() {
        switch (tab) {
            case TAB_SETS: return 4;
            case TAB_CARDS: return 5;
            case TAB_QUIZ: return 6;
            case TAB_RECITE: return 7;
            case TAB_LIST: return 1;
            default:
                switch (morePage) {
                    case PAGE_INTRO: return 0;
                    case PAGE_GROUPS: case PAGE_GROUP: return 2;
                    case PAGE_COMBOS: case PAGE_COMBO: case PAGE_THEME: case PAGE_PASSAGES: case PAGE_DESCS: return 3;
                    case PAGE_PROGRESS: return 8;
                    case PAGE_MENU: return -1;
                    default: return MENU_SETTINGS;
                }
        }
    }

    /** Pages reached from another page: they show a back arrow. */
    private boolean isSubPage() {
        return tab == TAB_MORE && morePage != PAGE_MENU && morePage != PAGE_WELCOME
                && morePage != PAGE_GROUPS && morePage != PAGE_COMBOS;
    }

    private String pageTitleText() {
        if (tab == TAB_MORE) {
            switch (morePage) {
                case PAGE_S_CLASS: return "Study";
                case PAGE_S_LOOK: return "Appearance";
                case PAGE_S_WIDGETS: return "Widgets";
                case PAGE_S_DAILY: return "Name of the day";
                case PAGE_S_ABOUT: return "About";
                case PAGE_S_LISTS: return "About the lists";
                case PAGE_S_BACKUP: return "Backup";
                case PAGE_S_LISTPICK: return "Which list";
                default: break;
            }
        }
        if (tab == TAB_MORE && morePage == PAGE_MENU) return "More";
        if (tab == TAB_MORE && morePage == PAGE_WELCOME) return "Welcome";
        if (tab == TAB_HOME) return "Asma ul Husna";
        if (tab == TAB_SETS || tab == TAB_CARDS || tab == TAB_QUIZ) return "Learn";
        if (tab == TAB_LIST || (tab == TAB_MORE && (morePage == PAGE_GROUPS || morePage == PAGE_COMBOS))) return "Names";
        return MENU_LABELS[currentMenuItem()];
    }

    private void showMore(int page) {
        morePage = page;
        showTab(TAB_MORE);
    }

    /**
     * Back goes to the page that was on screen before (the bottom tabs included). With nothing before it (the
     * app just opened on a page), it goes up one level: a group to its list, a page under More to More, else
     * Home. On Home with nothing before, it leaves the app.
     */
    private boolean goBackInMore() {
        navigating = true;
        if (tab == TAB_MORE && morePage == PAGE_WELCOME && welcomeStep == 1) { welcomeStep = 0; showMore(PAGE_WELCOME); return true; }
        if (!history.isEmpty()) {
            int[] p = history.pop();
            groupIndex = p[2]; comboIndex = p[3]; themeIndex = p[4]; comboFrom = p[5];
            if (p[1] >= 0) morePage = p[1];
            goingBack = true;
            try { showTab(p[0]); } finally { goingBack = false; }
            return true;
        }
        goingBack = true;
        try { return goUp(); } finally { goingBack = false; }
    }

    private boolean goUp() {
        if (tab == TAB_MORE && morePage == PAGE_GROUP) { showMore(PAGE_GROUPS); return true; }
        if (tab == TAB_MORE && morePage == PAGE_S_LISTS) { showMore(PAGE_S_LISTPICK); return true; }
        if (tab == TAB_MORE && (morePage == PAGE_S_LISTPICK)) { showMore(PAGE_S_CLASS); return true; }
        if (tab == TAB_MORE && morePage == PAGE_COMBO) { showMore(comboFrom == PAGE_THEME ? PAGE_THEME : PAGE_COMBOS); return true; }
        if (tab == TAB_MORE && (morePage == PAGE_THEME || morePage == PAGE_PASSAGES || morePage == PAGE_DESCS)) { showMore(PAGE_COMBOS); return true; }
        if (tab == TAB_MORE && ((morePage >= PAGE_S_CLASS && morePage <= PAGE_S_LISTS) || morePage == PAGE_S_BACKUP)) {
            showMore(PAGE_SETTINGS); return true;
        }
        if (tab == TAB_MORE && (morePage == PAGE_INTRO || morePage == PAGE_PROGRESS || morePage == PAGE_SETTINGS)) {
            showMore(PAGE_MENU); return true;
        }
        if (tab != TAB_HOME) { showTab(TAB_HOME); return true; }
        return false;
    }

    private void updateBackHandling() {
        boolean wantBack = tab != TAB_HOME || !history.isEmpty();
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

    /** Folding or unfolding (the activity is kept): lay the page out again for the new width. */
    @Override
    public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        frameRoot().requestApplyInsets();
        showTab(tab);
    }

    private View frameRoot() { return getWindow().getDecorView(); }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
        out.putInt("page", morePage);
        out.putInt("group", groupIndex);
        out.putInt("welcome", welcomeStep);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    // ---- Swiping between sets (right to left: swipe towards the right for the next set) ----
    private float downX, downY;
    private boolean swiping;

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (tab != TAB_SETS) return super.dispatchTouchEvent(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX(); downY = ev.getY(); swiping = false;
                break;
            case MotionEvent.ACTION_MOVE: {
                float dx = ev.getX() - downX, dy = ev.getY() - downY;
                if (!swiping && Math.abs(dx) > ui.dp(24) && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                    swiping = true;
                    // Cancel the touch for the boxes underneath, so a swipe never opens a name.
                    MotionEvent cancel = MotionEvent.obtain(ev);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                }
                if (swiping) return true;
                break;
            }
            case MotionEvent.ACTION_UP:
                if (swiping) {
                    swiping = false;
                    float dx = ev.getX() - downX;
                    if (Math.abs(dx) > ui.dp(60)) swipeSet(dx > 0);
                    return true;
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                swiping = false;
                break;
            default: break;
        }
        return super.dispatchTouchEvent(ev);
    }

    private void swipeSet(boolean forward) {
        int n = widgetSetSize > 0 ? widgetSetSize : prefs.gridSize();
        int start = prefs.gridSetStart(n), len = prefs.rangeLen();
        int to = forward ? SetMath.nextSet(start, n, len) : SetMath.prevSet(start, n, len);
        if (to < 0) return;
        prefs.setGridStart(to);
        showTab(TAB_SETS);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Opening the app counts as having seen the name of the day.
        android.app.NotificationManager nm = getSystemService(android.app.NotificationManager.class);
        if (nm != null) nm.cancel(DailyNotifier.NOTIFICATION_ID);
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
        if (recite != null) recite.stop();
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
        if (t == TAB_QUIZ && L.ar) t = TAB_SETS; // the quiz works with English meanings, so Arabic has none
        int[] here = {t, t == TAB_MORE ? morePage : -1, groupIndex, comboIndex, themeIndex, comboFrom};
        if (!goingBack && lastShown != null && !java.util.Arrays.equals(lastShown, here)
                && !(lastShown[0] == TAB_MORE && lastShown[1] == PAGE_WELCOME)) {
            history.push(lastShown);
            while (history.size() > 40) history.removeLast();
        }
        lastShown = here;
        // Only a running Recite keeps the screen on (RecitePage sets it); every other page uses the phone's timeout
        if (t != TAB_RECITE) getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // Keep the scroll position only when the very same page redraws itself (e.g. after changing
        // a setting). Going to any other page, or opening a page again from the menu, starts at the top.
        String key = t + ":" + (t == TAB_MORE ? morePage + ":" + groupIndex + ":" + comboIndex + ":" + themeIndex : "");
        int keepScroll = 0;
        if (key.equals(shownKey) && !navigating && currentPage instanceof ScrollView) {
            keepScroll = currentPage.getScrollY();
        }
        boolean arrived = navigating || !key.equals(shownKey); // came here, rather than the page redrawing itself
        navigating = false;
        shownKey = key;
        tab = t;
        if (t != TAB_RECITE && recite != null) recite.stop();
        if (t != TAB_SETS) widgetSetSize = 0;
        pageTitle.setText(L.t(pageTitleText()));
        topBar.setVisibility(t == TAB_HOME || (t == TAB_MORE && morePage == PAGE_WELCOME) ? View.GONE : View.VISIBLE); // Home and the first screen show the logo and name instead
        // A back arrow only on a page reached from another page; the five main places are in the bottom bar.
        menuButton.setVisibility(isSubPage() ? View.VISIBLE : View.GONE);
        pageTitle.setPaddingRelative(ui.dp(isSubPage() ? 6 : 14), 0, 0, 0);
        paintNav();
        nav.setVisibility(t == TAB_MORE && morePage == PAGE_WELCOME ? View.GONE : View.VISIBLE);
        // Remember the last place of study (for Continue on Home, and "Open where I left off"); Home and More are not one.
        if (t != TAB_HOME && !(t == TAB_MORE && (isSubPage() || morePage == PAGE_MENU || morePage == PAGE_WELCOME))) {
            prefs.setLast(t, morePage);
        }
        if (t == TAB_SETS || t == TAB_CARDS || t == TAB_QUIZ) lastLearn = t;
        if (t == TAB_LIST) lastNames = -1;
        else if (t == TAB_MORE && (morePage == PAGE_GROUPS || morePage == PAGE_COMBOS)) lastNames = morePage;
        content.removeAllViews();
        View page;
        if (t == TAB_HOME) page = buildHome();
        else if (t == TAB_SETS) page = buildSets();
        else if (t == TAB_CARDS) page = buildCards();
        else if (t == TAB_QUIZ) page = quiz.build(ui);
        else if (t == TAB_RECITE) { if (arrived) recite.toTop(); page = recite.build(ui); }
        else if (t == TAB_LIST) page = buildList();
        else page = buildMore();
        // On a wide screen, reading pages stay in a readable column; grids use the full width for more boxes.
        boolean wide = t == TAB_RECITE || (t == TAB_LIST && prefs.namesGrid());
        int cap = ui.readableWidth();
        int screen = Math.round(getResources().getConfiguration().screenWidthDp * getResources().getDisplayMetrics().density);
        currentPage = page;
        View sw = sectionSwitch();
        View shown = page;
        if (sw != null) { // Names and Learn: the switch between their parts sits above the page
            LinearLayout wrap = ui.column();
            sw.setPadding(ui.dp(14), ui.dp(2), ui.dp(14), ui.dp(4));
            wrap.addView(sw);
            wrap.addView(page, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
            shown = wrap;
        }
        content.addView(shown, new FrameLayout.LayoutParams(wide || screen <= cap ? ViewGroup.LayoutParams.MATCH_PARENT : cap,
                ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL));
        if (keepScroll > 0) {
            final int y = keepScroll;
            page.post(() -> page.scrollTo(0, y));
        }
        updateBackHandling();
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


    // ================================ Introduction ================================

    /** Introduction as swipe-through pages: a title page, then one short page per section. */
    private View buildIntro() {
        prefs.setIntroOpened();
        org.json.JSONObject in = Content.intro(this);
        org.json.JSONArray sections = in == null ? null : in.optJSONArray("sections");
        int pages = 1 + (sections == null ? 0 : sections.length());
        introPage = Math.max(0, Math.min(introPage, pages - 1));

        LinearLayout root = ui.column();
        root.setPadding(ui.dp(18), ui.dp(4), ui.dp(18), ui.dp(12));
        LinearLayout top = ui.row();
        top.addView(ui.text((introPage + 1) + " of " + pages, 13, ui.sub, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView skip = ui.text("Skip", 15, ui.link, true);
        skip.setPadding(ui.dp(12), ui.dp(8), ui.dp(4), ui.dp(8));
        skip.setOnClickListener(v -> { navigating = true; showTab(TAB_LIST); });
        top.addView(skip);
        root.addView(top);

        // The page itself, centred in the space available
        LinearLayout page = ui.column();
        page.setGravity(Gravity.CENTER);
        page.setPadding(ui.dp(20), ui.dp(24), ui.dp(20), ui.dp(24));
        page.setBackground(ui.pill(ui.card, ui.divider, 24));
        if (introPage == 0) {
            LinearLayout logo = ui.logo(true, 24);
            logo.setPadding(0, 0, 0, ui.dp(18));
            page.addView(logo);
            String sub = in == null ? "The Most Beautiful Names of Allah" : in.optString("subtitle", "");
            if (!sub.isEmpty()) page.addView(ui.centered(sub, 16, ui.sub, false));
            TextView hint = ui.centered("Swipe to begin", 13, ui.link, true);
            hint.setPadding(0, ui.dp(24), 0, 0);
            page.addView(hint);
        } else {
            org.json.JSONObject sec = sections.optJSONObject(introPage - 1);
            String heading = sec == null ? "" : sec.optString("heading", "");
            String arabic = sec == null ? "" : sec.optString("arabic", "");
            String text = sec == null ? "" : sec.optString("text", "");
            String ref = sec == null ? "" : sec.optString("reference", "");
            if (!heading.isEmpty()) {
                TextView h = ui.centered(heading, 18, ui.link, true);
                h.setPadding(0, 0, 0, ui.dp(14));
                page.addView(h);
            }
            if (!arabic.isEmpty()) {
                TextView ar = ui.arabic(arabic, Ui.AR_BODY, ui.primary);
                ui.arabicLines(ar);
                ar.setPadding(0, 0, 0, ui.dp(14));
                page.addView(ar);
            }
            if (!text.isEmpty()) {
                TextView tv = ui.centered(text, 16 * ui.scale, ui.text, false);
                tv.setLineSpacing(0, Ui.LINE_SMALL);
                page.addView(tv);
            }
            if (!ref.isEmpty()) {
                TextView r = ui.centered(ref, 13, ui.sub, false);
                r.setTypeface(android.graphics.Typeface.defaultFromStyle(android.graphics.Typeface.ITALIC));
                r.setPadding(0, ui.dp(12), 0, 0);
                page.addView(r);
            }
        }
        ScrollView pageScroll = new ScrollView(this); // only scrolls if text is very large
        pageScroll.setFillViewport(true);
        LinearLayout centre = ui.column();
        centre.setGravity(Gravity.CENTER);
        centre.addView(page, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        pageScroll.addView(centre);
        root.addView(pageScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        final int total = pages;
        GestureDetector gd = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null) return false;
                float dx = e2.getX() - e1.getX();
                if (Math.abs(dx) < ui.dp(60) || Math.abs(dx) < Math.abs(e2.getY() - e1.getY())) return false;
                int next = introPage + ((dx < 0) != L.ar ? 1 : -1);
                if (next >= 0 && next < total) { introPage = next; showMore(PAGE_INTRO); }
                return true;
            }
        });
        pageScroll.setOnTouchListener((v, e) -> { gd.onTouchEvent(e); return false; });

        // Dots
        LinearLayout dots = ui.row();
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(0, ui.dp(12), 0, ui.dp(12));
        for (int i = 0; i < pages; i++) {
            View dot = new View(this);
            dot.setBackground(ui.pill(i == introPage ? ui.primary : ui.divider, 0, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ui.dp(i == introPage ? 20 : 8), ui.dp(8));
            lp.setMargins(ui.dp(3), 0, ui.dp(3), 0);
            dots.addView(dot, lp);
        }
        root.addView(dots);

        // Buttons
        LinearLayout buttons = ui.row();
        TextView back = ui.smallButton("‹ Back", v -> { introPage--; showMore(PAGE_INTRO); });
        back.setVisibility(introPage > 0 ? View.VISIBLE : View.INVISIBLE);
        buttons.addView(back);
        buttons.addView(new android.widget.Space(this), new LinearLayout.LayoutParams(0, 1, 1));
        boolean last = introPage == pages - 1;
        TextView next = ui.centered(last ? "Begin" : "Next ›", 15, Ui.on(ui.action()), true);
        next.setPadding(ui.dp(22), ui.dp(10), ui.dp(22), ui.dp(10));
        next.setBackground(ui.pill(ui.action(), 0, 22));
        next.setMinHeight(ui.dp(Ui.BUTTON_DP)); // the same height as every main button
        ui.widthFor(next, "Begin", "Next ›");
        next.setOnClickListener(v -> {
            if (last) showTab(TAB_LIST);
            else { introPage++; showMore(PAGE_INTRO); }
        });
        buttons.addView(next);
        root.addView(buttons);
        return root;
    }

    // ================================ Sets (same grid as widgets) ================================

    private View buildSets() {
        int n = widgetSetSize > 0 ? widgetSetSize : prefs.gridSize();
        int len = prefs.rangeLen();
        int start = prefs.gridSetStart(n);
        int count = SetMath.setLength(start, n, len);
        boolean hidden = prefs.gridHidden();
        int playing = AudioPlayer.get(this).currentIndex();

        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 14);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_LTR); // rows already read right to left

        int[] names = new int[count];
        for (int i = 0; i < count; i++) names[i] = prefs.nameAt(start + i);

        // Navigation: fixed sets, stopping at the first and last (no looping)
        int prev = SetMath.prevSet(start, n, len), next = SetMath.nextSet(start, n, len);
        int setNo = start / n + 1, sets = SetMath.lastSetStart(n, len) / n + 1;
        LinearLayout nav = ui.row();
        nav.setPadding(0, ui.dp(8), 0, ui.dp(8));
        // Right to left: the left arrow goes forward, the right arrow goes back.
        nav.addView(arrow("‹", next >= 0, v -> { prefs.setGridStart(next); showTab(TAB_SETS); }));
        LinearLayout mid = ui.column();
        mid.addView(ui.centered("Names " + Names.span(names[0], names[count - 1]), 15, ui.text, true));
        mid.addView(ui.centered("Set " + setNo + " of " + sets, 13, ui.sub, false));
        nav.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView meanings = ui.chip(hidden ? "Show meanings" : "Hide meanings", hidden, ui.accent, v -> {
            prefs.setGridHidden(!hidden);
            showTab(TAB_SETS);
        });
        ui.widthFor(meanings, "Show meanings", "Hide meanings");
        nav.addView(meanings);
        LinearLayout.LayoutParams nextLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nextLp.setMargins(ui.dp(6), 0, 0, 0);
        nav.addView(arrow("›", prev >= 0, v -> { prefs.setGridStart(prev); showTab(TAB_SETS); }), nextLp);
        col.addView(nav);

        // The grid: every box the same size
        if (n == 5) {
            for (int idx : names) col.addView(listTile(idx, hidden, idx == playing),
                    ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 4));
        } else {
            int perRow = 3;
            int tileH = Math.round(ui.dp(n == 3 ? 150 : 112) * ui.fit());
            for (int r = 0; r * perRow < count; r++) {
                LinearLayout row = ui.row();
                row.setBaselineAligned(false);
                for (int c = 0; c < perRow; c++) {
                    int k = r * perRow + (perRow - 1 - c); // each row reads right to left
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, tileH, 1);
                    lp.setMargins(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
                    View tile = k < count ? gridTile(names[k], n == 3, hidden, names[k] == playing)
                            : new android.widget.Space(this);
                    row.addView(tile, lp);
                }
                col.addView(row);
            }
        }

        TextView hint = ui.centered("Tap a name for its details  ·  swipe right for the next set", 13, ui.sub, false);
        hint.setPadding(0, ui.dp(8), 0, ui.dp(8));
        col.addView(hint);

        View listen = audioBar(names, "Listen to this set");
        if (listen != null) col.addView(listen);
        return scroll;
    }

    /** ‹ or › button that greys out when there is nowhere to go. */
    private TextView arrow(String label, boolean enabled, View.OnClickListener l) {
        TextView b = ui.smallButton(label, enabled ? l : null);
        b.setEnabled(enabled);
        b.setAlpha(enabled ? 1f : 0.3f);
        return b;
    }

    private View gridTile(int idx, boolean roomy, boolean hidden, boolean playing) {
        // Every line has a fixed height and starts from the top, so numbers, Arabic and text
        // sit at exactly the same place in every box.
        LinearLayout t = ui.column();
        t.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        t.setPadding(ui.dp(4), ui.dp(8), ui.dp(4), ui.dp(6));
        t.setBackground(ui.pill(ui.card, playing ? ui.accent : ui.divider, 16));
        TextView num = ui.centered(Names.num(idx), 11, ui.link, true);
        num.setIncludeFontPadding(false);
        t.addView(num);
        // Arabic shrinks to fit long names (e.g. Dhu al-Jalal wa-l-Ikram) so every box stays the same size
        TextView ar = ui.arabic(Names.arabic(idx), roomy ? Ui.AR_GRID_3 : Ui.AR_GRID_9, ui.primary);
        ar.setMaxLines(1);
        if (L.ar) ar.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE); // test yourself on the names
        int maxSp = Math.round((roomy ? Ui.AR_GRID_3 : Ui.AR_GRID_9) * ui.scale * (L.ar ? 1.6f : 1f));
        ar.setAutoSizeTextTypeUniformWithConfiguration(10, Math.max(11, maxSp), 1, TypedValue.COMPLEX_UNIT_SP);
        if (L.ar) { // no English lines below: the Arabic takes the whole box, centred
            ar.setGravity(Gravity.CENTER);
            t.addView(ar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        } else {
            t.addView(ar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    Math.round(ui.dp(roomy ? 44 : 34) * ui.fit())));
        }
        TextView tr = ui.name(Names.translit(idx), roomy ? 13 : 11, ui.text, true);
        tr.setLines(1);
        tr.setEllipsize(android.text.TextUtils.TruncateAt.END);
        boolean tl = prefs.translitOn();
        TextView en = tl ? ui.name(Names.meaning(idx), roomy ? 12 : 10, ui.sub, false)
                : ui.name(Names.meaning(idx), roomy ? 13 : 11, ui.text, true); // the meaning is the main line
        en.setLines(2);
        en.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tr.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
        en.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
        if (!L.ar) {
            if (tl) t.addView(tr);
            t.addView(en);
        }
        t.setOnClickListener(v -> openDetail(idx));
        return t;
    }

    private View listTile(int idx, boolean hidden, boolean playing) {
        LinearLayout row = ui.row();
        row.setPadding(ui.dp(12), ui.dp(12), ui.dp(14), ui.dp(12));
        row.setBackground(ui.pill(ui.card, playing ? ui.accent : ui.divider, 16));
        row.addView(ui.text(Names.num(idx), 13, ui.link, true),
                new LinearLayout.LayoutParams(ui.dp(32), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout mid = ui.column();
        if (L.ar) {
            // Arabic only: the name itself fills the row, and hides for self-testing.
            TextView ar = ui.arabic(Names.arabic(idx), Ui.AR_LIST, ui.primary);
            ar.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            ar.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
            mid.addView(ar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            row.setOnClickListener(v -> openDetail(idx));
            return row;
        }
        boolean tl = prefs.translitOn();
        TextView tr = ui.text(Names.translit(idx), 16 * ui.scale, ui.text, true);
        TextView en = tl ? ui.text(Names.meaning(idx), 13 * ui.scale, ui.sub, false)
                : ui.text(Names.meaning(idx), 16 * ui.scale, ui.text, true); // the meaning is the main line
        tr.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
        en.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
        if (tl) mid.addView(tr);
        mid.addView(en);
        row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView ar = ui.arabic(Names.arabic(idx), Ui.AR_LIST, ui.primary);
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
        String label = player.isPlaying() ? "Stop" : playLabel;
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

    /** Offset (within the study range) of the card currently shown. */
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

    /** Moves to the next or previous set; stops at the first and last (no looping). */
    private boolean moveSet(int delta) {
        int n = prefs.cardSetSize();
        int len = prefs.rangeLen();
        int s = delta > 0 ? SetMath.nextSet(prefs.cardSetStart(), n, len) : SetMath.prevSet(prefs.cardSetStart(), n, len);
        if (s < 0) return false;
        prefs.setCardSetStart(s);
        prefs.setCardInSet(0);
        order = null;
        revealed = false;
        return true;
    }

    private void moveCard(int delta) {
        int pos = prefs.cardInSet() + delta;
        if (pos >= cardsInCurrentSet()) { moveSet(1); return; }
        if (pos < 0) { if (moveSet(-1)) prefs.setCardInSet(cardsInCurrentSet() - 1); return; }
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
        setRow.setPadding(0, ui.dp(4), 0, ui.dp(4));
        int nn = prefs.cardSetSize();
        setRow.addView(arrow("‹ Set", SetMath.prevSet(prefs.cardSetStart(), nn, prefs.rangeLen()) >= 0,
                v -> { moveSet(-1); showTab(TAB_CARDS); }));
        setRow.addView(ui.centered("Set " + (prefs.cardSetStart() / n + 1) + " of " + setCount()
                        + "\n" + Names.span(firstName, lastName), 14, ui.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        setRow.addView(arrow("Set ›", SetMath.nextSet(prefs.cardSetStart(), nn, prefs.rangeLen()) >= 0,
                v -> { moveSet(1); showTab(TAB_CARDS); }));
        col.addView(setRow);
        boolean always = prefs.cardsAlwaysShow();
        col.addView(Pickers.toggle(ui, "Meaning", new String[]{"Shown on tap", "Always shown"}, always ? 1 : 0, i -> {
            prefs.setCardsAlwaysShow(i == 1);
            showTab(TAB_CARDS);
        }));

        // Card chips: jump within the set
        java.util.List<View> chips = new java.util.ArrayList<>();
        for (int pos = 0; pos < cardsInCurrentSet(); pos++) {
            final int p = pos;
            int inSet = order != null ? order[pos] : pos;
            int idx = prefs.nameAt(prefs.cardSetStart() + inSet);
            TextView chip = ui.chip(Names.num(idx).isEmpty() ? "\u0627\u0644\u0644\u0647" : Names.num(idx), pos == prefs.cardInSet(), ui.primary,
                    v -> { prefs.setCardInSet(p); revealed = false; showTab(TAB_CARDS); });
            chip.setPadding(0, ui.dp(8), 0, ui.dp(8));
            chips.add(chip);
        }
        boolean compact = ui.shortScreen();
        // On a short screen all the card numbers go on one line, which leaves the card more room
        col.addView(ui.grid(chips, chips.size() <= 5 || compact ? chips.size() : 5));

        // The card
        int idx = prefs.nameAt(currentOffset());
        LinearLayout card = ui.column();
        card.setGravity(Gravity.CENTER);
        card.setPadding(ui.dp(18), ui.dp(compact ? 8 : 12), ui.dp(18), ui.dp(compact ? 8 : 12));
        card.setMinimumHeight(ui.dp(compact ? 150 : 230));
        float arSp = compact ? 30 : Ui.AR_CARD;
        card.setBackground(ui.pill(ui.card, ui.divider, 24));
        card.setElevation(ui.dp(2));
        card.addView(ui.centered(Names.position(idx), 13, ui.link, true));
        boolean show = revealed || prefs.cardsAlwaysShow();
        TextView ar = ui.arabic(Names.arabic(idx), Ui.AR_CARD, ui.primary);
        // In Arabic there is no meaning to reveal, so the card asks for the name itself.
        if (L.ar) ar.setVisibility(show ? View.VISIBLE : View.INVISIBLE);
        ar.setPadding(0, ui.dp(compact ? 4 : 12), 0, ui.dp(compact ? 4 : 12));
        ar.setSingleLine(true);
        ar.setAutoSizeTextTypeUniformWithConfiguration(14, Math.round(arSp * ui.fit()), 1, TypedValue.COMPLEX_UNIT_SP);
        ar.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, arSp * ui.fit() * (compact ? 1.8f : 2.1f),
                        getResources().getDisplayMetrics())) + ui.dp(compact ? 8 : 20)));
        card.addView(ar);
        // Every line is always there with a fixed number of lines; hidden lines are only made
        // invisible, so the Arabic never moves when the card is revealed.
        if (!L.ar) {
            boolean tl = prefs.translitOn();
            TextView tr = ui.name(Names.translit(idx), compact ? 22 : 26, ui.text, true);
            tr.setSingleLine(true);
            tr.setVisibility(show ? View.VISIBLE : View.INVISIBLE);
            if (tl) card.addView(tr);
            TextView en = tl ? ui.name(Names.meaning(idx), compact ? 16 : 18, ui.sub, false)
                    : ui.name(Names.meaning(idx), compact ? 20 : 22, ui.text, true); // the meaning is the main line
            en.setPadding(0, ui.dp(compact ? 4 : 8), 0, 0);
            en.setLines(2);
            en.setVisibility(show ? View.VISIBLE : View.INVISIBLE);
            card.addView(en);
        }
        // One tap reveals; once revealed, a tap opens the name's page (it replaces the separate button)
        TextView hint = ui.centered(show ? "Tap for the full page  ·  swipe for next" : "Tap to reveal  ·  swipe for next", 14, ui.sub, false);
        hint.setPadding(0, ui.dp(compact ? 4 : 8), 0, 0);
        card.addView(hint);
        card.setContentDescription(L.t(show ? "Tap for the full page" : "Tap to reveal"));

        GestureDetector gd = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onSingleTapUp(MotionEvent e) {
                if (show) { openDetail(idx); return true; }
                revealed = true;
                showTab(TAB_CARDS);
                return true;
            }
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null) return false;
                float dx = e2.getX() - e1.getX();
                if (Math.abs(dx) < ui.dp(60) || Math.abs(dx) < Math.abs(e2.getY() - e1.getY())) return false;
                moveCard((dx < 0) != L.ar ? 1 : -1);
                showTab(TAB_CARDS);
                return true;
            }
        });
        card.setOnTouchListener((v, e) -> {
            boolean handled = gd.onTouchEvent(e);
            if (e.getAction() == MotionEvent.ACTION_UP) v.performClick();
            return handled;
        });
        // The card takes whatever height is left, so the buttons below are on screen on any phone without
        // scrolling. Only when there is truly no room (a small phone with very large text) does the page scroll.
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        clp.setMargins(0, ui.dp(8), 0, ui.dp(8));
        col.addView(card, clp);

        LinearLayout ctl = ui.row();
        ctl.addView(ui.outlineButton("‹ Prev", v -> { moveCard(-1); showTab(TAB_CARDS); }), ui.weight());
        ctl.addView(ui.outlineButton(order == null ? "Shuffle" : "In order", v -> {
            order = order == null ? shuffled(cardsInCurrentSet()) : null;
            prefs.setCardInSet(0);
            revealed = false;
            showTab(TAB_CARDS);
        }), ui.weight());
        ctl.addView(ui.bigButton("Next ›", v -> { moveCard(1); showTab(TAB_CARDS); }), ui.weight());
        col.addView(ctl);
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

    // ================================ All names ================================

    /**
     * All names as boxes: number and vowelled Arabic, five across on a phone and more on a wide screen,
     * read right to left. Tap a box to open the name. Learned names carry a tick.
     */
    private void fillGrid(LinearLayout results) {
        results.removeAllViews();
        Mastery m = prefs.mastery();
        java.util.List<Integer> show = new java.util.ArrayList<>();
        if (!Names.allahNumbered() && Search.matches(0, query)) show.add(0);
        for (int i = Names.first(); i < Names.count(); i++) if (Search.matches(i, query)) show.add(i);
        if (show.isEmpty()) {
            TextView none = ui.centered("No names match.", 15, ui.sub, false);
            none.setPadding(0, ui.dp(24), 0, ui.dp(24));
            results.addView(none);
            return;
        }
        int per = ui.columns(66, 5, false);
        for (int r = 0; r * per < show.size(); r++) {
            LinearLayout row = ui.row();
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); // the names read right to left in both languages
            for (int c = 0; c < per; c++) {
                int k = r * per + c;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ui.dp(58), 1);
                lp.setMargins(ui.dp(2), ui.dp(2), ui.dp(2), ui.dp(2));
                if (k >= show.size()) { row.addView(new android.widget.Space(this), lp); continue; }
                int idx = show.get(k);
                LinearLayout box = ui.column();
                box.setGravity(Gravity.CENTER);
                box.setBackground(ui.pill(ui.card, idx == 0 ? ui.accent : ui.divider, 10));
                boolean known = m.known(idx);
                String n = Names.num(idx);
                TextView num = ui.centered(known ? (n.isEmpty() ? "✓" : n + " ✓") : n, 11, ui.sub, false);
                num.setIncludeFontPadding(false);
                box.addView(num);
                box.addView(boxName(Names.arabic(idx)), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(36)));
                box.setAlpha(prefs.inRange(idx) || idx == 0 ? 1f : 0.5f);
                box.setContentDescription((n.isEmpty() ? "" : n + ", ") + Names.title(idx) + (known ? ", " + L.t("learned") : ""));
                box.setOnClickListener(v -> openDetail(idx));
                row.addView(box, lp);
            }
            results.addView(row);
        }
    }

    /**
     * A name inside a small box: shrinks to fit, and a name of several words (ذو الجلال والإكرام, مالك الملك)
     * may take two lines, so it is never cut off.
     */
    private TextView boxName(String s) {
        TextView ar = ui.arabic(s, 15, ui.primary);
        ar.setGravity(Gravity.CENTER);
        ar.setMaxLines(2);
        ar.setIncludeFontPadding(false);
        ar.setLineSpacing(0, 0.95f);
        ar.setPadding(ui.dp(3), 0, ui.dp(3), 0);
        ar.setAutoSizeTextTypeUniformWithConfiguration(8, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        return ar;
    }

    private View buildList() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);

        android.widget.EditText search = new android.widget.EditText(this);
        search.setHint(L.t("Search names"));
        search.setSingleLine(true);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, L.ar ? 14 * 1.12f : 14); // the controls' size, not the system's 18
        search.setTextColor(ui.text);
        search.setHintTextColor(ui.sub);
        search.setText(query);
        search.setMinHeight(ui.dp(Ui.CONTROL_DP));
        search.setPadding(ui.dp(14), ui.dp(6), ui.dp(14), ui.dp(6));
        search.setBackground(ui.pill(ui.card, ui.divider, 22));
        // Search and the List / Grid switch share one row
        LinearLayout tools = ui.row();
        tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.addView(search, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f));
        // Two ways of showing the names, so both are visible as choices
        View view = Pickers.choice(ui, new String[]{"List", "Grid"}, prefs.namesGrid() ? 1 : 0, i -> {
            if ((i == 1) == prefs.namesGrid()) return;
            prefs.setNamesGrid(i == 1);
            showTab(TAB_LIST);
        });
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
        vlp.setMarginStart(ui.dp(6));
        tools.addView(view, vlp);
        col.addView(tools, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));

        // Which list these names come from, and a way to change it, where the names are seen
        TextView listLine = ui.text("", 13, ui.link, true);
        String lt = Names.listTitle(Names.activeList());
        listLine.setText(L.t("List: ") + lt + "  ·  " + L.t("Change") + " ›");
        listLine.setSingleLine(true);
        listLine.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        listLine.setMinHeight(ui.dp(Ui.CONTROL_DP));
        listLine.setGravity(Gravity.CENTER_VERTICAL);
        listLine.setPadding(ui.dp(4), 0, ui.dp(4), 0);
        listLine.setContentDescription(L.t("Which list") + ": " + lt + ". " + L.t("Change"));
        listLine.setOnClickListener(x -> { navigating = true; showMore(PAGE_S_LISTPICK); });
        col.addView(listLine);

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

        TextView src = ui.centered(Names.listTitle(Names.activeList()) + " (" + Names.listSource(Names.activeList())
                + L.t("). Change it in Settings, Study. ✓ = learned in the quiz."),
                12, ui.sub, false);
        src.setPadding(0, ui.dp(12), 0, 0);
        col.addView(src);
        return scroll;
    }

    private void fillList(LinearLayout results) {
        if (prefs.namesGrid()) { fillGrid(results); return; }
        results.removeAllViews();
        Mastery m = prefs.mastery();
        int shown = 0;
        // An unnumbered Name Allah heads the list on its own. In the narrations Allah is counted as name 1.
        if (!Names.allahNumbered() && (query.trim().isEmpty() || Search.matches(0, query))) {
            LinearLayout head = ui.column();
            head.setGravity(Gravity.CENTER);
            head.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
            head.setBackground(ui.pill(ui.card, ui.accent, 18));
            head.addView(ui.arabic(Names.arabic(0), Ui.AR_CARD, ui.primary));
            if (!L.ar) head.addView(ui.centered(prefs.translitOn() ? Names.translit(0) + "  ·  " + Names.meaning(0) : Names.meaning(0), 14, ui.sub, false));
            head.setOnClickListener(v -> openDetail(0));
            results.addView(head, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));
            shown++;
        }
        for (int i = Names.first(); i < Names.count(); i++) {
            if (!Search.matches(i, query)) continue;
            View row = listTile(i, false, false);
            row.setAlpha(prefs.inRange(i) ? 1f : 0.5f);
            if (m.known(i) && row instanceof LinearLayout) {
                TextView num = (TextView) ((LinearLayout) row).getChildAt(0);
                num.setText(Names.num(i) + " ✓");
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
            case PAGE_COMBOS: return buildCombos();
            case PAGE_COMBO: return buildCombo();
            case PAGE_THEME: return buildTheme();
            case PAGE_PASSAGES: return buildPassages();
            case PAGE_DESCS: return buildDescriptions();
            case PAGE_GROUP: return buildGroup();
            case PAGE_PROGRESS: return buildProgress();
            case PAGE_S_CLASS: return buildClassSettings();
            case PAGE_S_LOOK: return buildLookSettings();
            case PAGE_S_WIDGETS: return buildWidgetSettings();
            case PAGE_S_DAILY: return buildDailySettings();
            case PAGE_S_ABOUT: return buildAbout();
            case PAGE_S_LISTS: return buildListsInfo();
            case PAGE_SETTINGS: return buildSettings();
            case PAGE_S_BACKUP: return buildBackup();
            case PAGE_S_LISTPICK: return buildListPick();
            case PAGE_WELCOME: return buildWelcome();
            default: return buildMoreMenu();
        }
    }


    // ---- Names by need ----

    private int[] groupNames(org.json.JSONObject g) {
        org.json.JSONArray arr = g.optJSONArray("names");
        java.util.List<Integer> ok = new java.util.ArrayList<>();
        for (int k = 0; arr != null && k < arr.length(); k++) {
            int n = Names.posOfKey(arr.optString(k, ""));
            if (n >= 0) ok.add(n);
        }
        int[] out = new int[ok.size()];
        for (int k = 0; k < out.length; k++) out[k] = ok.get(k);
        return out;
    }

    private View buildGroups() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        TextView intro = ui.text("Call upon Him by them (7:180). Choose what you are asking for.", 14, ui.sub, false);
        intro.setPadding(ui.dp(4), 0, 0, ui.dp(6));
        col.addView(intro);
        org.json.JSONArray groups = Content.groups(this);
        for (int i = 0; groups != null && i < groups.length(); i++) {
            org.json.JSONObject g = groups.optJSONObject(i);
            if (g == null) continue;
            final int gi = i;
            LinearLayout row = ui.row();
            row.setPadding(ui.dp(14), ui.dp(11), ui.dp(10), ui.dp(11));
            row.setBackground(ui.pill(ui.card, ui.divider, 14));
            LinearLayout txt = ui.column();
            txt.addView(ui.text(g.optString(L.ar ? "title_ar" : "title", ""), 16, ui.primary, true));
            String note = g.optString(L.ar ? "note_ar" : "note", "");
            if (!note.isEmpty()) txt.addView(ui.text(note, 13, ui.sub, false));
            row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            row.addView(chevron());
            row.setOnClickListener(v -> { groupIndex = gi; showMore(PAGE_GROUP); });
            col.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 3));
        }
        if (groups == null || groups.length() == 0) col.addView(ui.text("No groups added yet.", 15, ui.sub, false));
        return scroll;
    }

    private View buildGroup() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        org.json.JSONArray groups = Content.groups(this);
        org.json.JSONObject g = groups == null ? null : groups.optJSONObject(groupIndex);
        if (g == null) {
            col.addView(ui.text("This group is no longer available.", 15, ui.sub, false));
            return scroll;
        }
        col.addView(ui.text(g.optString(L.ar ? "title_ar" : "title", ""), 20, ui.primary, true));
        String note = g.optString(L.ar ? "note_ar" : "note", "");
        if (!note.isEmpty()) {
            TextView n = ui.text(note, 14, ui.sub, false);
            n.setPadding(0, ui.dp(4), 0, ui.dp(8));
            col.addView(n);
        }

        // Du'a
        org.json.JSONObject dua = g.optJSONObject("dua");
        if (dua != null && !dua.optString("arabic", "").isEmpty()) {
            LinearLayout c = ui.column();
            c.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
            c.setBackground(ui.pill(ui.card, ui.accent, 16));
            c.addView(ui.text("Du'a", 14, ui.link, true));
            TextView ar = ui.arabic(dua.optString("arabic", ""), Ui.AR_BODY, ui.primary);
            ui.arabicLines(ar);
            ar.setPadding(0, ui.dp(8), 0, ui.dp(8));
            c.addView(ar);
            String tr = L.ar ? "" : dua.optString("translation", "");
            if (!tr.isEmpty()) {
                TextView t = ui.centered(tr, 15 * ui.scale, ui.text, false);
                t.setLineSpacing(0, Ui.LINE_BODY);
                c.addView(t);
            }
            String ref = dua.optString(L.ar ? "reference_ar" : "reference", "");
            if (!ref.isEmpty()) {
                TextView r = ui.centered(ref, 13, ui.sub, false);
                r.setPadding(0, ui.dp(8), 0, 0);
                c.addView(r);
            }
            col.addView(c, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));
        }

        TextView h = ui.text("Names", 15, ui.link, true);
        h.setPadding(ui.dp(4), ui.dp(10), 0, ui.dp(2));
        col.addView(h);
        int[] names = groupNames(g);
        int playing = AudioPlayer.get(this).currentIndex();
        for (int idx : names) col.addView(listTile(idx, false, idx == playing),
                ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 3));
        View listen = names.length > 0 ? audioBar(names, "Listen to these names") : null;
        if (listen != null) col.addView(listen);
        return scroll;
    }

    // ---- Names together (the Qur'an study) ----

    private View buildCombos() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        col.addView(body("Names of Allah that come side by side in the Qur'an, counted where both refer to Allah. Tap a verse number to read the verse."));
        boolean byTheme = prefs.combosByTheme();
        // Two different lists, so both are shown as choices (a flip button is only for a setting of one page)
        col.addView(Pickers.choice(ui, new String[]{"By how often", "By theme"}, byTheme ? 1 : 0, k -> {
            prefs.setCombosByTheme(k == 1);
            showMore(PAGE_COMBOS);
        }));
        java.util.List<QuranData.Pair> pairs = QuranData.pairs(this);
        if (pairs.isEmpty()) {
            col.addView(body("To be added."));
            return scroll;
        }
        if (byTheme) {
            col.addView(sectionTitle("Themes"));
            String[] themes = QuranData.themes(this);
            for (int t = 0; t < themes.length; t++) {
                int n = 0, times = 0;
                StringBuilder ex = new StringBuilder();
                for (QuranData.Pair p : pairs) {
                    if (!themes[t].equals(p.theme)) continue;
                    n++;
                    times += p.refs.length;
                    if (n <= 3) ex.append(n > 1 ? ", " : "").append(QuranData.pairName(this, p));
                }
                if (n == 0) continue;
                final int ti = t;
                col.addView(navCard(QuranData.themeLabel(this, themes[t]), L.t(n + (n == 1 ? " pair" : " pairs") + " · " + times + " times") + "\n" + ex,
                        v -> { themeIndex = ti; comboFrom = PAGE_THEME; showMore(PAGE_THEME); }));
            }
        } else {
            col.addView(sectionTitle("Pairs, most frequent first"));
            for (int i = 0; i < pairs.size(); i++)
                col.addView(pairRow(i), ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 3));
        }
        col.addView(sectionTitle("More"));
        col.addView(navCard("Passages with many names", "59:22–24, 57:3, 62:1, Ayat al-Kursi, al-Ikhlas",
                v -> showMore(PAGE_PASSAGES)));
        col.addView(navCard("Descriptions", "Phrases such as Rabb al-'Alamin and Shadid al-'Iqab",
                v -> showMore(PAGE_DESCS)));
        TextView foot = ui.text("Found by a search of the Qur'an text, with each verse checked. "
                + "Printed indexes may count one or two differently.", 13, ui.sub, false);
        foot.setPadding(ui.dp(4), ui.dp(12), ui.dp(4), 0);
        col.addView(foot);
        return scroll;
    }

    private View navCard(String title, String sub, View.OnClickListener l) {
        LinearLayout row = ui.row();
        row.setPadding(ui.dp(14), ui.dp(11), ui.dp(10), ui.dp(11));
        row.setBackground(ui.pill(ui.card, ui.divider, 14));
        LinearLayout txt = ui.column();
        txt.addView(ui.text(title, 16, ui.primary, true));
        txt.addView(ui.text(sub, 13, ui.sub, false));
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(chevron());
        row.setOnClickListener(l);
        row.setLayoutParams(ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 3));
        return row;
    }

    private View buildTheme() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        String[] themes = QuranData.themes(this);
        if (themeIndex < 0 || themeIndex >= themes.length) { col.addView(body("To be added.")); return scroll; }
        col.addView(ui.text(QuranData.themeLabel(this, themes[themeIndex]), 20, ui.primary, true));
        java.util.List<QuranData.Pair> pairs = QuranData.pairs(this);
        TextView gap = ui.text("", 4, ui.sub, false);
        col.addView(gap);
        for (int i = 0; i < pairs.size(); i++) {
            if (!themes[themeIndex].equals(pairs.get(i).theme)) continue;
            col.addView(pairRow(i), ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 3));
        }
        return scroll;
    }

    private View buildPassages() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        col.addView(ui.text("Passages with many names", 20, ui.primary, true));
        for (QuranData.Phrase p : QuranData.phrases(this, "passages")) {
            LinearLayout c = ui.column();
            c.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
            c.setBackground(ui.pill(ui.card, ui.divider, 14));
            TextView head = ui.text("", 14, ui.link, true);
            VerseText.linkify(this, ui, head, p.title + "  ·  " + p.ref);
            c.addView(head);
            StringBuilder ar = new StringBuilder(), tr = new StringBuilder();
            for (String k : p.keys) {
                if (ar.length() > 0) { ar.append(" "); tr.append(", "); }
                ar.append(QuranData.arabic(this, k));
                tr.append(QuranData.translit(this, k));
            }
            TextView a = ui.arabic(ar.toString(), Ui.AR_BODY, ui.primary);
            ui.arabicLines(a);
            c.addView(a);
            TextView t = ui.text(tr.toString(), 14 * ui.scale, ui.text, false);
            t.setLineSpacing(0, Ui.LINE_BODY);
            if (!L.ar && prefs.translitOn()) c.addView(t);
            col.addView(c, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 4));
        }
        return scroll;
    }

    private View buildDescriptions() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        col.addView(ui.text("Descriptions", 20, ui.primary, true));
        col.addView(body("Phrases that describe Allah by joining a name to another word. Tap a verse number to read the verse."));
        for (QuranData.Phrase p : QuranData.phrases(this, "descriptions")) {
            if (p.refs.length == 0) continue;
            LinearLayout c = ui.column();
            c.setPadding(ui.dp(14), ui.dp(10), ui.dp(14), ui.dp(10));
            c.setBackground(ui.pill(ui.card, ui.divider, 14));
            LinearLayout top = ui.row();
            LinearLayout txt = ui.column();
            TextView a = ui.arabic(p.arabic, Ui.AR_LIST, ui.primary);
            a.setGravity(Gravity.START);
            txt.addView(a);
            if (!L.ar) {
                if (prefs.translitOn()) {
                    txt.addView(ui.text(p.translit, 15, ui.text, true));
                    txt.addView(ui.text(p.meaning, 13, ui.sub, false));
                } else {
                    txt.addView(ui.text(p.meaning, 15, ui.text, true));
                }
            }
            top.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            top.addView(countBadge(p.refs.length));
            c.addView(top);
            TextView r = ui.text("", 14, ui.link, false);
            VerseText.linkify(this, ui, r, QuranData.refLine(p.refs, 0));
            r.setLineSpacing(0, Ui.LINE_LINKS);
            r.setPadding(0, ui.dp(4), 0, 0);
            c.addView(r);
            col.addView(c, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 3));
        }
        return scroll;
    }

    private TextView countBadge(int n) {
        TextView t = ui.centered(String.valueOf(n), 15, ui.link, true);
        t.setMinWidth(ui.dp(44));
        t.setPadding(ui.dp(6), 0, 0, 0);
        return t;
    }

    private View pairRow(int i) {
        QuranData.Pair p = QuranData.pairs(this).get(i);
        LinearLayout row = ui.row();
        row.setPadding(ui.dp(14), ui.dp(10), ui.dp(8), ui.dp(10));
        row.setBackground(ui.pill(ui.card, ui.divider, 14));
        LinearLayout txt = ui.column();
        TextView a = ui.arabic(QuranData.arabic(this, p.a) + "  " + QuranData.arabic(this, p.b), Ui.AR_LIST, ui.primary);
        a.setGravity(Gravity.START);
        a.setSingleLine(true);
        txt.addView(a);
        if (!L.ar) {
            txt.addView(ui.text(QuranData.pairName(this, p), 15, ui.text, true));
            if (prefs.translitOn()) // otherwise the line above is already the meanings
                txt.addView(ui.text(QuranData.meaning(this, p.a) + " · " + QuranData.meaning(this, p.b), 13, ui.sub, false));
        }
        if (Names.posOfKey(p.a) < 0 || Names.posOfKey(p.b) < 0) {
            TextView n = ui.text("Includes a form found in the Qur'an, not in this list", 13, ui.link, false);
            txt.addView(n);
        }
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(countBadge(p.refs.length));
        row.addView(chevron());
        row.setOnClickListener(v -> { comboIndex = i; comboFrom = morePage; showMore(PAGE_COMBO); });
        return row;
    }

    private View buildCombo() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        java.util.List<QuranData.Pair> pairs = QuranData.pairs(this);
        if (comboIndex < 0 || comboIndex >= pairs.size()) {
            col.addView(body("This pair is no longer available."));
            return scroll;
        }
        QuranData.Pair p = pairs.get(comboIndex);
        TextView ar = ui.arabic(QuranData.arabic(this, p.a) + "  " + QuranData.arabic(this, p.b), Ui.AR_CARD, ui.primary);
        ar.setSingleLine(true);
        ar.setAutoSizeTextTypeUniformWithConfiguration(14, Math.round(Ui.AR_CARD * ui.fit()), 1, TypedValue.COMPLEX_UNIT_SP);
        col.addView(ar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, Ui.AR_CARD * ui.fit() * 2.1f,
                        getResources().getDisplayMetrics()))));
        if (!L.ar) col.addView(ui.name(QuranData.pairName(this, p), 20, ui.text, true));
        TextView cnt = ui.centered(L.t(p.refs.length + (p.refs.length == 1 ? " time" : " times") + " in the Qur'an  ·  ") + QuranData.themeLabel(this, p.theme),
                13, ui.sub, false);
        cnt.setPadding(0, ui.dp(4), 0, ui.dp(12));
        col.addView(cnt);
        for (String k : new String[]{p.a, p.b}) {
            int pos = Names.posOfKey(k);
            LinearLayout row = ui.row();
            row.setPadding(ui.dp(14), ui.dp(10), ui.dp(10), ui.dp(10));
            row.setBackground(ui.pill(ui.card, ui.divider, 14));
            LinearLayout txt = ui.column();
            if (L.ar || !prefs.translitOn()) txt.addView(ui.arabic(QuranData.plain(QuranData.arabic(this, k)), Ui.AR_LIST, ui.primary));
            else txt.addView(ui.text(QuranData.translit(this, k), 16, ui.primary, true));
            if (!L.ar) txt.addView(ui.text(QuranData.meaning(this, k), 13, ui.sub, false));
            if (pos < 0) txt.addView(ui.text("Form found in the Qur'an, not in this list", 13, ui.link, false));
            row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            if (pos >= 0) {
                row.addView(chevron());
                row.setOnClickListener(v -> openDetail(pos));
            }
            col.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 3));
        }
        col.addView(sectionTitle("Verses"));
        TextView r = ui.text("", 15 * ui.scale, ui.link, false);
        VerseText.linkify(this, ui, r, QuranData.refLine(p.refs, 0));
        r.setLineSpacing(0, Ui.LINE_LINKS);
        col.addView(r);
        return scroll;
    }

    // ---- Progress and milestones ----

    private View buildProgress() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        Mastery m = prefs.mastery();
        int knownAll = m.knownCount(Names.first(), Names.count() - 1);

        col.addView(ui.text("My progress", 20, ui.primary, true));
        col.addView(progressBar("All " + Names.total() + " names", knownAll, Names.total()));
        TextView answered = ui.text(prefs.answered() + " quiz questions answered", 14, ui.sub, false);
        answered.setPadding(0, ui.dp(4), 0, ui.dp(8));
        if (!L.ar) col.addView(answered);

        // Grid of all names, coloured by level. Tap for details.
        TextView key = ui.text("Each square is a name: empty = new, light = practising, full = learned.", 13, ui.sub, false);
        key.setPadding(0, ui.dp(8), 0, ui.dp(4));
        col.addView(key);
        int perRow = 9; // 99 names = 11 rows of 9
        for (int r = 0; r * perRow < Names.total(); r++) {
            LinearLayout row = ui.row();
            for (int c = 0; c < perRow; c++) {
                int idx = Names.first() + r * perRow + c;
                TextView sq = ui.centered(idx < Names.count() ? Names.num(idx) : "", 11, ui.text, false);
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

        col.addView(ui.text("Milestones", 16, ui.primary, true), ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 14));
        String[] knownLabels = Milestones.knownLabels(Names.total());
        int kr = Milestones.reached(Milestones.knownSteps(Names.total()), knownAll);
        for (int i = 0; i < knownLabels.length; i++) col.addView(milestone(knownLabels[i], i < kr));
        int ar = Milestones.reached(Milestones.ANSWER_STEPS, prefs.answered());
        if (!L.ar) for (int i = 0; i < Milestones.ANSWER_LABELS.length; i++) col.addView(milestone(Milestones.ANSWER_LABELS[i], i < ar));

        col.addView(ui.bigButton(L.ar ? "Recite" : "Practise in the quiz", v -> showTab(L.ar ? TAB_RECITE : TAB_QUIZ)));
        TextView reset = ui.smallButton("Reset my progress", v -> new android.app.AlertDialog.Builder(this)
                .setTitle(L.t("Reset progress?"))
                .setMessage(L.t("This clears all quiz levels and milestones on this phone."))
                .setNegativeButton(L.t("Cancel"), null)
                .setPositiveButton(L.t("Reset"), (d, w) -> {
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
        tv.setPadding(0, ui.dp(24), 0, ui.dp(4));
        return tv;
    }

    private TextView body(String s) {
        TextView tv = ui.text(s, 14, ui.sub, false);
        tv.setLineSpacing(0, Ui.LINE_SMALL);
        tv.setPadding(0, 0, 0, ui.dp(8));
        return tv;
    }

    /** First run: language, names at a time and list, then where to start. All can be changed in Settings. */
    private View buildWelcome() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 20);
        LinearLayout logo = ui.logo(false, 20);
        logo.setPadding(0, ui.dp(8), 0, ui.dp(8));
        col.addView(logo);
        if (welcomeStep == 1) return welcomeStart(col, scroll);

        TextView intro = ui.centered("Set the app up your way. You can change all of this later in Settings.", 14, ui.sub, false);
        col.addView(intro);

        TextView langHead = sectionTitle("Language");
        langHead.setText(languageTitle()); // in both languages: this is chosen before the language is
        ui.bilingual(langHead);
        langHead.setPadding(0, ui.dp(16), 0, ui.dp(4));
        col.addView(langHead);
        col.addView(Pickers.choice(ui, new String[]{"English", "العربية"}, prefs.arabic() ? 1 : 0, i -> {
            if ((i == 1) == prefs.arabic()) return;
            prefs.setArabic(i == 1);
            NamesWidgetProvider.refreshAll(this);
            recreateKeepingTab();
        }));

        TextView many = sectionTitle("How many names at a time?");
        many.setPadding(0, ui.dp(14), 0, ui.dp(4));
        col.addView(many);
        int size = prefs.gridSize();
        col.addView(Pickers.choice(ui, new String[]{"3 names", "5 names", "9 names"}, size == 3 ? 0 : size == 5 ? 1 : 2, i -> {
            prefs.setGridSize(i == 0 ? 3 : i == 1 ? 5 : 9);
            prefs.setCardSetStart(0);
            prefs.setCardInSet(0);
            order = null;
            showMore(PAGE_WELCOME);
        }));

        TextView which = sectionTitle("Which list do you follow?");
        which.setPadding(0, ui.dp(14), 0, ui.dp(4));
        col.addView(which);
        col.addView(body("If you are not sure, keep the first. The number shows how many names of Allah are in each list."));
        for (int l = 0; l < Names.lists(); l++) {
            final int list = l;
            boolean sel = l == Names.activeList();
            LinearLayout row = ui.row();
            row.setMinimumHeight(ui.dp(Ui.CONTROL_DP));
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(ui.dp(14), ui.dp(6), ui.dp(12), ui.dp(6));
            row.setBackground(ui.pill(ui.card, sel ? ui.selected() : ui.divider, 14));
            String title = WELCOME_LISTS[l], count = NamesData.LIST[l].length + " names";
            row.addView(ui.text(title, 15, ui.primary, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            row.addView(ui.text(String.valueOf(NamesData.LIST[l].length), 14, ui.sub, false)); // the grey line above says what it counts
            TextView tick = ui.text(sel ? "✓" : "", 18, ui.selected(), true);
            tick.setGravity(Gravity.END);
            row.addView(tick, new LinearLayout.LayoutParams(ui.dp(26), ViewGroup.LayoutParams.WRAP_CONTENT));
            row.setContentDescription(L.t(title) + ", " + L.t(count) + (sel ? ", " + L.t("selected") : ""));
            Ui.buttonRole(row);
            row.setOnClickListener(v -> {
                if (list == Names.activeList()) return;
                prefs.setNamesList(NamesData.LIST_ID[list]);
                NamesWidgetProvider.refreshAll(this);
                showMore(PAGE_WELCOME);
            });
            col.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 3));
        }
        TextView go = ui.bigButton("Continue", v -> { welcomeStep = 1; navigating = true; showMore(PAGE_WELCOME); });
        LinearLayout.LayoutParams glp = ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 10);
        col.addView(go, glp);
        return scroll;
    }

    /** Short names of the lists for the first screen, in the order of NamesData.LIST_ID; Settings gives the full titles and sources. */
    private static final String[] WELCOME_LISTS = {"Common recitation", "Imam al-Tirmidhi's narration", "Imam Ibn Majah's narration",
            "Ibn Hajar's list from the Qur'an", "Mishkat Taiba list", "All names from every list"};

    private View welcomeStart(LinearLayout col, ScrollView scroll) {
        col.addView(sectionTitle("Where would you like to start?"));
        String[][] starts = {{"Learn the names", "A few names at a time, with meanings"},
                {"Read the introduction", "Why the names matter, and the promise"},
                {"Recite from memory", "Say the names in order and see which you know"}};
        for (int k = 0; k < starts.length; k++) {
            final int go = k;
            LinearLayout row = ui.row();
            row.setPadding(ui.dp(16), ui.dp(14), ui.dp(12), ui.dp(14));
            row.setBackground(ui.pill(ui.card, ui.divider, 16));
            LinearLayout txt = ui.column();
            txt.addView(ui.text(starts[k][0], 16, ui.primary, true));
            txt.addView(ui.text(starts[k][1], 13, ui.sub, false));
            row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            row.addView(chevron());
            row.setOnClickListener(v -> {
                prefs.setIntroSeen();
                welcomeStep = 0;
                navigating = true;
                if (go == 0) showTab(TAB_SETS);
                else if (go == 1) { introPage = 0; showMore(PAGE_INTRO); }
                else showTab(TAB_RECITE);
            });
            col.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 5));
        }
        TextView back = ui.smallButton("‹ Back", v -> goBackInMore());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = ui.dp(16);
        col.addView(back, blp);
        return scroll;
    }

    // ================================ Home ================================

    /**
     * Home answers "what should I do now?": carry on where you stopped, the name of the day, how far you are,
     * and one suggestion. It is not a menu (the bottom bar is) and not a game: no streaks or points.
     */
    private View buildHome() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);

        // The app's mark and name, as the page's heading
        LinearLayout brand = ui.logo(false, 20);
        brand.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        brand.setPadding(ui.dp(4), ui.dp(16), ui.dp(4), ui.dp(12));
        brand.setContentDescription("Asma ul Husna");
        LinearLayout brandRow = ui.row();
        brandRow.addView(brand);
        col.addView(brandRow);

        TextView date = ui.text(hijriToday(), 13, ui.sub, false);
        date.setPadding(ui.dp(4), 0, ui.dp(4), ui.dp(8));
        col.addView(date);

        // 1. Continue
        String[] cont = continueText();
        LinearLayout c = ui.column();
        c.setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(16));
        int onGold = Ui.on(ui.action()); // the Continue card is an action: gold
        c.setBackground(ui.pill(ui.action(), 0, 18));
        c.addView(ui.text(cont[0], 13, onGold, false));
        TextView what = ui.text(cont[1], 16, onGold, true);
        what.setPadding(0, ui.dp(4), 0, ui.dp(12));
        c.addView(what);
        TextView go = ui.text(cont[2], 14, onGold, true);
        go.setPadding(ui.dp(16), ui.dp(7), ui.dp(16), ui.dp(7));
        go.setBackground(ui.pill(0, onGold, 18));
        LinearLayout goRow = ui.row();
        goRow.addView(go);
        c.addView(goRow);
        c.setContentDescription(cont[0] + ". " + cont[1] + ". " + cont[2]);
        c.setOnClickListener(v -> { navigating = true; resumeLast(); });
        col.addView(c, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));

        // 2. Name of the day
        int idx = SetMath.dailyName(java.time.LocalDate.now().toEpochDay(), prefs.rangeFrom(), prefs.rangeLen());
        LinearLayout d = ui.column();
        d.setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(16));
        d.setBackground(ui.pill(ui.card, ui.divider, 18));
        String num = Names.num(idx);
        d.addView(ui.text(L.t("Name of the day") + (num.isEmpty() ? "" : "  ·  " + num), 13, ui.sub, false));
        TextView ar = ui.arabic(Names.arabic(idx), Ui.AR_CARD, ui.primary);
        ar.setGravity(Gravity.CENTER);
        ar.setPadding(0, ui.dp(8), 0, ui.dp(4));
        d.addView(ar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (!L.ar) d.addView(ui.centered(prefs.translitOn() ? Names.translit(idx) + "  ·  " + Names.meaning(idx) : Names.meaning(idx), 15, ui.text, false));
        // English: the explanation's first sentence. Arabic: al-Ghazali's opening sentence, marked by hand
        // because the Arabic text has no punctuation of its own.
        String expl = L.ar ? Content.get(this, idx, Content.LEAD) : firstSentence(Content.get(this, idx, Content.EXPLANATION));
        if (!expl.isEmpty()) {
            TextView e = L.ar ? ui.arabic(expl, Ui.AR_BODY, ui.sub) : ui.text(expl, 13, ui.sub, false);
            if (L.ar) ui.arabicLines(e); else e.setLineSpacing(0, Ui.LINE_SMALL);
            e.setPadding(0, ui.dp(12), 0, 0);
            d.addView(e);
        }
        d.setOnClickListener(v -> openDetail(idx));
        col.addView(d, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));

        // 3. Progress, in one line and a bar
        Mastery m = prefs.mastery();
        int total = Names.count() - Names.first();
        int known = m.knownCount(Names.first(), Names.count() - 1);
        LinearLayout pr = ui.column();
        pr.setPadding(ui.dp(18), ui.dp(12), ui.dp(18), ui.dp(14));
        pr.setBackground(ui.pill(ui.card, ui.divider, 18));
        LinearLayout line = ui.row();
        line.addView(ui.text(known + L.t(" of ") + total + " " + L.t("learned"), 14, ui.text, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        String last = prefs.reciteLastAny();
        if (!last.isEmpty()) line.addView(ui.text(L.t("Last recite ") + last, 13, ui.sub, false));
        pr.addView(line);
        android.widget.ProgressBar bar = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(Math.max(1, total));
        bar.setProgress(known);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(ui.primary));
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(ui.divider));
        pr.addView(bar, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));
        pr.setContentDescription(known + L.t(" of ") + total + " " + L.t("learned") + (last.isEmpty() ? "" : ". " + L.t("Last recite ") + last));
        pr.setOnClickListener(v -> { navigating = true; showMore(PAGE_PROGRESS); });
        col.addView(pr, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));

        // 4. One suggestion: the names missed last time, else the next set
        String missed = prefs.reciteMissed();
        if (!missed.isEmpty()) {
            String[] parts = missed.split(",");
            int[] pos = new int[parts.length];
            for (int k = 0; k < parts.length; k++) pos[k] = Integer.parseInt(parts[k].trim());
            col.addView(suggestion(L.t("Practise ") + pos.length + " " + L.t(pos.length == 1 ? "missed name" : "missed names"),
                    "From your last recitation", () -> { RecitePage.practise(prefs, pos); showTab(TAB_RECITE); }),
                    ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));
        }

        // 5. Until it has been opened: the introduction
        if (!prefs.introOpened()) {
            col.addView(suggestion("New here? Read the introduction", "Why the names matter, and the promise",
                    () -> { introPage = 0; showMore(PAGE_INTRO); }), ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));
        }
        return scroll;
    }

    private View suggestion(String title, String sub, Runnable go) {
        LinearLayout r = ui.row();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(ui.dp(18), ui.dp(12), ui.dp(12), ui.dp(12));
        r.setBackground(ui.pill((ui.accent & 0x00FFFFFF) | 0x26000000, 0, 18));
        LinearLayout t = ui.column();
        t.addView(ui.text(title, 15, ui.primary, true));
        t.addView(ui.text(sub, 13, ui.sub, false));
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r.addView(chevron());
        r.setOnClickListener(v -> { navigating = true; go.run(); });
        return r;
    }

    /** What the Continue card says: a label, what it resumes, and its button. */
    private String[] continueText() {
        int last = prefs.lastTab();
        String paused = RecitePage.paused(prefs);
        if (last == TAB_RECITE || paused != null) {
            return new String[]{L.t("Continue"), L.t("Recite") + (paused != null ? "  ·  " + L.t("paused at ") + paused : ""), L.t("Resume")};
        }
        if (last == TAB_CARDS) {
            int n = prefs.cardSetSize(), start = prefs.cardSetStart();
            return new String[]{L.t("Continue"), L.t("Cards") + "  ·  " + L.t("Set ") + (start / n + 1)
                    + L.t(" of ") + setCount(), L.t("Resume")};
        }
        if (last == TAB_QUIZ && !L.ar) return new String[]{L.t("Continue"), L.t("Quiz"), L.t("Resume")};
        int n = prefs.gridSize(), len = prefs.rangeLen(), start = prefs.gridSetStart(n);
        int count = SetMath.setLength(start, n, len);
        String span = Names.span(prefs.nameAt(start), prefs.nameAt(start + count - 1));
        boolean fresh = last < 0;
        return new String[]{L.t(fresh ? "Start" : "Continue"), L.t("Learn") + "  ·  " + L.t("Set ") + (start / n + 1)
                + ": " + span, L.t(fresh ? "Begin" : "Resume")};
    }

    private void resumeLast() {
        int last = prefs.lastTab();
        if (last == TAB_RECITE || RecitePage.paused(prefs) != null) showTab(TAB_RECITE);
        else if (last == TAB_CARDS) showTab(TAB_CARDS);
        else if (last == TAB_QUIZ && !L.ar) showTab(TAB_QUIZ);
        else showTab(TAB_SETS);
    }

    /** Today's date in the Hijri calendar (Umm al-Qura), in the app's language. */
    private static String hijriToday() {
        try {
            android.icu.util.ULocale loc = new android.icu.util.ULocale((L.ar ? "ar" : "en") + "@calendar=islamic-umalqura");
            android.icu.util.Calendar cal = android.icu.util.Calendar.getInstance(loc);
            android.icu.text.SimpleDateFormat f = new android.icu.text.SimpleDateFormat("EEEE, d MMMM y", loc);
            f.setCalendar(cal);
            return f.format(new java.util.Date()) + (L.ar ? " هـ" : " AH");
        } catch (Exception e) {
            return "";
        }
    }

    /** The first sentence of an explanation, for a short line under the name of the day. */
    private static String firstSentence(String s) {
        if (s == null) return "";
        s = s.replaceAll("\\s+", " ").trim();
        int end = -1;
        for (String stop : new String[]{". ", "۔ ", ".", "؛"}) {
            int k = s.indexOf(stop);
            if (k > 20 && (end < 0 || k < end)) end = k;
        }
        if (end > 0 && end < 220) return s.substring(0, end + 1).trim();
        return s.length() > 200 ? s.substring(0, s.lastIndexOf(' ', 200)) + "…" : s;
    }

    /** A row's "go on" arrow, pointing the way the language reads. */
    /** "Language" in both languages, so it is found whichever one the app is in; the one in use comes first. */
    private static String languageTitle() { return L.ar ? "اللغة · Language" : "Language · اللغة"; }

    private TextView chevron() {
        TextView t = ui.text("›", 20, ui.sub, false); // Android mirrors it by itself in Arabic
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return t;
    }

    /**
     * More: Language first, written in both languages so someone who reads only one can find it; then the
     * introduction, progress and Settings. Every row has an icon (a gear for Settings), so each is recognised
     * without reading.
     */
    private View buildMoreMenu() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        col.addView(moreRow(R.drawable.ic_language, languageTitle(), L.ar ? "العربية" : "English",
                this::languageDialog, false));
        col.addView(moreRow(R.drawable.ic_book, "Introduction", "The names, the promise, and how to use the app",
                () -> { introPage = 0; showMore(PAGE_INTRO); }, true));
        col.addView(moreRow(R.drawable.ic_progress, "My progress", "What you have learned and recited",
                () -> showMore(PAGE_PROGRESS), true));
        col.addView(moreRow(R.drawable.ic_settings, "Settings", "Language, list, appearance, widgets, reminder",
                () -> showMore(PAGE_SETTINGS), true));
        return scroll;
    }

    private View moreRow(int icon, String title, String sub, Runnable go, boolean translate) {
        LinearLayout row = ui.row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(ui.dp(14), ui.dp(12), ui.dp(12), ui.dp(12));
        row.setMinimumHeight(ui.dp(72)); // every row the same height, whatever its text
        row.setBackground(ui.pill(ui.card, ui.divider, 16));
        android.widget.ImageView ic = new android.widget.ImageView(this);
        ic.setImageResource(icon);
        ic.setColorFilter(ui.primary);
        ic.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ui.dp(26), ui.dp(26));
        ilp.setMarginEnd(ui.dp(14));
        row.addView(ic, ilp);
        LinearLayout txt = ui.column();
        TextView t = ui.text(title, 16, ui.primary, true);
        if (!translate) { t.setText(title); ui.bilingual(t); } // already in both languages
        txt.addView(t);
        txt.addView(ui.text(sub, 13, ui.sub, false));
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(chevron());
        row.setOnClickListener(v -> { navigating = true; go.run(); });
        LinearLayout wrap = ui.column();
        wrap.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 5));
        return wrap;
    }

    /** Choose the language: each choice written in its own language. */
    private void languageDialog() {
        String[] items = {"English", "العربية"};
        new android.app.AlertDialog.Builder(this)
                .setTitle(languageTitle())
                .setSingleChoiceItems(items, prefs.arabic() ? 1 : 0, (d, w) -> {
                    d.dismiss();
                    if ((w == 1) == prefs.arabic()) return;
                    prefs.setArabic(w == 1);
                    if (tab == TAB_QUIZ) tab = TAB_SETS;
                    NamesWidgetProvider.refreshAll(this);
                    DailyNotifier.schedule(this);
                    recreateKeepingTab();
                })
                .show();
    }

    // ================================ Backup ================================

    private static final int REQ_EXPORT = 21, REQ_IMPORT = 22;

    /** Backup: what Android already does, and a file the user can save and load themselves. */
    private View buildBackup() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 20);
        col.addView(sectionTitle("Save to a file"));
        col.addView(body("Saves your notes, your progress and your settings in one small file. Keep it in Google Drive, send it to yourself, or move it to a new phone. Nothing leaves the phone unless you choose to share the file."));
        col.addView(ui.bigButton("Export", v -> {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            i.setType(Backup.MIME);
            i.putExtra(android.content.Intent.EXTRA_TITLE, Backup.fileName());
            startActivityForResult(i, REQ_EXPORT);
        }));
        col.addView(sectionTitle("Load from a file"));
        col.addView(body("Replaces what is on this phone with a file you exported before."));
        col.addView(ui.smallButton("Import", v -> {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_IMPORT);
        }), ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 4));
        col.addView(sectionTitle("Automatic backup"));
        col.addView(body("If backup is on in your phone's settings, Android also keeps a copy of the app's data in your Google account and puts it back when you reinstall the app or set up a new Android phone."));
        return scroll;
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onActivityResult(int code, int result, android.content.Intent data) {
        super.onActivityResult(code, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        android.net.Uri uri = data.getData();
        if (code == REQ_EXPORT) {
            try {
                Backup.write(this, uri);
                Toast.makeText(this, L.t("Saved."), Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, L.t("Could not save the file."), Toast.LENGTH_LONG).show();
            }
        } else if (code == REQ_IMPORT) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle(L.t("Replace what is on this phone?"))
                    .setMessage(L.t("Your notes, progress and settings here will be replaced by the ones in the file."))
                    .setPositiveButton(L.t("Replace"), (d, w) -> {
                        try {
                            Backup.read(this, uri);
                            Toast.makeText(this, L.t("Loaded."), Toast.LENGTH_SHORT).show();
                            NamesWidgetProvider.refreshAll(this);
                            DailyNotifier.schedule(this);
                            getIntent().putExtra("tab", TAB_MORE);
                            getIntent().putExtra("page", PAGE_S_BACKUP);
                            recreate();
                        } catch (Exception e) {
                            Toast.makeText(this, L.t("That file is not a backup from this app."), Toast.LENGTH_LONG).show();
                        }
                    })
                    .setNegativeButton(L.t("Cancel"), null)
                    .show();
        }
    }

    /** Settings home: five short sections, each on its own page. */
    private View buildSettings() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 18);
        // Language first, where it is easy to find; both names are shown in their own language.
        LinearLayout lang = ui.column();
        lang.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(12));
        lang.setBackground(ui.pill(ui.card, ui.divider, 16));
        TextView langTitle = ui.text("Language", 16, ui.primary, true);
        langTitle.setText(languageTitle()); // in both languages, so it is found whichever one the reader knows
        ui.bilingual(langTitle);
        langTitle.setPadding(0, 0, 0, ui.dp(8));
        lang.addView(langTitle);
        lang.addView(Pickers.choice(ui, new String[]{"English", "العربية"}, prefs.arabic() ? 1 : 0, i -> {
            if ((i == 1) == prefs.arabic()) return;
            prefs.setArabic(i == 1);
            if (tab == TAB_QUIZ) tab = TAB_SETS;
            NamesWidgetProvider.refreshAll(this);
            DailyNotifier.schedule(this);
            recreateKeepingTab();
        }));
        TextView langNote = ui.text("Arabic shows the names, the Qur'an and the du'as in Arabic only, with al-Ghazali's own words for the explanations, and reads right to left.", 13, ui.sub, false);
        langNote.setPadding(0, ui.dp(8), 0, 0);
        lang.addView(langNote);
        LinearLayout.LayoutParams langLp = ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 5);
        langLp.bottomMargin = ui.dp(16);
        col.addView(lang, langLp);
        String[][] items = {
                {"Study", "Which list, names per set, opening page"},
                {"Appearance", "Colour theme, Arabic font, text size"},
                {"Widgets", "Add widgets, and their look and behaviour"},
                {"Name of the day", "Daily notification and its time"},
                {"Backup", "Save your notes and progress to a file, or load them"},
                {"About", "Version, privacy, sources"}};
        int[] pages = {PAGE_S_CLASS, PAGE_S_LOOK, PAGE_S_WIDGETS, PAGE_S_DAILY, PAGE_S_BACKUP, PAGE_S_ABOUT};
        for (int i = 0; i < items.length; i++) {
            final int page = pages[i];
            LinearLayout row = ui.row();
            row.setPadding(ui.dp(16), ui.dp(14), ui.dp(12), ui.dp(14));
            row.setBackground(ui.pill(ui.card, ui.divider, 16));
            LinearLayout txt = ui.column();
            txt.addView(ui.text(items[i][0], 16, ui.primary, true));
            txt.addView(ui.text(items[i][1], 13, ui.sub, false));
            row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            row.addView(chevron());
            row.setOnClickListener(v -> { navigating = true; showMore(page); });
            col.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 5));
        }
        String version = "";
        try { version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) { }
        TextView ver = ui.centered("Version \u2066" + version + "\u2069", 13, ui.sub, false);
        ver.setPadding(0, ui.dp(16), 0, 0);
        col.addView(ver);
        return scroll;
    }

    /**
     * Study: three settings on one screen. The list comes last and opens its own page, since it needs more room to choose.
     */
    private View buildClassSettings() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        TextView h = ui.text("Names per set", 16, ui.primary, true);
        h.setPadding(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(Ui.GAP_TIGHT));
        h.setAccessibilityHeading(true); // screen readers can jump between settings
        col.addView(h);
        TextView hb = ui.text("For sets and flashcards. Each widget keeps its own size.", 13, ui.sub, false);
        hb.setPadding(ui.dp(4), 0, ui.dp(4), ui.dp(Ui.GAP));
        col.addView(hb);
        col.addView(Pickers.choice(ui, new String[]{"3", "5", "9"}, prefs.gridSize() == 3 ? 0 : prefs.gridSize() == 5 ? 1 : 2, i -> {
            prefs.setGridSize(i == 0 ? 3 : i == 1 ? 5 : 9);
            prefs.setCardSetStart(0);
            prefs.setCardInSet(0);
            order = null;
            showMore(PAGE_S_CLASS);
        }));

        TextView o = ui.text("When the app opens", 16, ui.primary, true);
        o.setPadding(ui.dp(4), ui.dp(16), ui.dp(4), ui.dp(Ui.GAP));
        o.setAccessibilityHeading(true); // screen readers can jump between settings
        col.addView(o);
        col.addView(Pickers.choice(ui, new String[]{"Home", "Where I left off"}, prefs.openWhereLeft() ? 1 : 0, i -> {
            prefs.setOpenWhereLeft(i == 1);
            showMore(PAGE_S_CLASS);
        }));

        // Which list: last, styled like the other settings, with a word on what it changes and a full-width button
        TextView w = ui.text("Which list", 16, ui.primary, true);
        w.setPadding(ui.dp(4), ui.dp(16), ui.dp(4), ui.dp(Ui.GAP_TIGHT));
        w.setAccessibilityHeading(true); // screen readers can jump between settings
        col.addView(w);
        TextView wb = ui.text("Scholars have listed the names in different ways. The list decides which names you see, and in what order, everywhere in the app.", 13, ui.sub, false);
        wb.setPadding(ui.dp(4), 0, ui.dp(4), ui.dp(Ui.GAP_TIGHT));
        col.addView(wb);
        String lt = Names.listTitle(Names.activeList());
        TextView now = ui.text("", 14, ui.primary, true);
        now.setText(L.t("In use: ") + lt);
        now.setPadding(ui.dp(4), 0, ui.dp(4), ui.dp(Ui.GAP));
        col.addView(now);
        col.addView(ui.bigButton("Choose a list", x -> { navigating = true; showMore(PAGE_S_LISTPICK); }));
        return scroll;
    }

    /** A setting that opens its own page: its name, its current value underneath, and an arrow. */
    private View valueRow(String title, String value, Runnable go) {
        LinearLayout row = ui.row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(ui.dp(16), ui.dp(12), ui.dp(12), ui.dp(12));
        row.setMinimumHeight(ui.dp(72));
        row.setBackground(ui.pill(ui.card, ui.divider, 16));
        LinearLayout txt = ui.column();
        txt.addView(ui.text(title, 16, ui.primary, true));
        TextView v = ui.text(value, 13, ui.sub, false);
        v.setText(value); // already in the reader's language
        v.setPadding(0, ui.dp(2), 0, 0);
        txt.addView(v);
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(chevron());
        row.setContentDescription(L.t(title) + ": " + value);
        row.setOnClickListener(x -> { navigating = true; go.run(); });
        LinearLayout wrap = ui.column();
        wrap.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 5));
        return wrap;
    }

    /** Which list: the lists, the one in use marked; choosing one goes back to Study. */
    private View buildListPick() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 16);
        col.addView(body("Scholars have listed the names in different ways. Your progress and notes stay with each name."));
        for (int l = 0; l < Names.lists(); l++) {
            final int list = l;
            boolean sel = l == Names.activeList();
            LinearLayout row = ui.row();
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(ui.dp(14), ui.dp(12), ui.dp(12), ui.dp(12));
            row.setBackground(ui.pill(ui.card, sel ? ui.selected() : ui.divider, 14));
            LinearLayout txt = ui.column();
            txt.addView(ui.text(Names.listTitle(l), 16, ui.primary, true));
            txt.addView(ui.text(listSummary(l), 13, ui.sub, false));
            row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            if (sel) row.addView(ui.text("✓", 18, ui.selected(), true));
            row.setContentDescription(L.t(Names.listTitle(l)) + (sel ? ", " + L.t("selected") : ""));
            row.setOnClickListener(v -> {
                if (list != Names.activeList()) {
                    prefs.setNamesList(NamesData.LIST_ID[list]);
                    order = null;
                    query = "";
                    NamesWidgetProvider.refreshAll(this);
                    DailyNotifier.schedule(this);
                    Toast.makeText(this, L.t(Names.listTitle(list) + ". Widgets updated."), Toast.LENGTH_SHORT).show();
                }
                goBackInMore(); // to the page the list was chosen from: Names, Study or the welcome page
            });
            col.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 5));
        }
        col.addView(ui.smallButton("Why the lists differ", v -> { navigating = true; showMore(PAGE_S_LISTS); }),
                ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 8));
        return scroll;
    }




    private View buildLookSettings() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 20);
        col.addView(sectionTitle("Colour theme"));
        col.addView(Pickers.themes(this, ui, prefs.themeIndex(), false, i -> {
            prefs.setThemeIndex(i);
            NamesWidgetProvider.refreshAll(this);
            recreateKeepingTab();
        }));

        col.addView(sectionTitle("Arabic font"));
        java.util.List<View> fontItems = new java.util.ArrayList<>();
        for (int i = 0; i < Theme.FONT_NAMES.length; i++) {
            final int k = i;
            boolean sel = i == prefs.arabicFont();
            LinearLayout sw = ui.column();
            sw.setGravity(Gravity.CENTER);
            sw.setClipChildren(false);
            sw.setPadding(ui.dp(4), ui.dp(8), ui.dp(4), ui.dp(8));
            sw.setBackground(ui.pill(ui.card, sel ? ui.selected() : ui.divider, 14));
            TextView sample = ui.arabicIn(i, "الرَّحْمَٰنُ", Ui.AR_SAMPLE, ui.primary);
            sample.setIncludeFontPadding(false);
            sw.addView(ui.arabicBox(sample, Ui.AR_SAMPLE * ui.fit()));
            sw.addView(ui.centered(Theme.FONT_NAMES[i], 13, sel ? ui.selected() : ui.sub, true));
            sw.setOnClickListener(v -> { prefs.setArabicFont(k); recreateKeepingTab(); });
            fontItems.add(sw);
        }
        col.addView(ui.grid(fontItems, 3));
        col.addView(body("Widgets always use the phone's own Arabic font; Android does not allow others there."));

        col.addView(sectionTitle("Text size"));
        col.addView(Pickers.choice(ui, Theme.TEXT_SCALE_LABELS, prefs.textScaleIndex(), k -> {
            prefs.setTextScaleIndex(k);
            NamesWidgetProvider.refreshAll(this);
            recreateKeepingTab();
        }));
        col.addView(body("Applies to the app and the widgets."));

        if (!L.ar) { // Arabic mode never shows the transliteration
            col.addView(sectionTitle("Transliteration"));
            col.addView(body("The Latin spelling of each name, such as Ar-Rahman. The Arabic and the meaning stay."));
            col.addView(Pickers.choice(ui, new String[]{"Shown", "Hidden"}, prefs.translitOn() ? 0 : 1, k -> {
                prefs.setTranslitOn(k == 0);
                NamesWidgetProvider.refreshAll(this);
                recreateKeepingTab();
            }));
            col.addView(body("Applies to the lists, cards, quiz, Home and widgets."));
        }
        return scroll;
    }

    private View buildWidgetSettings() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 20);
        col.addView(sectionTitle("Add a widget"));
        col.addView(Pickers.choice(ui, new String[]{"3 names", "5 names", "9 names"}, -1, i ->
                pinWidget(i == 0 ? Widget3Provider.class : i == 1 ? Widget5Provider.class : Widget9Provider.class)));
        col.addView(body("Or long-press an empty spot on your home screen, tap Widgets, and find Asma ul Husna."));

        col.addView(sectionTitle("Your widgets"));
        java.util.List<int[]> placed = NamesWidgetProvider.placed(this);
        if (placed.isEmpty()) col.addView(body("No widgets placed yet."));
        int k = 1;
        for (int[] w : placed) {
            final int wid = w[0];
            LinearLayout row = ui.row();
            row.setPadding(ui.dp(14), ui.dp(10), ui.dp(10), ui.dp(10));
            row.setBackground(ui.pill(ui.card, ui.divider, 14));
            row.addView(ui.text(w[1] + "-name widget" + (placed.size() > 1 ? " (" + k++ + ")" : ""), 15, ui.text, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            row.addView(ui.smallButton("Settings", v -> startActivity(WidgetConfigActivity.forWidget(this, wid))));
            col.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 4));
        }
        col.addView(body("Tip: long-press a widget on your home screen and tap Settings (or the pencil) to change it there."));

        col.addView(sectionTitle("Look of new widgets"));
        col.addView(ui.bigButton("Edit default look", v -> startActivity(WidgetConfigActivity.forDefaults(this))));

        col.addView(sectionTitle("Lock screen"));
        col.addView(body("Android 16 phones that allow lock screen widgets (for example recent Pixel updates): open the "
                + "widget area on the lock screen, tap Edit or Customize, and add Asma ul Husna. "
                + "Samsung allows only approved apps there; use the home screen widget instead."));
        return scroll;
    }

    private View buildDailySettings() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 20);
        col.addView(sectionTitle("Name of the day"));
        col.addView(body("One name each day. It may arrive a few minutes after the time you choose."));
        LinearLayout dailyRow = ui.row();
        android.widget.Switch daily = new android.widget.Switch(this);
        daily.setText(L.t("Daily notification"));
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
                    showMore(PAGE_S_DAILY);
                }, t / 60, t % 60, android.text.format.DateFormat.is24HourFormat(this)).show()));
        col.addView(dailyRow);
        return scroll;
    }

    /** "99 names · Allah counted first · Jami' at-Tirmidhi 3507" */
    private String listSummary(int l) {
        boolean numbered = NamesData.LIST_ALLAH_NUMBERED[l];
        return Names.listTotal(l) + " names · " + (numbered ? "Allah counted first" : "Allah set apart, then 1 to " + Names.listTotal(l))
                + "\n" + Names.listSource(l);
    }

    private View buildListsInfo() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 20);
        org.json.JSONObject info = Content.listsInfo(this);
        org.json.JSONArray secs = info == null ? null : info.optJSONArray("sections");
        if (secs == null || secs.length() == 0) {
            col.addView(body("To be added."));
            return scroll;
        }
        String note = info.optString("note", "");
        if (!note.isEmpty()) col.addView(body(note));
        for (int i = 0; i < secs.length(); i++) {
            org.json.JSONObject s = secs.optJSONObject(i);
            if (s == null) continue;
            col.addView(sectionTitle(s.optString("heading", "")));
            TextView t = ui.text(s.optString("text", ""), 15 * ui.scale, ui.text, false);
            t.setLineSpacing(0, Ui.LINE_BODY);
            t.setTextIsSelectable(true);
            col.addView(t);
            String ref = s.optString("reference", "");
            if (!ref.isEmpty()) {
                TextView r = ui.text(ref, 13, ui.link, false);
                r.setPadding(0, ui.dp(4), 0, ui.dp(4));
                col.addView(r);
            }
        }
        return scroll;
    }

    private View buildAbout() {
        LinearLayout col = ui.column();
        ScrollView scroll = scrollColumn(col, 20);
        String version = "";
        try { version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) { }
        LinearLayout logo = ui.logo(true, 22);
        col.addView(logo);
        col.addView(ui.centered(L.t("Version ") + "\u2066" + version + "\u2069", 14, ui.sub, false));

        LinearLayout gift = ui.column(); // the dedication, set apart in a card
        gift.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
        gift.setBackground(ui.pill(ui.card, ui.divider, 16));
        gift.addView(ui.text("Sadaqah Jariyah", 18, ui.primary, true));
        TextView ded = ui.text("This app is completely free to use. It is published as Sadaqah Jariyah (ongoing charity) for Habiba Begum.", 16, ui.text, false);
        ded.setPadding(0, ui.dp(4), 0, ui.dp(8));
        gift.addView(ded);
        gift.addView(ui.text("Please remember her in your du'as.", 16, ui.text, false));
        col.addView(gift, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 16));

        col.addView(sectionTitle("Help make it better"));
        col.addView(body("This is a beta version. Please tell us what works, what does not, and any mistake you find in the names, meanings or sources. We take all feedback into account, and we appreciate your support in helping make this app better."));
        final String v = version;
        col.addView(ui.bigButton("Send feedback", x -> sendFeedback(v)));

        col.addView(sectionTitle("Free to use"));
        col.addView(body("No ads, no purchases, no account."));
        col.addView(sectionTitle("Sources"));
        col.addView(body("Explanations: based on al-Ghazali, al-Maqsad al-Asna; al-Khattabi, Sha'n al-Du'a; and al-Bayhaqi, al-Asma' wa al-Sifat. Verses in English: Marmaduke Pickthall (1930). "
                + "The hadith that Allah has ninety-nine names is in Sahih al-Bukhari (2736, 6410) and Sahih Muslim (2677). "
                + "Each name's page shows where it is from in the Qur'an or hadith."));
        col.addView(ui.smallButton("About the lists", x -> showMore(PAGE_S_LISTS)));
        col.addView(sectionTitle("Privacy"));
        col.addView(body("No tracking. Your progress and notes are kept on this phone (and in your own Android backup, if you use it). In Recite, your phone's speech service turns your voice into text. The app keeps no recording. Updated notes are downloaded from the app's GitHub page. Videos are played from YouTube."));
        col.addView(ui.smallButton("Privacy policy", x -> openWeb(getString(R.string.privacy_url))));
        col.addView(sectionTitle("Credits"));
        col.addView(body("Published by Mishkat Taiba."));
        col.addView(body("Qur'an word data: Quranic Arabic Corpus (corpus.quran.com)."));
        col.addView(body("Fonts: Scheherazade New, Noto Naskh Arabic, Noto Nastaliq Urdu and Reem Kufi, under the SIL Open Font License."));
        return scroll;
    }

    /** Opens the user's own email app with the version and phone filled in; if there is none, shows the address. */
    private void sendFeedback(String version) {
        String to = getString(R.string.feedback_email);
        String about = "\n\n\n---\nAsma ul Husna " + version + ", Android " + Build.VERSION.RELEASE + ", " + Build.MANUFACTURER + " " + Build.MODEL;
        Intent i = new Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:" + to
                + "?subject=" + android.net.Uri.encode("Asma ul Husna: feedback") + "&body=" + android.net.Uri.encode(about)));
        try {
            startActivity(i);
        } catch (Exception e) {
            new android.app.AlertDialog.Builder(this).setTitle(L.t("Send feedback")).setMessage(to)
                    .setPositiveButton(L.t("Done"), null).show();
        }
    }

    private void openWeb(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, url, Toast.LENGTH_LONG).show();
        }
    }

    private void setDaily(boolean on) {
        if (on && !DailyNotifier.canNotify(this) && Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
            return; // continues in onRequestPermissionsResult
        }
        prefs.setDailyOn(on);
        DailyNotifier.schedule(this);
        if (on) Toast.makeText(this, L.t("Name of the day is on."), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == REQ_MIC) { recite.onPermission(results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED); return; }
        if (code != REQ_NOTIFY) return;
        boolean granted = results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
        prefs.setDailyOn(granted);
        DailyNotifier.schedule(this);
        showMore(PAGE_S_DAILY);
        if (!granted) Toast.makeText(this, L.t("Notifications are blocked. Allow them in the phone's Settings → Apps → Asma ul Husna."),
                Toast.LENGTH_LONG).show();
    }

    private void recreateKeepingTab() {
        getIntent().putExtra("tab", tab);
        getIntent().putExtra("page", morePage);
        recreate();
    }

    private void pinWidget(Class<?> cls) {
        AppWidgetManager mgr = getSystemService(AppWidgetManager.class);
        if (mgr != null && mgr.isRequestPinAppWidgetSupported()) {
            mgr.requestPinAppWidget(new ComponentName(this, cls), null, null);
        } else {
            Toast.makeText(this, L.t("Long-press an empty spot on your home screen, tap Widgets, then find Asma ul Husna."),
                    Toast.LENGTH_LONG).show();
        }
    }

    private NumberPicker picker(String[] labels, int value) {
        NumberPicker p = new NumberPicker(this);
        p.setMinValue(1);
        p.setMaxValue(labels.length);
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
