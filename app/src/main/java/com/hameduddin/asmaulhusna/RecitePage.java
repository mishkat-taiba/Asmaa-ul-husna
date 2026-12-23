package com.hameduddin.asmaulhusna;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Recite: the study range as a grid, five names to a row, read right to left. Each box starts as a number;
 * as the phone hears a name its box fills in, wherever it is in the next few names, so saying several names
 * in one breath works. One or two names passed over turn amber at once (one short buzz); more and the grid
 * waits for the reciter to go back. A name whose box was opened to look at counts as missed.
 * No audio is kept; only which names were recited, for progress. The run itself survives the screen being
 * rebuilt (rotation, theme, language), because its state is held for the life of the app.
 *
 * Three ways, chosen at the top of the page:
 *   by voice           the phone listens to a run of names (above);
 *   by hand            no microphone: say a name, tap its box to check it, tap again if you had it wrong;
 *   call and response  the phone says one name and you say the next, in turn. The phone uses the recordings
 *                      when they are in the app, otherwise the phone's Arabic voice, otherwise it shows the name.
 */
public final class RecitePage implements RecognitionListener {
    private int PER_ROW = 5; // 5 on a phone; more on a wide screen, in fives
    static final int VOICE = 0, HAND = 1, CALL = 2;
    private static final int PHONE = 3; // call and response: a name the phone said

    // The run: static, so it survives the screen and this page being rebuilt (rotation, theme or language change).
    private static int mode = -1;
    private static int cur;         // call and response: the name whose turn it is
    private static Recite.Grid grid;
    private static final Set<Integer> peeked = new HashSet<>();  // boxes whose name is showing because they were tapped
    private static final Set<Integer> helped = new HashSet<>();  // boxes opened to look at: they count as missed
    private static int lastTapped = -1;   // by hand: the box tapped last, the one with the border
    private static int rangeKey = -1;
    private static String heard = "";
    private static boolean showNames, buzzOn = true;
    private static boolean helpOpen;      // this way's instructions, shown on first use and from its help button
    private static int[] subset;          // "Practise missed names": the positions in this run, or null for the range
    private static long startedAt, spentMs; // time spent reciting in this run
    private static String lastResult = ""; // the previous run's score, shown on the results card
    private boolean yourTurn, tapWait;
    private int tries;              // call and response: silences allowed before a turn counts as missed
    private TextToSpeech tts;
    private boolean ttsReady, ttsFailed;
    private Runnable afterSpeech;   // what to do once the phone has said a name
    private int speechToken;        // ignores the end of a name said before Pause or Start again

    private final Activity a;
    private final Runnable refresh;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private SpeechRecognizer recognizer;
    // Recognition on the phone itself (Android 13+ with Arabic downloaded) answers much sooner than the online service.
    private static Boolean onDevice;        // null = not yet checked
    private static boolean canDownload;     // Arabic can be downloaded for it
    private boolean want;          // the user pressed Start and has not paused
    private int used;              // words of the current utterance already handled
    private final java.util.List<String> seen = new java.util.ArrayList<>(); // those words, as they were handled
    private int errors;            // recognition errors in a row (no network, no Arabic, ...)
    private String message = "";
    private boolean messageWrong;
    private ScrollView scroll;
    private int scrollTo = -1;     // box to bring into view after the next redraw
    // The views of the page as built, so a name heard changes only its own box instead of rebuilding the page
    // (rebuilding several times a second is what made the grid jump and stutter).
    private Ui ui;
    private LinearLayout col;
    private LinearLayout[] boxes;
    private TextView[] boxNames, boxNums;
    private int[] painted;
    private TextView statusView, countView, heardView, mainButton;
    private int firstRow;          // index in col of the first row of the grid

    public RecitePage(Activity a, Runnable refresh) {
        this.a = a;
        this.refresh = refresh;
    }

    /** In a list where Allah is not numbered (Mishkat Taiba, Combined), a recitation from the start still opens with Allah. */
    private static boolean withAllah(Prefs p) { return subset == null && !Names.allahNumbered() && p.rangeFrom() == Names.first(); }
    private static int size(Prefs p) { return subset != null ? subset.length : p.rangeLen() + (withAllah(p) ? 1 : 0); }
    /** The name in box i. */
    private static int at(Prefs p, int i) {
        if (subset != null) return subset[i];
        return withAllah(p) ? (i == 0 ? 0 : p.nameAt(i - 1)) : p.nameAt(i);
    }

    /** Arriving on Recite from elsewhere: open at the top, not where the page was last scrolled. */
    void toTop() {
        scroll = null;
        scrollTo = -1;
    }

    private static int rangeKeyOf(Prefs p) { return p.rangeFrom() * 1000 + p.rangeLen() + Names.activeList() * 1000000; }

    private Recite.Grid grid(Prefs p) {
        if (grid == null || grid.size() != size(p)) {
            String[] ar = new String[size(p)];
            for (int i = 0; i < ar.length; i++) ar[i] = Names.arabic(at(p, i));
            grid = new Recite.Grid(ar);
        }
        return grid;
    }

    // ================================ Screen ================================

    public View build(Ui ui) {
        Prefs p = new Prefs(a);
        if (mode != p.reciteMode()) { stop(); mode = p.reciteMode(); rangeKey = -1; }
        int key = rangeKeyOf(p);
        if (key != rangeKey) { rangeKey = key; subset = null; reset(); }
        Recite.Grid g = grid(p);
        int len = g.size(), done = g.count(Recite.Grid.DONE), missed = g.count(Recite.Grid.MISSED);
        int next = g.next();
        awake(want && mode != HAND && !(mode == CALL ? cur >= len : g.finished()));

        this.ui = ui;
        colours(ui);
        PER_ROW = ui.columns(64, 5, true);
        LinearLayout col = ui.column();
        this.col = col;
        int oldY = scroll != null ? scroll.getScrollY() : 0;
        scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        col.setPadding(ui.dp(12), ui.dp(4), ui.dp(12), ui.dp(24));
        scroll.addView(col);

        // How to recite: chosen here, not in Settings
        View modes = Pickers.choice(ui, new String[]{"Voice", "By hand", "Take turns"}, mode, m -> {
            if (m == mode) return;
            stop();
            helpOpen = false; // the help belongs to the way it was opened for
            toTop(); // a different page: start at its top, with the switch in view
            new Prefs(a).setReciteMode(m);
            refresh.run();
        });
        modes.setPadding(0, 0, 0, ui.dp(6));
        col.addView(modes);
        TextView foot = ui.text(mode == HAND
                ? "Say a name, then tap its box to check. Tap again if you had it wrong. Hold a box to open the name."
                : mode == CALL
                ? "The phone says a name and you say the next. If you miss, it buzzes and says the right one. Hold a box to open the name."
                : "Recite at your own pace. One or two skipped names turn amber. Skip more and it waits for you to go back. Tap a box to peek; hold to open it.",
                12, ui.sub, false);
        foot.setLineSpacing(0, Ui.LINE_SMALL);

        // Settings for this way of reciting, each one button that switches between its two states
        if (mode == VOICE) {
            col.addView(pair(ui,
                    Pickers.toggle(ui, "Names", new String[]{"Hidden", "Shown"}, showNames ? 1 : 0, i -> { showNames = i == 1; refresh.run(); }),
                    Pickers.toggle(ui, "Vibrate", new String[]{"On", "Off"}, buzzOn ? 0 : 1, i -> { buzzOn = i == 0; refresh.run(); })));
        }
        if (mode == VOICE && canDownload) {
            col.addView(ui.smallButton("Download Arabic (faster)", v -> downloadArabic()),
                    ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 4));
        }
        if (mode == VOICE && onDevice != null) {
            TextView how = ui.text(onDevice ? "Recognition: on this phone." : "Recognition: online. Needs the internet.", 13, ui.sub, false);
            how.setPadding(ui.dp(4), ui.dp(2), ui.dp(4), ui.dp(6));
            col.addView(how);
        }

        if (mode == CALL) {
            col.addView(pair(ui,
                    Pickers.toggle(ui, "Starts", new String[]{"Phone", "Me"}, p.callPhoneFirst() ? 0 : 1,
                            i -> { stop(); new Prefs(a).setCallPhoneFirst(i == 0); reset(); refresh.run(); }),
                    Pickers.toggle(ui, "I answer", new String[]{"Aloud", "By tap"}, p.callByTap() ? 1 : 0,
                            i -> { boolean was = want; stop(); new Prefs(a).setCallByTap(i == 1); if (was) callStart(); else refresh.run(); })));
            col.addView(Pickers.toggle(ui, "Vibrate", new String[]{"On", "Off"}, buzzOn ? 0 : 1, i -> { buzzOn = i == 0; refresh.run(); }),
                    ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 2));
            // The phone's synthetic voice is a stand-in until the recordings are in the app
            LinearLayout note = ui.row();
            note.setGravity(Gravity.CENTER_VERTICAL);
            note.setPadding(ui.dp(12), ui.dp(8), ui.dp(8), ui.dp(8));
            note.setBackground(ui.pill(AMBER_FILL, AMBER_EDGE, 12));
            TextView nt = ui.text("Experimental: the phone's computer voice stands in until real recordings of the names are added.", 13, ui.text, false);
            nt.setLineSpacing(0, Ui.LINE_SMALL);
            note.addView(nt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView change = ui.text("Change voice", 13, ui.link, true);
            change.setPadding(ui.dp(10), ui.dp(8), ui.dp(4), ui.dp(8));
            change.setOnClickListener(v -> voiceDialog());
            note.addView(change);
            if (!AudioPlayer.hasAudio(a, at(p, 0))) col.addView(note, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 6));
        }

        // Status line: listening or not, and the count
        LinearLayout top = ui.row();
        top.setPadding(ui.dp(4), 0, ui.dp(4), ui.dp(6));
        String status = !message.isEmpty() ? message : statusText(p);
        TextView st = ui.text(status, 13, messageWrong || (mode == VOICE && g.holding && want) ? AMBER_TEXT : want ? ui.link : ui.sub, want);
        st.setSingleLine(true); // one line whatever it says, so nothing below moves
        st.setEllipsize(android.text.TextUtils.TruncateAt.END);
        statusView = st;
        top.addView(st, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Ui.fitOneLine(st, 10.5f);
        countView = ui.text(countText(p, g), 13, ui.text, true);
        top.addView(countView);
        android.widget.ImageView help = new android.widget.ImageView(a);
        help.setImageResource(R.drawable.ic_help);
        help.setColorFilter(ui.sub);
        help.setPadding(ui.dp(10), ui.dp(6), ui.dp(2), ui.dp(6));
        help.setContentDescription(L.t("How Recite works"));
        help.setOnClickListener(v -> { helpOpen = !helpOpen; refresh.run(); });
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(help, new LinearLayout.LayoutParams(ui.dp(36), ui.dp(36)));
        col.addView(top);
        // This way's instructions, just under the help button that opens them; shown by themselves on first use
        if (!p.reciteHelpSeen(mode)) helpOpen = true;
        if (helpOpen) {
            LinearLayout card = ui.column();
            card.setPadding(ui.dp(14), ui.dp(10), ui.dp(14), ui.dp(6));
            card.setBackground(ui.pill(ui.card, ui.divider, 12));
            card.addView(foot);
            TextView ok = ui.text("Got it", 14, ui.link, true);
            ok.setPadding(0, ui.dp(8), 0, ui.dp(8));
            ok.setOnClickListener(v -> { new Prefs(a).setReciteHelpSeen(mode); helpOpen = false; refresh.run(); });
            card.addView(ok);
            col.addView(card, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));
        }
        if (subset != null) { // practising only the names missed last time
            LinearLayout pr = ui.row();
            pr.setGravity(Gravity.CENTER_VERTICAL);
            pr.setPadding(ui.dp(4), 0, ui.dp(4), ui.dp(6));
            pr.addView(ui.text("Practising the names you missed.", 13, ui.sub, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView all = ui.text("All names", 13, ui.link, true);
            all.setPadding(ui.dp(10), ui.dp(8), ui.dp(4), ui.dp(8));
            all.setOnClickListener(v -> { stop(); subset = null; reset(); refresh.run(); });
            pr.addView(all);
            col.addView(pr);
        }
        // The result sits above the grid, where it is seen without scrolling past 99 boxes
        boolean over = mode == CALL ? cur >= len : g.finished();
        // Only at the end of a run: pausing leaves the page exactly as it was (missed names are already amber)
        if (over) {
            col.addView(summary(ui, p, g), ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 4));
        }
        firstRow = col.getChildCount();
        boxes = new LinearLayout[len];
        boxNames = new TextView[len];
        boxNums = new TextView[len];
        painted = new int[len];

        // The grid
        for (int r = 0; r * PER_ROW < len; r++) {
            LinearLayout row = ui.row();
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); // the names read right to left in both languages
            for (int c = 0; c < PER_ROW; c++) {
                int i = r * PER_ROW + c;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ui.dp(58), 1);
                lp.setMargins(ui.dp(2), ui.dp(2), ui.dp(2), ui.dp(2));
                if (i >= len) { row.addView(new android.widget.Space(a), lp); continue; }
                row.addView(box(ui, p, g, i, next), lp);
            }
            col.addView(row);
        }


        // Controls
        LinearLayout row = ui.row();
        // One button at a time: Start, then Pause while running; Continue and Start again only once paused.
        mainButton = null;
        boolean started = mode == CALL ? cur > 0 || done + missed > 0 : done + missed > 0;
        boolean ended = mode == CALL ? cur >= len : g.finished();
        Runnable go = () -> { if (mode == CALL) callStart(); else start(); };
        Runnable again = () -> { stop(); reset(); refresh.run(); };
        if (mode == HAND) {
            if (started) row.addView(ui.outlineButton("Start again", v -> again.run()), ui.weight());
        } else if (want && mode == CALL && tapWait) {
            row.addView(ui.outlineButton("I had it wrong", v -> callTap(cur)), ui.weight());
            row.addView(ui.bigButton("Pause", v -> pause()), ui.weight());
        } else if (want) {
            row.addView(ui.bigButton("Pause", v -> pause()), ui.weight());
        } else if (ended) {
            row.addView(ui.bigButton("Start again", v -> { again.run(); go.run(); }), ui.weight());
        } else if (started) {
            row.addView(ui.bigButton("Continue", v -> go.run()), ui.weight());
            row.addView(ui.outlineButton("Start again", v -> { again.run(); go.run(); }), ui.weight());
        } else {
            row.addView(ui.bigButton("Start", v -> go.run()), ui.weight());
        }
        // The buttons stay at the bottom of the screen while the grid scrolls
        LinearLayout bar = ui.column();
        heardView = null;
        if (mode != HAND) { // what the phone heard last, always in view; the label stays, the words keep their latest end
            LinearLayout hr = ui.row();
            hr.setGravity(Gravity.CENTER_VERTICAL);
            hr.setPadding(ui.dp(8), ui.dp(6), ui.dp(8), 0);
            hr.addView(ui.text(L.t("Heard: "), 13, ui.sub, false));
            TextView h = ui.arabic(heard.isEmpty() ? "…" : heard, 15, ui.text);
            h.setSingleLine(true);
            h.setEllipsize(android.text.TextUtils.TruncateAt.START);
            h.setTextDirection(View.TEXT_DIRECTION_RTL);
            h.setPadding(ui.dp(6), 0, 0, 0);
            heardView = h;
            hr.addView(h, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            bar.addView(hr);
        }
        bar.addView(row);
        bar.setPadding(ui.dp(8), ui.dp(2), ui.dp(8), ui.dp(4));
        bar.setBackgroundColor(ui.bg);
        bar.setElevation(ui.dp(6));
        // Keep the reciter's row in view; otherwise stay where the reader was.
        final int target = scrollTo, keep = oldY;
        scrollTo = -1;
        final ScrollView sv = scroll;
        sv.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() { // placed before the first frame is drawn, so the page never jumps
                sv.getViewTreeObserver().removeOnPreDrawListener(this);
                sv.scrollTo(0, keep);
                if (target >= 0 && want) follow(target, false); // only follow the reciter while a run is going
                return true;
            }
        });
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return root;
    }

    private LinearLayout pair(Ui ui, View x, View y) {
        LinearLayout r = ui.row();
        r.addView(x, ui.weight());
        r.addView(y, ui.weight());
        r.setPadding(0, 0, 0, ui.dp(4));
        return r;
    }

    // Light themes: amber text 5.3:1 on its box (WCAG AA). Dark themes: lighter text, stronger fills.
    private int GREEN_FILL = 0x332E7D32, AMBER_FILL = 0x40E0A030, AMBER_EDGE = 0xFFE0A030, AMBER_TEXT = 0xFF8A5200;

    private void colours(Ui ui) {
        if (ui.dark) { GREEN_FILL = 0x554CAF50; AMBER_FILL = 0x55E0A030; AMBER_EDGE = 0xFFE8B04A; AMBER_TEXT = 0xFFF2C478; }
        else { GREEN_FILL = 0x332E7D32; AMBER_FILL = 0x40E0A030; AMBER_EDGE = 0xFFE0A030; AMBER_TEXT = 0xFF8A5200; }
    }

    private View box(Ui ui, Prefs p, Recite.Grid g, int i, int next) {
        LinearLayout box = ui.column();
        box.setGravity(Gravity.CENTER);
        TextView num = ui.centered(Names.num(at(p, i)), 11, ui.sub, false);
        num.setIncludeFontPadding(false);
        box.addView(num);
        boxNums[i] = num;
        // Shrinks to fit, and a name of several words may take two lines, so it is never cut off
        TextView name = ui.arabic("", 15, ui.primary);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        name.setIncludeFontPadding(false);
        name.setLineSpacing(0, 0.95f);
        name.setPadding(ui.dp(3), 0, ui.dp(3), 0);
        name.setAutoSizeTextTypeUniformWithConfiguration(8, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        box.addView(name, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(36)));
        boxes[i] = box;
        boxNames[i] = name;
        painted[i] = -1;
        paint(p, g, i, mode == CALL ? cur : mode == HAND ? lastTapped : next);
        // Tap a box to see its name, again to hide it; press and hold to open its page.
        if (mode == HAND) box.setOnClickListener(v -> handTap(i));
        else if (mode == CALL) box.setOnClickListener(v -> callTap(i));
        else box.setOnClickListener(v -> peek(i));
        box.setOnLongClickListener(v -> { a.startActivity(DetailActivity.intent(a, at(p, i))); return true; });
        return box;
    }

    /** Colours and text of one box; skipped when nothing about it has changed. */
    private void paint(Prefs p, Recite.Grid g, int i, int here) {
        int s = g.state[i];
        boolean show = s == Recite.Grid.DONE || s == PHONE || peeked.contains(i)
                || (mode == VOICE && showNames) || (mode != VOICE && s == Recite.Grid.MISSED);
        boolean edgeOn = i == here && (want || mode == HAND);
        int sig = s * 16 + (show ? 8 : 0) + (edgeOn ? 4 : 0) + (peeked.contains(i) ? 2 : 0) + (i == here && want ? 1 : 0);
        if (painted[i] == sig) return;
        painted[i] = sig;
        int fill = s == Recite.Grid.DONE ? (mode == HAND ? ui.card : GREEN_FILL) : s == Recite.Grid.MISSED ? AMBER_FILL
                : s == PHONE ? (ui.accent & 0x00FFFFFF) | 0x1F000000 : ui.card;
        int edge = edgeOn ? ui.accent : s == Recite.Grid.MISSED ? AMBER_EDGE : ui.divider;
        boxes[i].setBackground(ui.pill(fill, edge, 10));
        // A box opened to look at, or missed, shows the vowelled name: that is when the learner needs it.
        boolean vowels = peeked.contains(i) || s == Recite.Grid.MISSED;
        boxNames[i].setText(show ? (vowels ? Names.arabic(at(p, i)) : Names.arabicPlain(at(p, i))) : "");
        boxNames[i].setTextColor(s == Recite.Grid.MISSED ? AMBER_TEXT : s == PHONE ? ui.sub : ui.primary);
        // A mark as well as the colour, so the state does not depend on telling colours apart
        String n = Names.num(at(p, i));
        String mark = s == Recite.Grid.DONE ? "✓" : s == Recite.Grid.MISSED ? "✗" : "";
        boxNums[i].setText(mark.isEmpty() ? n : n.isEmpty() ? mark : n + " " + mark);
        boxNums[i].setTextColor(s == Recite.Grid.MISSED ? AMBER_TEXT : ui.sub);
        // What a screen reader says: the number, the name only if it is showing, and the state
        String state = s == Recite.Grid.DONE ? "recited" : s == Recite.Grid.MISSED ? "missed"
                : s == PHONE ? "said by the phone" : i == here && want ? "next" : "not yet";
        boxes[i].setContentDescription((n.isEmpty() ? "" : n + ", ")
                + (show ? Names.title(at(p, i)) + ", " : "") + L.t(state));
    }

    /** Voice: tapping a box shows its name; a name looked at before it was recited counts as missed. */
    private void peek(int i) {
        Prefs p = new Prefs(a);
        Recite.Grid g = grid(p);
        if (peeked.remove(i)) { update(); return; }
        peeked.add(i);
        // Looking before a run has begun is just looking; once reciting has started, a name looked at counts as missed
        boolean begun = want || g.count(Recite.Grid.DONE) + g.count(Recite.Grid.MISSED) > 0;
        if (begun && g.state[i] != Recite.Grid.DONE && helped.add(i)) {
            if (g.state[i] == Recite.Grid.TODO) { g.state[i] = Recite.Grid.MISSED; record(p, i, false); }
        }
        update();
    }

    /** "10 / 99": the opening Allah box (in lists where Allah is not numbered) is not counted, so the total matches the list. */
    private String countText(Prefs p, Recite.Grid g) {
        int skip = withAllah(p) ? 1 : 0, done = 0, missed = 0;
        for (int i = skip; i < g.size(); i++) {
            if (g.state[i] == Recite.Grid.DONE) done++;
            else if (g.state[i] == Recite.Grid.MISSED) missed++;
        }
        int out = mode == CALL ? yours(p, g.size()) : g.size() - skip;
        // Kept left to right in Arabic too ("0 / 100", not "100 / 0")
        return "\u2066" + done + " / " + out + "\u2069" + (missed > 0 ? "  ·  " + L.t("Missed: ") + missed : "");
    }

    /**
     * Shows a change in place: the boxes that changed, the status line, the count and what was heard.
     * Rebuilds the page only when it is not on screen.
     */
    private void update() {
        if (boxes == null || scroll == null || !scroll.isAttachedToWindow()) { refresh.run(); return; }
        Prefs p = new Prefs(a);
        Recite.Grid g = grid(p);
        if (boxes.length != g.size()) { refresh.run(); return; }
        int here = mode == CALL ? cur : mode == HAND ? lastTapped : g.next();
        for (int i = 0; i < boxes.length; i++) paint(p, g, i, here);
        statusView.setText(!message.isEmpty() ? message : statusText(p));
        statusView.setTextColor(messageWrong || (mode == VOICE && g.holding && want) ? AMBER_TEXT : want ? ui.link : ui.sub);
        countView.setText(countText(p, g));
        if (heardView != null) heardView.setText(heard.isEmpty() ? "…" : heard);
        if (scrollTo >= 0) { follow(scrollTo, true); scrollTo = -1; }
    }

    /** Brings the row of box i into view, only when it has moved low on the screen or out of sight. */
    private void follow(int i, boolean smooth) {
        int rowIndex = firstRow + i / PER_ROW;
        if (scroll == null || col == null || col.getChildCount() <= rowIndex) return;
        View row = col.getChildAt(rowIndex);
        int h = scroll.getHeight(), y = scroll.getScrollY(), top = row.getTop();
        if (h == 0 || (top >= y && top + row.getHeight() <= y + h * 0.6f)) return;
        int to = Math.max(0, top - h / 3);
        if (smooth) scroll.smoothScrollTo(0, to); else scroll.scrollTo(0, to);
    }

    /** Paused with names missed: which ones. At the end of a run: the result, the time, last time, and a next step. */
    private View summary(Ui ui, Prefs p, Recite.Grid g) {
        LinearLayout c = ui.column();
        c.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        c.setBackground(ui.pill(ui.card, ui.divider, 14));
        int skip = withAllah(p) ? 1 : 0, missed = 0, done = 0;
        for (int i = skip; i < g.size(); i++) {
            if (g.state[i] == Recite.Grid.MISSED) missed++;
            else if (g.state[i] == Recite.Grid.DONE) done++;
        }
        boolean over = mode == CALL ? cur >= g.size() : g.finished();
        if (over) {
            int out = mode == CALL ? yours(p, g.size()) : g.size() - skip;
            TextView head = ui.text(missed == 0 ? L.t("Completed. Alhamdulillah.")
                    : L.t("Recited ") + done + L.t(" of ") + out, 16, ui.primary, true);
            head.setAccessibilityHeading(true);
            c.addView(head);
            StringBuilder line = new StringBuilder();
            if (spentMs > 0) line.append(L.t("Time: ")).append(spentMs / 60000).append(':').append(String.format(Locale.ROOT, "%02d", (spentMs / 1000) % 60));
            if (!lastResult.isEmpty()) { if (line.length() > 0) line.append("  ·  "); line.append(L.t("Last time: ")).append(lastResult); }
            if (line.length() > 0) {
                TextView t = ui.text(line.toString(), 13, ui.sub, false);
                t.setPadding(0, ui.dp(4), 0, ui.dp(4));
                c.addView(t);
            }
        }
        if (missed > 0) {
            c.addView(ui.text(over ? "Missed: " : "Missed so far: ", 14, ui.text, true));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < g.size(); i++) {
                if (g.state[i] != Recite.Grid.MISSED) continue;
                if (sb.length() > 0) sb.append("  ·  ");
                sb.append(Names.label(at(p, i))).append(' ').append(Names.arabic(at(p, i)));
            }
            TextView t = ui.arabic(sb.toString(), Ui.AR_BODY, AMBER_TEXT);
            ui.arabicLines(t);
            c.addView(t);
            if (over) {
                TextView again = ui.smallButton("Practise the missed names", v -> practiseMissed());
                c.addView(again, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 8));
            }
        }
        return c;
    }

    /** A new run of only the names missed in this one, keeping their own numbers. */
    private void practiseMissed() {
        Prefs p = new Prefs(a);
        Recite.Grid g = grid(p);
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int i = 0; i < g.size(); i++) if (g.state[i] == Recite.Grid.MISSED) out.add(at(p, i));
        if (out.isEmpty()) return;
        stop();
        int[] arr = new int[out.size()];
        for (int k = 0; k < arr.length; k++) arr[k] = out.get(k);
        subset = arr;
        reset();
        refresh.run();
    }

    /** The end of a run: keeps its score for next time, and remembers the last one to show beside it. */
    private void finished(Prefs p) {
        Recite.Grid g = grid(p);
        int skip = withAllah(p) ? 1 : 0, done = 0;
        for (int i = skip; i < g.size(); i++) if (g.state[i] == Recite.Grid.DONE) done++;
        int out = mode == CALL ? yours(p, g.size()) : g.size() - skip;
        String key = mode + ":" + rangeKey + (subset != null ? ":practice" : "");
        lastResult = p.reciteLast(key);
        p.setReciteLast(key, done + L.t(" of ") + out);
        StringBuilder missed = new StringBuilder();
        for (int i = 0; i < g.size(); i++) if (g.state[i] == Recite.Grid.MISSED) {
            if (missed.length() > 0) missed.append(',');
            missed.append(at(p, i));
        }
        p.setReciteFinished("\u2066" + done + " / " + out + "\u2069", missed.toString());
    }

    /** For Home: a run that was started and not finished, as "37 of 99", or null. */
    static String paused(Prefs p) {
        if (grid == null || (mode == CALL ? cur >= grid.size() : grid.finished())) return null;
        int done = 0;
        for (int i = 0; i < grid.size(); i++) if (grid.state[i] == Recite.Grid.DONE) done++;
        return done == 0 ? null : done + L.t(" of ") + (grid.size() - (withAllah(p) ? 1 : 0));
    }

    /** From Home: a run of only the given names (the ones missed last time). */
    static void practise(Prefs p, int[] positions) {
        if (positions.length == 0) return;
        rangeKey = rangeKeyOf(p); // so the page does not take this for a change of range and start over
        subset = positions;
        grid = null;
        peeked.clear();
        helped.clear();
        spentMs = 0;
        lastResult = "";
        cur = 0;
        lastTapped = -1;
        heard = "";
    }

    private void reset() {
        grid = null;
        peeked.clear();
        helped.clear();
        spentMs = 0;
        lastResult = "";
        used = 0; seen.clear();
        heard = "";
        message = "";
        messageWrong = false;
        scrollTo = -1;
        cur = 0;
        lastTapped = -1;
        yourTurn = tapWait = false;
    }

    private String statusText(Prefs p) {
        if (mode == HAND) return L.t("Say the next name, then tap its box.");
        if (mode == CALL) {
            if (!want) return L.t("Tap Start. The phone and you take turns.");
            if (!yourTurn) return L.t("The phone is saying a name…");
            return L.t(p.callByTap() ? "Your turn. Say the next name, then tap its box." : "Your turn. Say the next name.");
        }
        Recite.Grid g = grid(p);
        if (want && g.holding && g.next() >= 0) return L.t("Go back to ") + Names.label(at(p, g.next()));
        return L.t(want ? "Listening…" : "Tap Start, then recite the names in order.");
    }

    /** Call and response: how many of the names are yours to say. */
    private int yours(Prefs p, int len) {
        int n = 0;
        for (int i = withAllah(p) ? 1 : 0; i < len; i++) if (!phoneSays(p, i)) n++;
        return n;
    }

    private boolean phoneSays(Prefs p, int i) {
        return (i % 2 == 0) == p.callPhoneFirst();
    }

    private void record(Prefs p, int i, boolean ok) {
        Mastery m = p.mastery();
        m.record(at(p, i), ok);
        p.setMastery(m);
    }

    // ================================ By hand ================================

    /** First tap: you had it (green, and the name shows). Again: you did not (amber). Again: back to green. */
    private void handTap(int i) {
        Prefs p = new Prefs(a);
        Recite.Grid g = grid(p);
        int s = g.state[i];
        if (s == Recite.Grid.TODO) { g.state[i] = Recite.Grid.DONE; record(p, i, true); }
        else if (s == Recite.Grid.DONE) { g.state[i] = Recite.Grid.MISSED; record(p, i, false); }
        else g.state[i] = Recite.Grid.DONE;
        if (i > g.furthest) g.furthest = i;
        lastTapped = i;
        int n = g.next();
        scrollTo = n < 0 ? -1 : n;
        if (g.finished()) { finished(p); refresh.run(); } else update(); // the summary appears once every box is marked
    }

    // ================================ Call and response ================================

    private void callStart() {
        Prefs p = new Prefs(a);
        boolean voice = !p.callByTap();
        if (voice && a.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            askMic();
            return; // continues in onPermission
        }
        if (voice && !SpeechRecognizer.isRecognitionAvailable(a)) {
            showMessage(L.t("Speech recognition is not available on this phone. Choose Reply by tap."), true);
            return;
        }
        Recite.Grid g = grid(p);
        if (cur >= g.size()) reset();
        want = true;
        startedAt = System.currentTimeMillis();
        errors = 0;
        message = "";
        messageWrong = false;
        callStep();
        refresh.run();
    }

    /** Whose turn is it: the phone says its name, or waits for yours. */
    private void callStep() {
        if (!want) return;
        Prefs p = new Prefs(a);
        Recite.Grid g = grid(p);
        yourTurn = tapWait = false;
        if (cur >= g.size()) { // the end of the range
            stop();
            finished(p);
            message = "";
            scrollTo = g.size() - 1;
            refresh.run();
            return;
        }
        scrollTo = cur;
        if (phoneSays(p, cur)) {
            g.state[cur] = PHONE;
            update();
            speak(at(p, cur), () -> { cur++; callStep(); });
            return;
        }
        yourTurn = true;
        tries = 0;
        update();
        if (!p.callByTap()) handler.postDelayed(this::restartListening, 450); // let the phone's voice die away first
    }

    /** Your name was right. */
    private void callRight() {
        if (!want || !yourTurn) return;
        Prefs p = new Prefs(a);
        yourTurn = false;
        cancelListening();
        boolean looked = helped.contains(cur); // looked at first: counts as missed
        grid(p).state[cur] = looked ? Recite.Grid.MISSED : Recite.Grid.DONE;
        record(p, cur, !looked);
        cur++;
        update();
        handler.postDelayed(this::callStep, 300);
    }

    /** Your name was wrong or did not come: buzz, the phone says it, and on to the next. */
    private void callWrong() {
        if (!want || !yourTurn) return;
        Prefs p = new Prefs(a);
        yourTurn = false;
        cancelListening();
        grid(p).state[cur] = Recite.Grid.MISSED;
        record(p, cur, false);
        if (buzzOn) buzz();
        update();
        speak(at(p, cur), () -> { cur++; callStep(); });
    }

    /** Answering by tapping: tap the box once you have said the name; tap it again quickly if you had it wrong. */
    private void callTap(int i) {
        Prefs p = new Prefs(a);
        Recite.Grid g = grid(p);
        if (want && yourTurn && p.callByTap() && i == cur) {
            yourTurn = false;
            tapWait = true;
            g.state[i] = Recite.Grid.DONE;
            record(p, i, true);
            refresh.run(); // shows "I had it wrong" for a moment
            handler.postDelayed(() -> { if (tapWait) { tapWait = false; cur++; callStep(); refresh.run(); } }, 2500);
            return;
        }
        if (tapWait && i == cur && g.state[i] == Recite.Grid.DONE) { // "I had it wrong"
            tapWait = false;
            handler.removeCallbacksAndMessages(null);
            g.state[i] = Recite.Grid.MISSED;
            record(p, i, false);
            refresh.run();
            speak(at(p, i), () -> { cur++; callStep(); refresh.run(); });
            return;
        }
        if (peeked.remove(i)) { update(); return; }
        peeked.add(i);
        if (g.state[i] == Recite.Grid.TODO && !phoneSays(p, i)) helped.add(i);
        update();
    }

    private void callHeard(String text, boolean last) {
        if (!yourTurn) return;
        heard = text;
        Prefs p = new Prefs(a);
        String[] w = Recite.words(text);
        if (Recite.says(w, Recite.tokens(Names.arabic(at(p, cur))))) { callRight(); return; }
        if (!last) { update(); return; }
        if (w.length == 0 && tries++ < 1) { restartListening(); return; }
        callWrong();
    }

    // ================================ The phone's voice ================================

    /** Says a name: the app's recording if there is one, else the phone's Arabic voice, else shows it for a moment. */
    private void speak(int idx, Runnable then) {
        final int token = ++speechToken;
        Runnable after = () -> { if (token == speechToken && want) then.run(); };
        if (AudioPlayer.hasAudio(a, idx)) {
            AudioPlayer pl = AudioPlayer.get(a);
            if (pl.play(new int[]{idx}, 1)) {
                pl.setListener((playing, n) -> {
                    if (playing) return;
                    pl.setListener(null);
                    handler.postDelayed(after, 250);
                });
                return;
            }
        }
        afterSpeech = after;
        String text = Names.arabic(idx);
        withVoice(ok -> {
            if (!ok) {
                Runnable go = afterSpeech;
                afterSpeech = null;
                if (go != null) handler.postDelayed(go, 1500); // shown on screen instead of said
                return;
            }
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "n" + token);
        });
    }

    private interface Ready { void run(boolean ok); }
    private final java.util.List<Ready> waiting = new java.util.ArrayList<>();
    private final java.util.List<android.speech.tts.Voice> arabicVoices = new java.util.ArrayList<>();

    /**
     * Starts the phone's text-to-speech, preferring Google's engine (its Arabic voices are native speakers),
     * with the Arabic voice chosen under "Phone's voice". ok is false when the phone has no Arabic voice.
     */
    private void withVoice(Ready r) {
        if (ttsFailed) { r.run(false); return; }
        if (tts != null && ttsReady) { r.run(true); return; }
        waiting.add(r);
        if (tts != null) return; // still starting
        tts = new TextToSpeech(a.getApplicationContext(), st -> handler.post(() -> {
            if (tts == null) return;
            boolean ok = st == TextToSpeech.SUCCESS && chooseVoice();
            if (!ok) {
                ttsFailed = true;
                try { tts.shutdown(); } catch (Exception ignored) { }
                tts = null;
                showMessage(L.t("This phone has no Arabic voice, so the phone's names are shown instead of said."), false);
                message = "";
            } else {
                tts.setSpeechRate(0.8f);
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) { }
                    @Override public void onDone(String id) { done(); }
                    @Override public void onError(String id) { done(); }
                    private void done() {
                        handler.post(() -> {
                            Runnable go = afterSpeech;
                            afterSpeech = null;
                            if (go != null) handler.postDelayed(go, 250);
                        });
                    }
                });
                ttsReady = true;
            }
            java.util.List<Ready> w = new java.util.ArrayList<>(waiting);
            waiting.clear();
            for (Ready x : w) x.run(ok);
        }), "com.google.android.tts"); // falls back to the phone's own engine when Google's is not installed
    }

    /** Lists the Arabic voices installed, and uses the one chosen (else the first on the phone itself). */
    private boolean chooseVoice() {
        arabicVoices.clear();
        try {
            java.util.Set<android.speech.tts.Voice> all = tts.getVoices();
            if (all != null) for (android.speech.tts.Voice v : all) {
                if (!"ar".equals(v.getLocale().getLanguage())) continue;
                if (v.getFeatures() != null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
                arabicVoices.add(v);
            }
        } catch (Exception ignored) { }
        // On the phone first, then by name, so "Voice 1, 2 ..." stay the same from one day to the next
        java.util.Collections.sort(arabicVoices, (x, y) -> x.isNetworkConnectionRequired() != y.isNetworkConnectionRequired()
                ? (x.isNetworkConnectionRequired() ? 1 : -1) : x.getName().compareTo(y.getName()));
        String want = new Prefs(a).callVoice();
        for (android.speech.tts.Voice v : arabicVoices) if (v.getName().equals(want)) return tts.setVoice(v) == TextToSpeech.SUCCESS;
        if (!arabicVoices.isEmpty()) return tts.setVoice(arabicVoices.get(0)) == TextToSpeech.SUCCESS;
        return tts.setLanguage(new Locale("ar")) >= 0;
    }

    /** "Phone's voice": the Arabic voices on this phone; tapping one says a name with it, and keeps it. */
    private void voiceDialog() {
        if (want) pause();
        withVoice(ok -> {
            if (!ok || arabicVoices.isEmpty()) {
                new android.app.AlertDialog.Builder(a)
                        .setMessage(L.t("This phone has no Arabic voice. Install Google's Speech Services from the Play Store and add Arabic in its settings."))
                        .setPositiveButton(L.t("OK"), null).show();
                return;
            }
            String[] labels = new String[arabicVoices.size()];
            int checked = -1;
            String cur = new Prefs(a).callVoice();
            for (int i = 0; i < labels.length; i++) {
                android.speech.tts.Voice v = arabicVoices.get(i);
                String region = v.getLocale().getCountry();
                labels[i] = L.t("Voice ") + (i + 1) + (region.isEmpty() ? "" : "  (" + region + ")")
                        + (v.isNetworkConnectionRequired() ? "  · " + L.t("needs the internet") : "");
                if (v.getName().equals(cur)) checked = i;
            }
            new android.app.AlertDialog.Builder(a)
                    .setTitle(L.t("Tap a voice to hear it"))
                    .setSingleChoiceItems(labels, checked, (d, w) -> {
                        android.speech.tts.Voice v = arabicVoices.get(w);
                        new Prefs(a).setCallVoice(v.getName());
                        tts.setVoice(v);
                        afterSpeech = null;
                        tts.speak("الرَّحْمَنُ الرَّحِيمُ", TextToSpeech.QUEUE_FLUSH, null, "sample");
                    })
                    .setPositiveButton(L.t("Done"), null)
                    .show();
        });
    }

    // ================================ Listening ================================

    private void start() {
        if (a.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            askMic();
            return; // continues in onPermission
        }
        if (!SpeechRecognizer.isRecognitionAvailable(a)) {
            showMessage(L.t("Speech recognition is not available on this phone."), true);
            return;
        }
        if (onDevice == null) { checkOnDevice(this::start); return; }
        if (grid != null && grid.finished()) reset();
        if (grid != null && grid.count(Recite.Grid.DONE) + grid.count(Recite.Grid.MISSED) == 0) peeked.clear(); // a fresh run starts hidden
        want = true;
        startedAt = System.currentTimeMillis();
        errors = 0;
        message = "";
        messageWrong = false;
        restartListening();
        refresh.run();
    }

    private static Intent arabicIntent() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA");
        return i;
    }

    /** Whether Arabic can be recognised on the phone itself; then goes on. */
    private void checkOnDevice(Runnable then) {
        onDevice = false;
        if (Build.VERSION.SDK_INT < 33 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(a)) { then.run(); return; }
        final SpeechRecognizer probe;
        try { probe = SpeechRecognizer.createOnDeviceSpeechRecognizer(a); } catch (Exception e) { then.run(); return; }
        final boolean[] once = {false};
        Runnable go = () -> {
            if (once[0]) return;
            once[0] = true;
            try { probe.destroy(); } catch (Exception ignored) { }
            then.run();
        };
        try {
            probe.checkRecognitionSupport(arabicIntent(), a.getMainExecutor(), new android.speech.RecognitionSupportCallback() {
                @Override public void onSupportResult(android.speech.RecognitionSupport r) {
                    onDevice = hasArabic(r.getInstalledOnDeviceLanguages());
                    canDownload = !onDevice && (hasArabic(r.getSupportedOnDeviceLanguages()) || hasArabic(r.getPendingOnDeviceLanguages()));
                    go.run();
                }
                @Override public void onError(int error) { go.run(); }
            });
            handler.postDelayed(go, 1500); // a phone that never answers
        } catch (Exception e) {
            go.run();
        }
    }

    private static boolean hasArabic(java.util.List<String> langs) {
        if (langs != null) for (String l : langs) if (l != null && l.toLowerCase(Locale.ROOT).startsWith("ar")) return true;
        return false;
    }

    /** Asks the phone to download Arabic for recognition on the phone itself. */
    private void downloadArabic() {
        if (Build.VERSION.SDK_INT < 33) return;
        try {
            SpeechRecognizer r = SpeechRecognizer.createOnDeviceSpeechRecognizer(a);
            r.triggerModelDownload(arabicIntent());
            handler.postDelayed(r::destroy, 3000);
            canDownload = false;
            onDevice = null; // checked again at the next Start
            showMessage(L.t("Downloading Arabic. Once it is on the phone, names will show sooner."), false);
            message = "";
        } catch (Exception e) {
            showMessage(L.t("The download could not be started on this phone."), true);
        }
    }

    /** Says why the microphone is needed before Android asks for it. */
    private void askMic() {
        new android.app.AlertDialog.Builder(a)
                .setTitle(L.t("Allow the microphone"))
                .setMessage(L.t("Recite listens while you say the names, to mark the ones you know. Your voice goes to your phone's own speech service (on most phones, Google's), which turns it into text, on the phone or on its servers. This app keeps no recording. Android will ask you next."))
                .setPositiveButton(L.t("Continue"), (d, w) ->
                        a.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MainActivity.REQ_MIC))
                .setNegativeButton(L.t("Not now"), null)
                .show();
    }

    public void onPermission(boolean granted) {
        if (granted) { if (mode == CALL) callStart(); else start(); }
        else showMessage(L.t("The microphone is needed to listen to your recitation."), true);
    }

    private void pause() {
        if (mode == CALL && !tapWait) {
            Recite.Grid g = grid(new Prefs(a));
            if (cur < g.size() && g.state[cur] == PHONE) g.state[cur] = Recite.Grid.TODO; // said again on Continue
        }
        stop();
        message = L.t("Paused");
        messageWrong = false;
        refresh.run();
    }

    /**
     * The screen stays on only while a run is going in Voice or Take turns: between names the phone is not
     * touched. By hand is tapping all the time, and a paused or stopped run follows the phone's own timeout.
     */
    private void awake(boolean on) {
        int f = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        if (on) a.getWindow().addFlags(f); else a.getWindow().clearFlags(f);
    }

    /** Stops listening (leaving the page, or the app going to the background). */
    public void stop() {
        if (want) spentMs += System.currentTimeMillis() - startedAt;
        want = false;
        awake(false);
        yourTurn = false;
        if (tapWait) { tapWait = false; cur++; } // the tapped name stands
        speechToken++;
        afterSpeech = null;
        handler.removeCallbacksAndMessages(null);
        if (recognizer != null) {
            try { recognizer.cancel(); recognizer.destroy(); } catch (Exception ignored) { }
            recognizer = null;
        }
        if (tts != null) {
            try { tts.stop(); tts.shutdown(); } catch (Exception ignored) { }
            tts = null;
            ttsReady = false;
        }
        AudioPlayer pl = AudioPlayer.get(a);
        if (mode == CALL && pl.isPlaying()) { pl.setListener(null); pl.stop(); }
    }

    private void cancelListening() {
        handler.removeCallbacksAndMessages(null);
        if (recognizer != null) try { recognizer.cancel(); } catch (Exception ignored) { }
    }

    private void restartListening() {
        if (!want || (mode == CALL && !yourTurn)) return;
        if (recognizer == null) {
            boolean local = mode == VOICE && Boolean.TRUE.equals(onDevice) && Build.VERSION.SDK_INT >= 33;
            recognizer = local ? SpeechRecognizer.createOnDeviceSpeechRecognizer(a) : SpeechRecognizer.createSpeechRecognizer(a);
            recognizer.setRecognitionListener(this);
        }
        used = 0; seen.clear();
        try { recognizer.cancel(); } catch (Exception ignored) { } // in case it is still listening
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA");
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        // Several guesses for each stretch: a name missing from the first guess is often in another one
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        if (Build.VERSION.SDK_INT >= 33) { // lean the recogniser towards the names of the list in use
            java.util.ArrayList<String> bias = new java.util.ArrayList<>();
            Prefs bp = new Prefs(a);
            for (int k = 0; k < size(bp); k++) bias.add(QuranData.plain(Names.arabic(at(bp, k))));
            i.putStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS, bias);
        }
        boolean call = mode == CALL;
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, call ? 1500L : 4000L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, call ? 1200L : 3000L);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, a.getPackageName());
        if (!call && Build.VERSION.SDK_INT >= 33) {
            // Where the phone supports it, one long session that sends each stretch of speech as it ends,
            // instead of stopping and restarting (and losing what is said in between).
            i.putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS);
            i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 15 * 60 * 1000L);
        }
        try {
            recognizer.startListening(i);
        } catch (Exception e) {
            handler.postDelayed(this::restartListening, 600);
        }
    }

    @Override public void onReadyForSpeech(Bundle b) { }
    @Override public void onBeginningOfSpeech() { }
    @Override public void onRmsChanged(float v) { }
    @Override public void onBufferReceived(byte[] b) { }
    @Override public void onEndOfSpeech() { }
    @Override public void onEvent(int t, Bundle b) { }

    @Override
    public void onPartialResults(Bundle b) {
        String text = best(b);
        if (text == null) return;
        if (mode == CALL) callHeard(text, false); else hear(text, false);
    }

    @Override
    public void onResults(Bundle b) {
        errors = 0;
        String text = best(b);
        if (mode == CALL) { callHeard(text == null ? "" : text, true); return; }
        alts = others(b);
        if (text != null) hear(text, true);
        alts = null;
        if (want) handler.postDelayed(this::restartListening, 100);
    }

    /** Android 13+: one stretch of a long session has ended; the session itself goes on. */
    @Override
    public void onSegmentResults(Bundle b) {
        errors = 0;
        String text = best(b);
        alts = others(b);
        if (text != null) hear(text, true);
        alts = null;
        used = 0; seen.clear(); // the next stretch starts its own words
    }

    @Override
    public void onEndOfSegmentedSession() {
        if (want) handler.postDelayed(this::restartListening, 100);
    }

    @Override
    public void onError(int error) {
        if (!want) return;
        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
            stop();
            showMessage(L.t("The microphone is needed to listen to your recitation."), true);
            return;
        }
        boolean usingLocal = mode == VOICE && Boolean.TRUE.equals(onDevice);
        if (usingLocal && (error == 12 || error == 13 || errors >= 2)) { // the phone's own recogniser failed: use the online one
            onDevice = false;
            errors = 0;
            if (recognizer != null) { try { recognizer.destroy(); } catch (Exception ignored) { } recognizer = null; }
            handler.postDelayed(this::restartListening, 250);
            return;
        }
        if (error == 12 || error == 13) { // ERROR_LANGUAGE_NOT_SUPPORTED / ERROR_LANGUAGE_UNAVAILABLE (Android 12+)
            stop();
            showMessage(L.t("Arabic speech recognition is not available on this phone."), true);
            return;
        }
        // No speech heard or a timeout: listen again. Anything else repeated many times: stop and say so.
        boolean quiet = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT;
        if (mode == CALL && quiet && yourTurn) { // one more chance, then the name counts as missed
            if (tries++ < 1) handler.postDelayed(this::restartListening, 150);
            else callWrong();
            return;
        }
        if (!quiet && ++errors >= 6) {
            stop();
            showMessage(L.t(error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                    ? "Speech recognition needs the internet on this phone." : "Speech recognition stopped working. Tap Start to try again."), true);
            return;
        }
        if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY && recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
        handler.postDelayed(this::restartListening, 250);
    }

    /** The phone's other guesses for a finished stretch of speech (set only while it is being heard). */
    private java.util.List<String> alts;

    private static java.util.List<String> others(Bundle b) {
        java.util.ArrayList<String> r = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return r == null || r.size() < 2 ? null : r.subList(1, r.size());
    }

    private static String best(Bundle b) {
        java.util.ArrayList<String> r = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return r == null || r.isEmpty() ? null : r.get(0);
    }

    // ================================ Checking ================================

    private void hear(String text, boolean last) {
        String[] words = Recite.words(text);
        // While the person is still speaking the last word may change, so it waits for the next result.
        int upTo = last ? words.length : Math.max(0, words.length - 1);
        if (words.length > 0) heard = text;
        Prefs p = new Prefs(a);
        Recite.Grid g = grid(p);
        boolean missedNow = false, changed = false;
        Mastery m = null;
        // The phone often rewrites words it already sent ("الرحمن الرحيم" first heard as "الرحمن رحيم"). A word it
        // changed is checked again in its new form, so a name is not lost because its first spelling did not match.
        int same = 0;
        while (same < used && same < words.length && same < seen.size() && words[same].equals(seen.get(same))) same++;
        if (same < used) used = same;
        for (int k = used; k < upTo; k++) {
            if (!g.hear(words[k]) && g.newlyMissed.isEmpty()) continue;
            changed = true;
            if (g.newlyHeld) missedNow = true; // a name too far on: one buzz, and the grid waits at the gap
            if (m == null) m = p.mastery();
            for (int i : g.newlyDone) {
                if (helped.contains(i)) g.state[i] = Recite.Grid.MISSED; // looked at first: stays missed
                else m.record(at(p, i), true);
                peeked.remove(i);
            }
            for (int i : g.newlyMissed) { m.record(at(p, i), false); missedNow = true; }
        }
        // The last word of a partial result is still being spoken, so it waits; unless it is exactly the name due,
        // which shows the name at once instead of one name late.
        if (!last && upTo < words.length && upTo >= used) {
            int due = g.next();
            boolean exact = false;
            for (int d = due; d >= 0 && d <= due + Recite.Grid.SKIP && d < g.size() && !g.holding; d++) {
                String[] t = Recite.tokens(Names.arabic(at(p, d)));
                if (g.state[d] != Recite.Grid.DONE && t.length == 1 && words[upTo].equals(t[0])) { exact = true; break; }
            }
            if (exact) {
                if (g.hear(words[upTo])) {
                    changed = true;
                    if (m == null) m = p.mastery();
                    for (int i : g.newlyDone) {
                        if (helped.contains(i)) g.state[i] = Recite.Grid.MISSED;
                        else m.record(at(p, i), true);
                        peeked.remove(i);
                    }
                    for (int i : g.newlyMissed) { m.record(at(p, i), false); missedNow = true; }
                    upTo++;
                }
            }
        }
        used = Math.max(used, upTo);
        seen.clear();
        for (int k = 0; k < Math.min(used, words.length); k++) seen.add(words[k]);
        // A name passed over may be in one of the phone's other guesses for this stretch: take it from there
        if (last && alts != null && mode == VOICE) {
            for (String alt : alts) for (String w : Recite.words(alt)) {
                if (!g.rescue(w)) continue;
                changed = true;
                if (m == null) m = p.mastery();
                for (int i : g.newlyDone) {
                    if (helped.contains(i)) g.state[i] = Recite.Grid.MISSED;
                    else m.record(at(p, i), true); // counted once as missed already; now also as recited
                    peeked.remove(i);
                }
            }
        }
        if (g.furthest == g.size() - 1) { // the last name heard: anything left is missed, and the round ends
            g.close();
            if (m == null && !g.newlyMissed.isEmpty()) m = p.mastery();
            for (int i : g.newlyMissed) { m.record(at(p, i), false); missedNow = true; }
            stop();
            finished(p);
            message = "";
            changed = true;
        }
        if (m != null) p.setMastery(m);
        if (missedNow && buzzOn) buzz();
        if (changed) scrollTo = Math.max(0, g.next() < 0 ? g.size() - 1 : g.next());
        if (g.furthest == g.size() - 1 && !want) refresh.run(); else update();
    }

    private void showMessage(String m, boolean isWrong) {
        message = m;
        messageWrong = isWrong;
        refresh.run();
    }

    private void buzz() {
        Vibrator v = a.getSystemService(Vibrator.class);
        if (v == null || !v.hasVibrator()) return;
        v.vibrate(VibrationEffect.createOneShot(160, VibrationEffect.DEFAULT_AMPLITUDE));
    }
}
