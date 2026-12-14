package com.hameduddin.asmaulhusna;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Recite: say the names of the study range in order. The phone's speech recognition listens in Arabic;
 * each name heard in its place moves you on, and a name missed or out of place makes the phone vibrate
 * and shows the name that was due. Nothing is recorded or kept, apart from which names were recited.
 */
public final class RecitePage implements RecognitionListener {
    private static final int WRONG = 0xFFC62828, RIGHT = 0xFF2E7D32;

    private final Activity a;
    private final Runnable refresh;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private SpeechRecognizer recognizer;
    private boolean want;          // the user pressed Start and has not paused
    private Recite.Session session; // the names in order and where the reciter has got to
    private int used;              // words of the current utterance already handled
    private int errors;            // recognition errors in a row (no network, no Arabic, ...)
    private boolean showNames;
    private String heard = "", message = "";
    private boolean messageWrong;
    private final List<Integer> recent = new ArrayList<>();
    private int rangeKey = -1;

    public RecitePage(Activity a, Runnable refresh) {
        this.a = a;
        this.refresh = refresh;
    }

    // ================================ Screen ================================

    public View build(Ui ui) {
        Prefs p = new Prefs(a);
        int key = p.rangeFrom() * 1000 + p.rangeLen();
        if (key != rangeKey) { rangeKey = key; reset(); }
        int len = p.rangeLen();
        Recite.Session ss = session(p);
        int pos = ss.pos;

        LinearLayout col = ui.column();
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        col.setPadding(ui.dp(16), ui.dp(4), ui.dp(16), ui.dp(24));
        scroll.addView(col);

        TextView intro = ui.text("Recite the names in order. The phone listens, and vibrates if a name is missed or out of place.",
                14, ui.sub, false);
        intro.setLineSpacing(0, 1.25f);
        intro.setPadding(ui.dp(4), 0, ui.dp(4), ui.dp(8));
        col.addView(intro);

        // The card: where you are, the name due (hidden unless asked for), and the last names said.
        LinearLayout card = ui.column();
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(ui.dp(16), ui.dp(18), ui.dp(16), ui.dp(18));
        card.setBackground(ui.pill(ui.card, want ? ui.accent : ui.divider, 22));
        boolean finished = pos >= len;
        card.addView(ui.centered(finished ? "Completed. Alhamdulillah." :
                Names.position(p.nameAt(pos)), 14, finished ? RIGHT : ui.accent, true));

        TextView due = ui.arabic(finished ? "" : Names.arabic(p.nameAt(pos)), Ui.AR_CARD, ui.primary);
        due.setSingleLine(true);
        due.setAutoSizeTextTypeUniformWithConfiguration(14, Math.round(Ui.AR_CARD * ui.fit()), 1,
                android.util.TypedValue.COMPLEX_UNIT_SP);
        due.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(84)));
        boolean reveal = !finished && showNames; // a mistake names the missed name below, without giving away the next
        due.setVisibility(reveal ? View.VISIBLE : View.INVISIBLE);
        card.addView(due);
        TextView hiddenNote = ui.centered(finished || reveal ? "" : "Hidden until you say it", 13, ui.sub, false);
        card.addView(hiddenNote);

        if (!message.isEmpty()) {
            TextView m = ui.centered(message, 15, messageWrong ? WRONG : RIGHT, true);
            m.setPadding(0, ui.dp(8), 0, 0);
            card.addView(m);
        }
        col.addView(card, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 8));

        // The last few names recited, newest first
        if (!recent.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (int i = recent.size() - 1; i >= 0 && i >= recent.size() - 6; i--) {
                if (sb.length() > 0) sb.append("  ·  ");
                sb.append(Names.arabicPlain(recent.get(i)));
            }
            TextView r = ui.arabic(sb.toString(), Ui.AR_BODY, ui.text);
            r.setMaxLines(2);
            col.addView(r, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 4));
        }
        if (!heard.isEmpty()) {
            TextView h = ui.centered(L.t("Heard: ") + heard, 13, ui.sub, false);
            h.setMaxLines(2);
            col.addView(h);
        }
        TextView counts = ui.centered(L.t("Correct: ") + ss.done + "  ·  " + L.t("Mistakes: ") + ss.mistakes
                + "  ·  " + Math.min(pos, len) + " / " + len, 14, ui.text, true);
        counts.setPadding(0, ui.dp(8), 0, ui.dp(4));
        col.addView(counts);

        // Controls
        LinearLayout row = ui.row();
        if (!finished) {
            row.addView(ui.bigButton(want ? "Pause" : "Start", v -> { if (want) pause(); else start(); }), ui.weight());
        }
        row.addView(ui.bigButton("Start again", v -> { reset(); if (want) restartListening(); refresh.run(); }), ui.weight());
        col.addView(row);
        if (!finished) {
            col.addView(ui.smallButton("Show the next name", v -> {
                message = L.t("Expected: ") + Names.arabicPlain(p.nameAt(ss.pos));
                messageWrong = true;
                refresh.run();
            }), ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 4));
        }
        col.addView(Pickers.choice(ui, new String[]{"Hide names while reciting", "Show names while reciting"},
                showNames ? 1 : 0, i -> { showNames = i == 1; refresh.run(); }));

        TextView foot = ui.text("Recognition works best with a clear voice and little background noise. "
                + "It needs the phone's speech service, which may use the internet.", 12, ui.sub, false);
        foot.setPadding(ui.dp(4), ui.dp(12), ui.dp(4), 0);
        col.addView(foot);
        return scroll;
    }

    private void reset() {
        session = null; // rebuilt from the current study range
        used = 0;
        heard = ""; message = ""; messageWrong = false;
        recent.clear();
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
        want = true;
        errors = 0;
        message = L.t("Listening…");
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
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, a.getPackageName());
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
        // The last word or two may still change while the person is speaking, so leave them for later.
        hear(text, false);
    }

    @Override
    public void onResults(Bundle b) {
        errors = 0;
        String text = best(b);
        if (text != null) hear(text, true);
        if (want) handler.postDelayed(this::restartListening, 150);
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
        handler.postDelayed(this::restartListening, 300);
    }

    private static String best(Bundle b) {
        ArrayList<String> r = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return r == null || r.isEmpty() ? null : r.get(0);
    }

    // ================================ Checking ================================

    private Recite.Session session(Prefs p) {
        if (session == null || session.size() != p.rangeLen()) {
            String[] ar = new String[p.rangeLen()];
            for (int i = 0; i < ar.length; i++) ar[i] = Names.arabic(p.nameAt(i));
            session = new Recite.Session(ar);
        }
        return session;
    }

    private void hear(String text, boolean last) {
        String[] words = Recite.words(text);
        // While the person is still speaking the last word or two may change, so they wait for the final result.
        int upTo = last ? words.length : Math.max(0, words.length - 2);
        if (words.length > 0) heard = text;
        Prefs p = new Prefs(a);
        Recite.Session s = session(p);
        for (int k = used; k < upTo; k++) {
            int before = s.pos;
            int r = s.hear(words[k]);
            switch (r) {
                case Recite.Session.NAME_DONE:
                case Recite.Session.FINISHED:
                    learned(p, p.nameAt(before), true);
                    message = "";
                    messageWrong = false;
                    if (r == Recite.Session.FINISHED) { stop(); message = ""; }
                    break;
                case Recite.Session.SKIPPED:
                    learned(p, p.nameAt(s.expected), false);
                    if (s.skipCounted && s.pos > s.expected + 1) learned(p, p.nameAt(s.expected + 1), true);
                    if (s.finished()) stop();
                    wrongName(p, s.expected);
                    break;
                case Recite.Session.WRONG:
                    wrongName(p, s.expected);
                    break;
                default:
                    break;
            }
        }
        used = Math.max(used, upTo);
        refresh.run();
    }

    private void learned(Prefs p, int idx, boolean right) {
        if (right) recent.add(idx);
        Mastery m = p.mastery();
        m.record(idx, right);
        p.setMastery(m);
    }

    private void wrongName(Prefs p, int offset) {
        message = L.t("Expected: ") + Names.arabicPlain(p.nameAt(offset));
        messageWrong = true;
        buzz();
    }

    private void showMessage(String m, boolean isWrong) {
        message = m;
        messageWrong = isWrong;
        refresh.run();
    }

    private void buzz() {
        Vibrator v = a.getSystemService(Vibrator.class);
        if (v == null || !v.hasVibrator()) return;
        v.vibrate(VibrationEffect.createWaveform(new long[]{0, 180, 90, 180}, -1));
    }
}
