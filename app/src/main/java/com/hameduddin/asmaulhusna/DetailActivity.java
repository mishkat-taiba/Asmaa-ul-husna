package com.hameduddin.asmaulhusna;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Full details for one name. Swipe left or right (or use the arrows) for the next or previous name.
 */
public class DetailActivity extends Activity implements AudioPlayer.Listener {

    public static final String EXTRA_NAME_INDEX = "name_index";

    public static Intent intent(Context c, int idx) {
        return new Intent(c, DetailActivity.class).putExtra(EXTRA_NAME_INDEX, idx);
    }

    private Prefs prefs;
    private Ui ui;
    private int idx;
    private int dhikrCount; // this visit only; the all-time total is saved
    private static final int PLAY_RED = 0xFFC0392B;
    private ScrollView scroll;
    private LinearLayout body;
    private TextView counter;
    private TextView playButton;
    private VideoEmbed videoEmbed;
    private Object backCallback;
    private GestureDetector swipe;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        ui = new Ui(this);
        ui.applyWindow(this);
        idx = getIntent().getIntExtra(EXTRA_NAME_INDEX, 0);
        if (savedInstanceState != null) idx = savedInstanceState.getInt(EXTRA_NAME_INDEX, idx);
        idx = Math.max(0, Math.min(Names.count() - 1, idx));

        LinearLayout root = ui.column();
        root.setBackgroundColor(ui.bg);
        root.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_LTR);
        Ui.applyInsets(root);

        // Top bar
        LinearLayout bar = ui.row();
        bar.setPadding(ui.dp(12), ui.dp(8), ui.dp(12), ui.dp(4));
        bar.addView(ui.smallButton("‹ Back", v -> finish()));
        counter = ui.centered("", 14, ui.sub, true);
        bar.addView(counter, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(ui.smallButton("‹", v -> go(-1)));
        TextView next = ui.smallButton("›", v -> go(1));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.setMargins(ui.dp(6), 0, 0, 0);
        bar.addView(next, nlp);
        root.addView(bar);

        scroll = new ScrollView(this);
        body = ui.column();
        body.setPadding(ui.dp(18), ui.dp(8), ui.dp(18), ui.dp(28));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);

        swipe = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) < ui.dp(80) || Math.abs(dx) < Math.abs(dy) * 1.5f) return false;
                go(dx < 0 ? 1 : -1);
                return true;
            }
        });

        render();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (swipe.onTouchEvent(ev)) {
            // Cancel the gesture for the views underneath so a swipe never counts as a tap.
            MotionEvent cancel = MotionEvent.obtain(ev);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
            return true;
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(EXTRA_NAME_INDEX, idx);
    }

    @Override
    protected void onResume() {
        super.onResume();
        AudioPlayer.get(this).setListener(this);
        updatePlayButton();
        if (videoEmbed != null) videoEmbed.resume();
        Content.refreshFromWeb(this, this::render);
        // While a video is full screen, Back leaves full screen instead of closing the page.
        if (android.os.Build.VERSION.SDK_INT >= 33 && backCallback == null) {
            android.window.OnBackInvokedCallback cb = () -> {
                if (videoEmbed != null && videoEmbed.isFullscreen()) videoEmbed.exitFullscreen();
                else finish();
            };
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
            backCallback = cb;
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (videoEmbed != null && videoEmbed.isFullscreen()) videoEmbed.exitFullscreen();
        else super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        AudioPlayer.get(this).setListener(null);
        if (videoEmbed != null) videoEmbed.pause();
    }

    @Override
    protected void onDestroy() {
        if (videoEmbed != null) videoEmbed.release();
        AudioPlayer.get(this).stop();
        super.onDestroy();
    }

    @Override
    public void onPlaybackChanged(boolean playing, int nameIndex) {
        updatePlayButton();
    }

    /** Next/previous name. Stays inside the class range when the name is in it, else all 99. */
    private void go(int dir) {
        int next;
        if (prefs.inRange(idx)) {
            int off = idx - prefs.rangeFrom() + dir;
            next = prefs.nameAt(off);
        } else {
            next = ((idx + dir) % Names.count() + Names.count()) % Names.count();
        }
        if (next == idx) return;
        int w = Math.max(scroll.getWidth(), ui.dp(300));
        scroll.animate().translationX(-dir * w * 0.3f).alpha(0f).setDuration(110).withEndAction(() -> {
            idx = next;
            dhikrCount = 0;
            render();
            scroll.scrollTo(0, 0);
            scroll.setTranslationX(dir * w * 0.3f);
            scroll.animate().translationX(0).alpha(1f).setDuration(150).start();
        }).start();
    }

    private void render() {
        if (videoEmbed == null) videoEmbed = new VideoEmbed(this, ui);
        videoEmbed.release();
        AudioPlayer.get(this).stop();
        body.removeAllViews();
        playButton = null;
        counter.setText(Names.position(idx));

        // Arabic, transliteration and meaning: centred, with the same gap between each.
        // Tapping the Arabic plays the recitation; a small red play icon sits at the right edge.
        int gap = ui.dp(6);
        android.widget.FrameLayout head = new android.widget.FrameLayout(this);
        LinearLayout names = ui.column();
        names.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        names.setPadding(ui.dp(36), ui.dp(12), ui.dp(36), 0);
        TextView ar = ui.arabic(Names.arabic(idx), Ui.AR_DETAIL, ui.primary);
        ar.setOnClickListener(v -> togglePlay());
        names.addView(ar);
        TextView tr = ui.name(Names.translit(idx), 24, ui.text, true);
        tr.setPadding(0, gap, 0, 0);
        names.addView(tr);
        TextView meaning = ui.name(Names.meaning(idx), 18, ui.sub, false);
        meaning.setPadding(0, gap, 0, ui.dp(12));
        names.addView(meaning);
        head.addView(names, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        playButton = ui.centered("", 18, PLAY_RED, false);
        playButton.setContentDescription("Play recitation");
        playButton.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8));
        playButton.setOnClickListener(v -> togglePlay());
        android.widget.FrameLayout.LayoutParams plp = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.Gravity.END | android.view.Gravity.TOP);
        plp.topMargin = ui.dp(22);
        head.addView(playButton, plp);
        updatePlayButton();
        body.addView(head);

        // Quiz level and share
        LinearLayout info = ui.row();
        Mastery m = prefs.mastery();
        String lvl = m.known(idx) ? "Learned (quiz level " + m.level(idx) + " of " + Mastery.MAX + ")"
                : m.level(idx) > 0 ? "Practising (quiz level " + m.level(idx) + " of " + Mastery.MAX + ")" : "Not yet practised in the quiz";
        info.addView(ui.text(lvl, 13, ui.sub, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        info.addView(ui.smallButton("Share", v -> ShareImage.share(this, idx, ui)));
        body.addView(info, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));

        LinearLayout vc = card("Video explanation");
        vc.addView(videoEmbed.create(Content.get(this, idx, Content.VIDEO)));

        section("Explanation", Content.get(this, idx, Content.EXPLANATION));
        section("Where it is from", Content.get(this, idx, Content.SOURCE));
        section("Du'a with this name", Content.get(this, idx, Content.DUA));
        section("Class notes", Content.get(this, idx, Content.CLASS_NOTES));
        dhikrCard();
        notesCard();

        TextView hint = ui.centered("Swipe left or right for the next name", 12, ui.sub, false);
        hint.setPadding(0, ui.dp(16), 0, 0);
        body.addView(hint);
    }

    private LinearLayout card(String title) {
        LinearLayout c = ui.column();
        c.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
        c.setBackground(ui.pill(ui.card, ui.divider, 16));
        TextView t = ui.text(title, 15, ui.accent, true);
        t.setPadding(0, 0, 0, ui.dp(6));
        c.addView(t);
        body.addView(c, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));
        return c;
    }

    private void section(String title, String text) {
        LinearLayout c = card(title);
        boolean empty = text.isEmpty();
        TextView tv = ui.text(empty ? "To be added." : text, 16 * ui.scale, empty ? ui.sub : ui.text, false);
        tv.setLineSpacing(0, 1.3f);
        tv.setTextIsSelectable(!empty);
        c.addView(tv);
    }

    private static final int[] TARGETS = {33, 99, 100, 0};

    /** Tap counter for remembrance of this name, with an optional target that vibrates when reached. */
    private void dhikrCard() {
        LinearLayout c = card("Dhikr counter");
        int target = prefs.dhikrTarget();
        TextView count = ui.centered(String.valueOf(dhikrCount), 44, ui.primary, true);
        TextView sub = ui.centered(targetText(target), 13, ui.sub, false);
        LinearLayout tap = ui.column();
        tap.setGravity(Gravity.CENTER);
        tap.setPadding(0, ui.dp(18), 0, ui.dp(18));
        tap.setBackground(ui.pill(ui.bg, ui.accent, 20));
        tap.addView(count);
        tap.addView(sub);
        tap.setOnClickListener(v -> {
            dhikrCount++;
            prefs.setDhikrTotal(idx, prefs.dhikrTotal(idx) + 1);
            count.setText(String.valueOf(dhikrCount));
            int t = prefs.dhikrTarget();
            if (t > 0 && dhikrCount % t == 0) {
                vibrate();
                sub.setText("Target of " + t + " reached");
            } else {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                sub.setText(targetText(t));
            }
        });
        c.addView(tap);

        LinearLayout row = ui.row();
        row.setPadding(0, ui.dp(8), 0, 0);
        for (int t : TARGETS) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, ui.dp(6), 0);
            row.addView(ui.chip(t == 0 ? "No target" : String.valueOf(t), t == target, ui.accent, v -> {
                prefs.setDhikrTarget(t);
                render();
            }), lp);
        }
        c.addView(row);

        LinearLayout bottom = ui.row();
        bottom.setPadding(0, ui.dp(8), 0, 0);
        bottom.addView(ui.text("All time: " + prefs.dhikrTotal(idx), 13, ui.sub, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        bottom.addView(ui.smallButton("Reset", v -> { dhikrCount = 0; render(); }));
        c.addView(bottom);
    }

    private String targetText(int t) {
        return t > 0 ? "Tap to count · target " + t : "Tap to count";
    }

    @SuppressWarnings("deprecation")
    private void vibrate() {
        try {
            android.os.Vibrator vib = getSystemService(android.os.Vibrator.class);
            if (vib != null && vib.hasVibrator()) {
                vib.vibrate(android.os.VibrationEffect.createWaveform(new long[]{0, 120, 80, 120}, -1));
            }
        } catch (Exception ignored) {
            // Some phones restrict vibration; counting still works.
        }
    }

    private void notesCard() {
        LinearLayout c = card("My notes");
        EditText et = new EditText(this);
        et.setText(prefs.note(idx));
        et.setHint("Write your own notes. They stay on this phone.");
        et.setTextColor(ui.text);
        et.setHintTextColor(ui.sub);
        et.setTextSize(16);
        et.setMinLines(3);
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        final int noteFor = idx;
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int d) { }
            @Override public void afterTextChanged(Editable s) { prefs.setNote(noteFor, s.toString()); }
        });
        c.addView(et);
    }

    private void togglePlay() {
        AudioPlayer p = AudioPlayer.get(this);
        if (p.isPlaying()) {
            p.stop();
        } else if (!p.play(new int[]{idx}, 1)) {
            Toast.makeText(this, "Recitation coming soon.", Toast.LENGTH_SHORT).show();
        }
        updatePlayButton();
    }

    private void updatePlayButton() {
        if (playButton == null) return;
        playButton.setText(AudioPlayer.get(this).isPlaying() ? "\u25A0\uFE0E" : "\u25B6\uFE0E");
    }
}
