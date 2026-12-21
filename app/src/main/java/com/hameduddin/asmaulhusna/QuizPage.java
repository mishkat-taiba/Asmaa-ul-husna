package com.hameduddin.asmaulhusna;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Random;

/**
 * Multiple-choice quiz over the study range. Weak names come up more often; every answer
 * updates that name's level (see Mastery).
 */
public final class QuizPage {
    private static final int OPTIONS = 4;
    private static final int RIGHT = 0xFF2E7D32, WRONG = 0xFFC62828;

    private final Activity a;
    private final Runnable refresh;
    private final Random random = new Random();

    private QuizEngine.Question q;
    private int chosen = -1;
    private int sessionRight, sessionTotal;
    private int lastAnswer = -1;

    public QuizPage(Activity a, Runnable refresh) {
        this.a = a;
        this.refresh = refresh;
    }

    private int[] pool(Prefs p) {
        int[] pool = new int[p.rangeLen()];
        for (int i = 0; i < pool.length; i++) pool[i] = p.rangeFrom() + i;
        return pool;
    }

    private void next(Prefs p) {
        int[] pool = pool(p);
        int mode = p.quizMode();
        int answer;
        if (mode == QuizEngine.LISTEN_TO_ARABIC) {
            // Only names that have a recording.
            java.util.List<Integer> withAudio = new java.util.ArrayList<>();
            for (int idx : pool) if (AudioPlayer.hasAudio(a, idx)) withAudio.add(idx);
            if (withAudio.isEmpty()) {
                p.setQuizMode(QuizEngine.ARABIC_TO_MEANING);
                Toast.makeText(a, L.t("No recordings yet, so listening questions are not available."), Toast.LENGTH_LONG).show();
                mode = QuizEngine.ARABIC_TO_MEANING;
                answer = p.mastery().pick(random, pool, lastAnswer);
            } else {
                int[] ap = new int[withAudio.size()];
                for (int i = 0; i < ap.length; i++) ap[i] = withAudio.get(i);
                answer = p.mastery().pick(random, ap, lastAnswer);
            }
        } else {
            answer = p.mastery().pick(random, pool, lastAnswer);
        }
        q = QuizEngine.make(random, mode, answer, pool, OPTIONS);
        chosen = -1;
        lastAnswer = answer;
        if (mode == QuizEngine.LISTEN_TO_ARABIC) AudioPlayer.get(a).play(new int[]{answer}, 1);
    }

    private void answer(Prefs p, int pos) {
        if (chosen >= 0 || q == null) return;
        chosen = pos;
        boolean right = pos == q.correctPos;
        Mastery m = p.mastery();
        int knownBefore = m.knownCount(Names.first(), Names.count() - 1);
        m.record(q.answer, right);
        p.setMastery(m);
        int answeredBefore = p.answered();
        p.setAnswered(answeredBefore + 1);
        sessionTotal++;
        if (right) sessionRight++;

        String milestone = Milestones.newlyReached(Milestones.knownSteps(Names.total()), Milestones.knownLabels(Names.total()),
                knownBefore, m.knownCount(Names.first(), Names.count() - 1));
        if (milestone == null) {
            milestone = Milestones.newlyReached(Milestones.ANSWER_STEPS, Milestones.ANSWER_LABELS,
                    answeredBefore, answeredBefore + 1);
        }
        if (milestone != null) {
            new android.app.AlertDialog.Builder(a)
                    .setTitle(L.t("Milestone reached"))
                    .setMessage(L.t(milestone + ". Alhamdulillah."))
                    .setPositiveButton(L.t("Continue"), null)
                    .show();
        }
    }

    private void resetDialog(Prefs p) {
        String[] choices = {"Start a new session (clears this session's score)",
                "Reset all quiz progress (learned names and milestones)"};
        new android.app.AlertDialog.Builder(a)
                .setTitle(L.t("Reset quiz"))
                .setItems(choices, (d, which) -> {
                    if (which == 0) {
                        sessionRight = 0;
                        sessionTotal = 0;
                        next(p);
                        refresh.run();
                    } else {
                        new android.app.AlertDialog.Builder(a)
                                .setTitle(L.t("Reset all progress?"))
                                .setMessage(L.t("This clears every learned name and milestone on this phone. It cannot be undone."))
                                .setNegativeButton(L.t("Cancel"), null)
                                .setPositiveButton(L.t("Reset"), (d2, w) -> {
                                    Mastery m = p.mastery();
                                    m.reset();
                                    p.setMastery(m);
                                    p.setAnswered(0);
                                    sessionRight = 0;
                                    sessionTotal = 0;
                                    next(p);
                                    refresh.run();
                                })
                                .show();
                    }
                })
                .setNegativeButton(L.t("Cancel"), null)
                .show();
    }

    public View build(Ui ui) {
        Prefs p = new Prefs(a);
        // Only two quiz types: they test knowing the Names, not Arabic reading or listening.
        if (p.quizMode() > QuizEngine.MEANING_TO_ARABIC) p.setQuizMode(QuizEngine.ARABIC_TO_MEANING);
        if (q == null || q.answer < p.rangeFrom() || q.answer > p.rangeTo() || q.mode != p.quizMode()) next(p);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout col = ui.column();
        col.setPadding(ui.dp(16), ui.dp(4), ui.dp(16), ui.dp(24));
        scroll.addView(col);

        // Quiz type: all four visible, two per row
        java.util.List<View> modes = new java.util.ArrayList<>();
        for (int m = 0; m <= QuizEngine.MEANING_TO_ARABIC; m++) {
            final int mode = m;
            TextView chip = ui.chip(QuizEngine.MODE_NAMES[m], m == p.quizMode(), ui.accent, v -> {
                p.setQuizMode(mode);
                AudioPlayer.get(a).stop();
                q = null;
                refresh.run();
            });
            chip.setPadding(ui.dp(4), 0, ui.dp(4), 0);
            chip.setMaxLines(1);
            chip.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13);
            chip.setMinHeight(ui.dp(Ui.CONTROL_DP));
            chip.setGravity(android.view.Gravity.CENTER);
            modes.add(chip);
        }
        col.addView(ui.grid(modes, 2));

        // Score
        Mastery mastery = p.mastery();
        TextView score = ui.centered("This session: " + sessionRight + " of " + sessionTotal
                + "   ·   Learned: " + mastery.knownCount(p.rangeFrom(), p.rangeTo()) + " of " + p.rangeLen(),
                13, ui.sub, false);
        boolean compact = ui.shortScreen(); // a small phone or large text: all four answers stay on screen
        score.setPadding(0, ui.dp(compact ? 6 : 12), 0, ui.dp(compact ? 2 : 4));
        col.addView(score);
        TextView reset = ui.centered("Reset quiz", 13, ui.link, true);
        reset.setPadding(0, ui.dp(compact ? 2 : 4), 0, ui.dp(compact ? 4 : 8));
        reset.setOnClickListener(v -> resetDialog(p));
        col.addView(reset);

        // Prompt
        LinearLayout card = ui.column();
        card.setGravity(Gravity.CENTER);
        card.setPadding(ui.dp(16), ui.dp(compact ? 12 : 22), ui.dp(16), ui.dp(compact ? 12 : 22));
        card.setMinimumHeight(ui.dp(compact ? 110 : 170));
        card.setBackground(ui.pill(ui.card, ui.divider, 20));
        int idx = q.answer;
        switch (q.mode) {
            case QuizEngine.ARABIC_TO_MEANING:
                TextView qa = ui.centered("What does this name mean?", 13, ui.link, true);
                qa.setPadding(0, 0, 0, ui.dp(compact ? 6 : 14));
                card.addView(qa);
                card.addView(ui.arabic(Names.arabic(idx), Ui.AR_QUIZ, ui.primary));
                break;
            case QuizEngine.MEANING_TO_ARABIC:
                TextView qm = ui.centered("Which name means:", 13, ui.link, true);
                qm.setPadding(0, 0, 0, ui.dp(12));
                card.addView(qm);
                card.addView(ui.name(Names.meaning(idx), 24, ui.text, true));
                break;
            case QuizEngine.TRANSLIT_TO_ARABIC:
                card.addView(ui.centered("Which is this name in Arabic?", 13, ui.link, true));
                card.addView(ui.name(Names.translit(idx), 28, ui.text, true));
                break;
            default:
                card.addView(ui.centered("Listen. Which name is it?", 13, ui.link, true));
                TextView play = ui.smallButton("▶︎ Play again", v -> AudioPlayer.get(a).play(new int[]{idx}, 1));
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                plp.setMargins(0, ui.dp(12), 0, 0);
                card.addView(play, plp);
                break;
        }
        col.addView(card, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 8));

        // Options
        boolean arabicOptions = q.mode != QuizEngine.ARABIC_TO_MEANING;
        LinearLayout pair = null; // on a short screen the answers go two by two
        for (int i = 0; i < q.options.length; i++) {
            final int pos = i;
            int opt = q.options[i];
            String text = QuizEngine.optionText(q.mode, opt);
            int fill = ui.card, stroke = ui.divider, color = arabicOptions ? ui.primary : ui.text;
            if (chosen >= 0) {
                if (i == q.correctPos) { fill = RIGHT; stroke = 0; color = Color.WHITE; }
                else if (i == chosen) { fill = WRONG; stroke = 0; color = Color.WHITE; }
            }
            TextView b = arabicOptions ? ui.arabic(text, Ui.AR_OPTION, color) : ui.name(text, compact ? 15 : 16, color, true);
            b.setPadding(ui.dp(12), ui.dp(arabicOptions || compact ? 6 : 14), ui.dp(12), ui.dp(arabicOptions || compact ? 6 : 14));
            b.setBackground(ui.pill(fill, stroke, 16));
            b.setMinHeight(ui.dp(compact ? 52 : 60)); // all four options the same height
            b.setGravity(Gravity.CENTER);
            b.setOnClickListener(v -> { answer(p, pos); refresh.run(); });
            if (compact) {
                if (i % 2 == 0) {
                    pair = ui.row();
                    pair.setBaselineAligned(false);
                    col.addView(pair, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0));
                }
                b.setMinHeight(ui.dp(64)); // room for a two-line meaning; both answers in a row the same height
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
                lp.setMargins(ui.dp(3), ui.dp(3), ui.dp(3), ui.dp(3));
                pair.addView(b, lp);
            } else {
                col.addView(b, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 5));
            }
        }

        // Feedback and next
        if (chosen >= 0) {
            boolean right = chosen == q.correctPos;
            TextView fb = ui.centered(right ? "Correct" : "The answer is " + (p.translitOn() ? Names.translit(idx) + ", " : "")
                    + Names.meaning(idx), 15, right ? RIGHT : WRONG, true);
            fb.setPadding(0, ui.dp(12), 0, ui.dp(4));
            col.addView(fb);
            LinearLayout row = ui.row();
            row.addView(ui.outlineButton("Details", v -> a.startActivity(DetailActivity.intent(a, idx))), ui.weight());
            row.addView(ui.bigButton("Next ›", v -> { next(p); refresh.run(); }), ui.weight());
            col.addView(row);
        } else {
            TextView skip = ui.smallButton("Skip", v -> { next(p); refresh.run(); });
            col.addView(skip, ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 4, 8));
        }
        return scroll;
    }
}
