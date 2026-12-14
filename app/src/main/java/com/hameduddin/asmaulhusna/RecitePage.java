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
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashSet;
import java.util.Set;

/**
 * Recite: the study range as a grid, five names to a row, read right to left. Each box starts as a number;
 * as the phone hears a name its box fills in, wherever it is in the next few names, so saying several names
 * in one breath works. A box passed over turns amber once three later names are heard (one short buzz).
 * Nothing is recorded or kept, apart from which names were recited.
 */
public final class RecitePage implements RecognitionListener {
    private static final int PER_ROW = 5;

    private final Activity a;
    private final Runnable refresh;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private SpeechRecognizer recognizer;
    private boolean want;          // the user pressed Start and has not paused
    private Recite.Grid grid;
    private int used;              // words of the current utterance already handled
    private int errors;            // recognition errors in a row (no network, no Arabic, ...)
    private boolean showNames, buzzOn = true;
    private final Set<Integer> peeked = new HashSet<>();
    private String heard = "", message = "";
    private boolean messageWrong;
    private int rangeKey = -1;
    private ScrollView scroll;
    private int scrollTo = -1;     // box to bring into view after the next redraw

    public RecitePage(Activity a, Runnable refresh) {
        this.a = a;
        this.refresh = refresh;
    }

    private Recite.Grid grid(Prefs p) {
        if (grid == null || grid.size() != p.rangeLen()) {
            String[] ar = new String[p.rangeLen()];
            for (int i = 0; i < ar.length; i++) ar[i] = Names.arabic(p.nameAt(i));
            grid = new Recite.Grid(ar);
        }
        return grid;
    }

    // ================================ Screen ================================

    public View build(Ui ui) {
        Prefs p = new Prefs(a);
        int key = p.rangeFrom() * 1000 + p.rangeLen() + Names.activeList() * 1000000;
        if (key != rangeKey) { rangeKey = key; reset(); }
        Recite.Grid g = grid(p);
        int len = g.size(), done = g.count(Recite.Grid.DONE), missed = g.count(Recite.Grid.MISSED);
        int next = g.next();

        LinearLayout col = ui.column();
        int oldY = scroll != null ? scroll.getScrollY() : 0;
        scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        col.setPadding(ui.dp(12), ui.dp(4), ui.dp(12), ui.dp(24));
        scroll.addView(col);

        // Status line: listening or not, and the count
        LinearLayout top = ui.row();
        top.setPadding(ui.dp(4), 0, ui.dp(4), ui.dp(6));
        String status = want ? L.t("Listening…") : message.isEmpty() ? L.t("Tap Start, then recite the names in order.") : message;
        TextView st = ui.text(status, 13, messageWrong ? AMBER_TEXT : want ? ui.accent : ui.sub, want);
        top.addView(st, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        top.addView(ui.text(done + " / " + len + (missed > 0 ? "  ·  " + L.t("Missed: ") + missed : ""), 13, ui.text, true));
        col.addView(top);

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

        if (g.finished() || (!want && missed > 0)) {
            col.addView(summary(ui, p, g), ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 8, 4));
        }

        // Controls
        LinearLayout row = ui.row();
        row.addView(ui.bigButton(want ? "Pause" : done > 0 && !g.finished() ? "Continue" : "Start",
                v -> { if (want) pause(); else start(); }), ui.weight());
        row.addView(ui.bigButton("Start again", v -> { reset(); if (want) restartListening(); refresh.run(); }), ui.weight());
        col.addView(row, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 8, 0));
        col.addView(Pickers.choice(ui, new String[]{"Hide names while reciting", "Show names while reciting"},
                showNames ? 1 : 0, i -> { showNames = i == 1; refresh.run(); }));
        col.addView(Pickers.choice(ui, new String[]{"Vibrate on a missed name", "No vibration"},
                buzzOn ? 0 : 1, i -> { buzzOn = i == 0; refresh.run(); }));
        if (!heard.isEmpty()) {
            TextView h = ui.text(L.t("Heard: ") + heard, 12, ui.sub, false);
            h.setMaxLines(2);
            h.setPadding(ui.dp(4), ui.dp(8), ui.dp(4), 0);
            col.addView(h);
        }
        TextView foot = ui.text("Say the names at your own pace, several at a time if you like. A box turns amber once three names after it are heard. "
                + "Tap a box to see its name; press and hold to open it. Recognition needs the phone's speech service, which may use the internet.",
                12, ui.sub, false);
        foot.setLineSpacing(0, 1.2f);
        foot.setPadding(ui.dp(4), ui.dp(10), ui.dp(4), 0);
        col.addView(foot);

        // Keep the reciter's row in view; otherwise stay where the reader was.
        final int target = scrollTo, keep = oldY;
        scrollTo = -1;
        final ScrollView sv = scroll;
        sv.post(() -> {
            int rowIndex = 1 + target / PER_ROW; // child 0 is the status line
            if (target >= 0 && col.getChildCount() > rowIndex) {
                View rowView = col.getChildAt(rowIndex);
                int y = rowView.getTop() - sv.getHeight() / 3;
                sv.scrollTo(0, Math.max(0, y));
            } else {
                sv.scrollTo(0, keep);
            }
        });
        return scroll;
    }

    private static final int GREEN_FILL = 0x332E7D32, AMBER_FILL = 0x40E0A030, AMBER_EDGE = 0xFFE0A030, AMBER_TEXT = 0xFFA06000;

    private View box(Ui ui, Prefs p, Recite.Grid g, int i, int next) {
        int s = g.state[i];
        LinearLayout box = ui.column();
        box.setGravity(Gravity.CENTER);
        int fill = s == Recite.Grid.DONE ? GREEN_FILL : s == Recite.Grid.MISSED ? AMBER_FILL : ui.card;
        int edge = i == next && want ? ui.accent : s == Recite.Grid.MISSED ? AMBER_EDGE : ui.divider;
        box.setBackground(ui.pill(fill, edge, 10));
        TextView num = ui.centered(String.valueOf(i + 1), 10, ui.sub, false);
        num.setIncludeFontPadding(false);
        box.addView(num);
        boolean show = s == Recite.Grid.DONE || showNames || peeked.contains(i);
        TextView name = ui.arabic(show ? Names.arabicPlain(p.nameAt(i)) : "", 15, s == Recite.Grid.MISSED ? AMBER_TEXT : ui.primary);
        name.setSingleLine(true);
        name.setAutoSizeTextTypeUniformWithConfiguration(9, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        box.addView(name, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(30)));
        // Tap a box to see its name, again to hide it; press and hold to open its page.
        box.setOnClickListener(v -> { if (!peeked.remove(i)) peeked.add(i); refresh.run(); });
        box.setOnLongClickListener(v -> { a.startActivity(DetailActivity.intent(a, p.nameAt(i))); return true; });
        return box;
    }

    private View summary(Ui ui, Prefs p, Recite.Grid g) {
        LinearLayout c = ui.column();
        c.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        c.setBackground(ui.pill(ui.card, ui.divider, 14));
        int missed = g.count(Recite.Grid.MISSED);
        c.addView(ui.text(missed == 0 ? "Completed. Alhamdulillah." : "Missed: ", 15, ui.primary, true));
        if (missed > 0) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < g.size(); i++) {
                if (g.state[i] != Recite.Grid.MISSED) continue;
                if (sb.length() > 0) sb.append("  ·  ");
                sb.append(i + 1).append(' ').append(Names.arabicPlain(p.nameAt(i)));
            }
            TextView t = ui.arabic(sb.toString(), Ui.AR_BODY, AMBER_TEXT);
            ui.arabicLines(t);
            c.addView(t);
        }
        return c;
    }

    private void reset() {
        grid = null;
        peeked.clear();
        used = 0;
        heard = "";
        message = "";
        messageWrong = false;
        scrollTo = 0;
    }

    // ================================ Listening ================================

    private void start() {
        if (a.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MainActivity.REQ_MIC);
            return; // continues in onPermission
        }
        if (!SpeechRecognizer.isRecognitionAvailable(a)) {
            showMessage(L.t("Speech recognition is not available on this phone."), true);
            return;
        }
        if (grid != null && grid.finished()) reset();
        want = true;
        errors = 0;
        message = "";
        messageWrong = false;
        restartListening();
        refresh.run();
    }

    public void onPermission(boolean granted) {
        if (granted) start();
        else showMessage(L.t("The microphone is needed to listen to your recitation."), true);
    }

    private void pause() {
        stop();
        message = L.t("Paused");
        messageWrong = false;
        refresh.run();
    }

    /** Stops listening (leaving the page, or the app going to the background). */
    public void stop() {
        want = false;
        handler.removeCallbacksAndMessages(null);
        if (recognizer != null) {
            try { recognizer.cancel(); recognizer.destroy(); } catch (Exception ignored) { }
            recognizer = null;
        }
    }

    private void restartListening() {
        if (!want) return;
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(a);
            recognizer.setRecognitionListener(this);
        }
        used = 0;
        try { recognizer.cancel(); } catch (Exception ignored) { } // in case it is still listening
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA");
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 4000L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, a.getPackageName());
        if (Build.VERSION.SDK_INT >= 33) {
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
        if (text != null) hear(text, false);
    }

    @Override
    public void onResults(Bundle b) {
        errors = 0;
        String text = best(b);
        if (text != null) hear(text, true);
        if (want) handler.postDelayed(this::restartListening, 100);
    }

    /** Android 13+: one stretch of a long session has ended; the session itself goes on. */
    @Override
    public void onSegmentResults(Bundle b) {
        errors = 0;
        String text = best(b);
        if (text != null) hear(text, true);
        used = 0; // the next stretch starts its own words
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
        if (error == 12 || error == 13) { // ERROR_LANGUAGE_NOT_SUPPORTED / ERROR_LANGUAGE_UNAVAILABLE (Android 12+)
            stop();
            showMessage(L.t("Arabic speech recognition is not available on this phone."), true);
            return;
        }
        // No speech heard or a timeout: listen again. Anything else repeated many times: stop and say so.
        boolean quiet = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT;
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
        for (int k = used; k < upTo; k++) {
            if (!g.hear(words[k]) && g.newlyMissed.isEmpty()) continue;
            changed = true;
            if (m == null) m = p.mastery();
            for (int i : g.newlyDone) { m.record(p.nameAt(i), true); peeked.remove(i); }
            for (int i : g.newlyMissed) { m.record(p.nameAt(i), false); missedNow = true; }
        }
        used = Math.max(used, upTo);
        if (g.furthest == g.size() - 1) { // the last name heard: anything left is missed, and the round ends
            g.close();
            if (m == null && !g.newlyMissed.isEmpty()) m = p.mastery();
            for (int i : g.newlyMissed) { m.record(p.nameAt(i), false); missedNow = true; }
            stop();
            message = "";
            changed = true;
        }
        if (m != null) p.setMastery(m);
        if (missedNow && buzzOn) buzz();
        if (changed) scrollTo = Math.max(0, g.next() < 0 ? g.size() - 1 : g.next());
        refresh.run();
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
