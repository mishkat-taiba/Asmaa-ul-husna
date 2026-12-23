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
    private static final int PLAY_RED = 0xFFC0392B;
    private ScrollView scroll;
    private LinearLayout body;
    private TextView counter;
    private android.widget.ImageView playButton;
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
        root.setLayoutDirection(L.dir());
        Ui.applyInsets(root);

        // Top bar
        LinearLayout bar = ui.row();
        bar.setPadding(ui.dp(12), ui.dp(8), ui.dp(12), ui.dp(4));
        bar.addView(ui.smallButton("‹ Back", v -> finish()));
        counter = ui.centered("", 14, ui.sub, true);
        bar.addView(counter, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView prev = ui.smallButton("‹", v -> go(-1));
        prev.setContentDescription(L.t("Previous name"));
        bar.addView(prev);
        TextView next = ui.smallButton("›", v -> go(1));
        next.setContentDescription(L.t("Next name"));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.setMarginStart(ui.dp(6));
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
                go((dx < 0) != L.ar ? 1 : -1);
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

    /** Next/previous name. Stays inside the study range when the name is in it, else the whole list. */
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
        int side = L.ar ? -1 : 1; // the page slides the way the reader is moving
        scroll.animate().translationX(-dir * side * w * 0.3f).alpha(0f).setDuration(110).withEndAction(() -> {
            idx = next;
            render();
            scroll.scrollTo(0, 0);
            scroll.setTranslationX(dir * side * w * 0.3f);
            scroll.animate().translationX(0).alpha(1f).setDuration(150).start();
        }).start();
    }

    private void render() {
        if (videoEmbed == null) videoEmbed = new VideoEmbed(this, ui);
        videoEmbed.release();
        AudioPlayer.get(this).stop();
        body.removeAllViews();
        playButton = null;
        counter.setText(L.t(Names.position(idx)));

        // Arabic, transliteration and meaning: centred, with the same gap between each.
        // Tapping the Arabic plays the recitation; a small red play icon sits at the right edge.
        int gap = ui.dp(6);
        android.widget.FrameLayout head = new android.widget.FrameLayout(this);
        LinearLayout names = ui.column();
        names.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        names.setPadding(ui.dp(36), ui.dp(12), ui.dp(36), 0);
        TextView ar = ui.arabic(Names.arabic(idx), Ui.AR_DETAIL, ui.primary);
        boolean audio = AudioPlayer.hasAudio(this, idx); // no play button until this name has a recording
        if (audio) ar.setOnClickListener(v -> togglePlay());
        names.addView(ar);
        boolean tl = prefs.translitOn();
        TextView tr = ui.name(Names.translit(idx), 24, ui.text, true);
        tr.setPadding(0, gap, 0, 0);
        // Without the transliteration the meaning is the main line
        TextView meaning = tl ? ui.name(Names.meaning(idx), 18, ui.sub, false) : ui.name(Names.meaning(idx), 22, ui.text, true);
        meaning.setPadding(0, gap, 0, ui.dp(12));
        if (!L.ar) {
            if (tl) names.addView(tr);
            names.addView(meaning);
        } else {
            ar.setPadding(0, 0, 0, ui.dp(12));
        }
        head.addView(names, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // Drawn as an icon (not a ▶ character) so phones can't turn it into a coloured emoji
        playButton = new android.widget.ImageView(this);
        playButton.setColorFilter(PLAY_RED);
        playButton.setContentDescription(L.t("Play recitation"));
        playButton.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
        playButton.setOnClickListener(v -> togglePlay());
        android.widget.FrameLayout.LayoutParams plp = new android.widget.FrameLayout.LayoutParams(
                ui.dp(48), ui.dp(48), android.view.Gravity.END | android.view.Gravity.TOP);
        plp.topMargin = ui.dp(22);
        if (audio) head.addView(playButton, plp);
        updatePlayButton();
        body.addView(head);

        // Quiz level and share
        LinearLayout info = ui.row();
        Mastery m = prefs.mastery();
        String lvl = m.known(idx) ? "Learned (quiz level " + m.level(idx) + " of " + Mastery.MAX + ")"
                : m.level(idx) > 0 ? "Practising (quiz level " + m.level(idx) + " of " + Mastery.MAX + ")" : "Not yet practised in the quiz";
        if (L.ar) lvl = m.known(idx) ? "سُمِّع صحيحًا" : ""; // no quiz in Arabic; recitation marks names as learned
        info.addView(ui.text(lvl, 13, ui.sub, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        info.addView(ui.smallButton("Share", v -> ShareImage.share(this, idx, ui)));
        body.addView(info, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));

        // Video and Notes appear on a name's page once they have content
        String video = Content.get(this, idx, Content.VIDEO);
        if (!video.isEmpty()) card("Video explanation").addView(videoEmbed.create(video));

        String expl = Content.get(this, idx, Content.EXPLANATION);
        String explSrc = Content.get(this, idx, "explanation_source");
        section("Explanation", expl.isEmpty() || explSrc.isEmpty() ? expl : expl + "\n\n" + explSrc);
        String src = Content.get(this, idx, Content.SOURCE);
        String listed = Names.listedIn(idx);
        if (!listed.isEmpty()) src = (src.isEmpty() ? "" : src + "\n\n") + "Listed by: " + listed;
        section("Where it is from", src);
        quranCard(idx);
        duaCard(idx);
        String notes = Content.get(this, idx, Content.CLASS_NOTES);
        if (!notes.isEmpty()) section("Notes", notes);
        notesCard();

        TextView hint = ui.centered("Swipe left or right for the next name", 13, ui.sub, false);
        hint.setPadding(0, ui.dp(16), 0, 0);
        body.addView(hint);
    }

    private LinearLayout card(String title) {
        LinearLayout c = ui.column();
        c.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
        c.setBackground(ui.pill(ui.card, ui.divider, 16));
        TextView t = ui.text(title, 15, ui.link, true);
        t.setPadding(0, 0, 0, ui.dp(6));
        c.addView(t);
        body.addView(c, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));
        return c;
    }

    /** How often the name appears in the Qur'an, as a name and as a verb, and the names it comes with. */
    private void quranCard(int idx) {
        String key = Names.key(idx);
        int n = QuranData.count(this, key);
        int nv = QuranData.verbCount(this, key);
        LinearLayout c = card("In the Qur'an");
        if (n < 0) {
            c.addView(ui.text("To be added.", 16 * ui.scale, ui.sub, false));
            return;
        }
        if (n > 0) {
            if (QuranData.sample(this, key))
                c.addView(quranLine("As a name", String.format(java.util.Locale.US, "%,d", n) + " times. For example:"));
            else
                c.addView(quranLine("As a name", n + (n == 1 ? " time" : " times") + ", referring to Allah, with or without the article al-, counted together."));
            String note = QuranData.note(this, key);
            if (!note.isEmpty()) {
                TextView t = ui.text(note, 14 * ui.scale, ui.sub, false);
                t.setPadding(0, ui.dp(4), 0, 0);
                c.addView(t);
            }
            refsView(c, QuranData.refs(this, key));
        }
        if (nv > 0) {
            c.addView(quranLine("As a verb about Allah", nv + (nv == 1 ? " time" : " times") + ", for example "
                    + QuranData.verbExamples(this, key) + "."));
            refsView(c, QuranData.verbRefs(this, key));
        }
        if (n == 0 && nv == 0) c.addView(quranLine("Source", "Its source is the hadith."));
        StringBuilder with = new StringBuilder();
        for (QuranData.Pair p : QuranData.pairs(this)) {
            if (!p.a.equals(key) && !p.b.equals(key)) continue;
            if (with.length() > 0) with.append("\n");
            with.append(QuranData.pairName(this, p)).append("  ·  ").append(p.refs.length);
        }
        if (with.length() > 0) {
            TextView t = ui.text("Comes together with", 14, ui.link, true);
            t.setPadding(0, ui.dp(12), 0, ui.dp(4));
            c.addView(t);
            TextView w = ui.text(with.toString(), 15 * ui.scale, ui.text, false);
            w.setLineSpacing(0, Ui.LINE_BODY);
            c.addView(w);
        }
    }

    /** The du'a with this Name: Arabic in large type, then the English, a note and the source. */
    private void duaCard(int idx) {
        org.json.JSONObject d = Content.getObject(this, idx, Content.DUA);
        String plain = d == null ? Content.get(this, idx, Content.DUA) : "";
        if (d == null || d.optString("arabic", "").trim().isEmpty()) {
            section("Du'a with this name", plain);
            return;
        }
        LinearLayout c = card("Du'a with this name");
        TextView ar = ui.arabic(d.optString("arabic"), Ui.AR_BODY, ui.primary);
        ui.arabicLines(ar);
        ar.setTextIsSelectable(true);
        ar.setPadding(0, ui.dp(Ui.GAP_TIGHT), 0, ui.dp(Ui.GAP_BLOCK));
        c.addView(ar);
        String tr = L.ar ? "" : d.optString("translation", "");
        if (!tr.isEmpty()) {
            TextView t = ui.text(tr, 16 * ui.scale, ui.text, false);
            t.setLineSpacing(0, Ui.LINE_BODY);
            t.setTextIsSelectable(true);
            c.addView(t);
        }
        String note = L.ar ? "" : d.optString("note", "");
        if (!note.isEmpty()) {
            TextView n = ui.text(note, 14 * ui.scale, ui.sub, false);
            n.setLineSpacing(0, Ui.LINE_SMALL);
            n.setPadding(0, ui.dp(Ui.GAP), 0, 0);
            c.addView(n);
        }
        String ref = d.optString("reference", "");
        if (!ref.isEmpty()) {
            TextView r = ui.text("", 13, ui.link, false);
            VerseText.linkify(this, ui, r, ref);
            r.setPadding(0, ui.dp(Ui.GAP), 0, 0);
            c.addView(r);
        }
    }

    private TextView quranLine(String label, String text) {
        label = L.t(label);
        text = L.t(text);
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(label + ": " + text);
        sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, label.length() + 1, 0);
        TextView t = ui.text("", 16 * ui.scale, ui.text, false);
        t.setText(sb);
        t.setLineSpacing(0, Ui.LINE_BODY);
        t.setPadding(0, ui.dp(8), 0, 0);
        return t;
    }

    /** Verse references; a long list shows the first 24 and opens fully on tap. */
    private void refsView(LinearLayout c, String[] refs) {
        if (refs.length == 0) return;
        boolean shortList = refs.length > 24;
        TextView r = ui.text("", 14 * ui.scale, ui.link, false);
        VerseText.linkify(this, ui, r, QuranData.refLine(refs, shortList ? 24 : 0));
        r.setLineSpacing(0, Ui.LINE_LINKS);
        r.setPadding(0, ui.dp(4), 0, 0);
        c.addView(r);
        if (!shortList) return;
        TextView more = ui.text("Show all " + refs.length + " verses", 13, ui.primary, true);
        more.setPadding(0, ui.dp(8), 0, ui.dp(4));
        c.addView(more);
        more.setOnClickListener(v -> {
            VerseText.linkify(this, ui, r, QuranData.refLine(refs, 0));
            more.setVisibility(View.GONE);
        });
    }

    /** A text section; left out entirely until it has content, so pages never look unfinished. */
    private void section(String title, String text) {
        LinearLayout c = card(title);
        boolean empty = text.isEmpty();
        TextView tv = ui.text(empty ? "To be added." : text, 16 * ui.scale, empty ? ui.sub : ui.text, false);
        tv.setLineSpacing(0, Ui.LINE_BODY);
        if (L.ar && !empty) {
            // Long Arabic reads best in the Arabic font, a little larger, with room between lines.
            if (ui.arabicFace() != null) tv.setTypeface(ui.arabicFace());
            tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 19 * ui.scale);
            ui.arabicLines(tv);
        }
        tv.setTextIsSelectable(true);
        if (!empty) VerseText.linkify(this, ui, tv, text); // verse references open the verse
        c.addView(tv);
    }

    private void notesCard() {
        LinearLayout c = card("My notes");
        EditText et = new EditText(this);
        et.setText(prefs.note(idx));
        et.setHint(L.t("Write your own notes. They stay on this phone."));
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
            Toast.makeText(this, L.t("Recitation coming soon."), Toast.LENGTH_SHORT).show();
        }
        updatePlayButton();
    }

    private void updatePlayButton() {
        if (playButton == null) return;
        playButton.setImageResource(AudioPlayer.get(this).isPlaying() ? R.drawable.ic_stop : R.drawable.ic_play);
    }
}
