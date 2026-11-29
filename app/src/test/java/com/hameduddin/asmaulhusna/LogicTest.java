package com.hameduddin.asmaulhusna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Unit tests for the app's pure logic. Run by GitHub on every build. */
public class LogicTest {

    // ---------------- Names ----------------

    @Test public void listHasAllahPlus99() {
        assertEquals(100, Names.count());
        assertEquals("Allah", Names.translit(0));
        assertEquals("Ar-Rahman", Names.translit(1));
        assertEquals("As-Sabur", Names.translit(99));
    }

    @Test public void tirmidhiSequenceAroundMuntaqim() {
        // Jami' at-Tirmidhi 3507: At-Tawwab, Al-Muntaqim, Al-'Afuww, Ar-Ra'uf, Malik al-Mulk ...
        String[] expected = {"At-Tawwab", "Al-Muntaqim", "Al-'Afuww", "Ar-Ra'uf", "Malik al-Mulk",
                "Dhu al-Jalal wa-l-Ikram", "Al-Muqsit"};
        for (int i = 0; i < expected.length; i++) assertEquals(expected[i], Names.translit(80 + i));
    }

    @Test public void everyEntryComplete() {
        Set<String> arabic = new HashSet<>();
        for (int i = 0; i < Names.count(); i++) {
            assertEquals(3, Names.LIST[i].length);
            for (String f : Names.LIST[i]) {
                assertFalse("empty field at " + i, f.trim().isEmpty());
                assertEquals("stray spaces at " + i, f.trim(), f);
            }
            assertTrue("Arabic must be unique: " + i, arabic.add(Names.arabic(i)));
        }
    }

    @Test public void majidAndMaajidDiffer() {
        assertEquals("Al-Majid", Names.translit(48));
        assertEquals("Al-Maajid", Names.translit(65));
    }

    @Test public void waliAndWaaliDiffer() {
        assertEquals("Al-Wali", Names.translit(55));
        assertEquals("Al-Waali", Names.translit(77));
    }

    @Test public void noTwoNamesShareATransliteration() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < Names.count(); i++) assertTrue("repeated: " + Names.translit(i), seen.add(Names.translit(i)));
    }

    @Test public void labels() {
        assertEquals("", Names.num(0));
        assertEquals("7", Names.num(7));
        assertEquals("Allah", Names.label(0));
        assertEquals("Allah, 1–8", Names.span(0, 8));
        assertEquals("Allah, 1", Names.span(0, 1));
        assertEquals("10–18", Names.span(10, 18));
        assertEquals("5", Names.span(5, 5));
        assertEquals("The Greatest Name", Names.position(0));
        assertEquals("Name 99 of 99", Names.position(99));
    }

    // ---------------- Set arithmetic ----------------

    @Test public void wrap() {
        assertEquals(0, SetMath.wrap(0, 100));
        assertEquals(99, SetMath.wrap(-1, 100));
        assertEquals(1, SetMath.wrap(101, 100));
        assertEquals(91, SetMath.wrap(-9, 100));
        assertEquals(0, SetMath.wrap(5, 0)); // no division by zero
    }

    @Test public void nameAtStaysInRange() {
        for (int from = 0; from < 100; from += 7) {
            for (int len = 1; from + len <= 100; len += 11) {
                for (int off = -250; off <= 250; off += 13) {
                    int idx = SetMath.nameAt(from, len, off);
                    assertTrue(idx >= from && idx < from + len);
                }
            }
        }
    }

    @Test public void widgetStepsCoverWholeRangeAndWrap() {
        // 9-name sets over all 100 entries: 12 steps come back to the start, every name seen.
        Set<Integer> seen = new HashSet<>();
        int start = 0;
        for (int step = 0; step < 12; step++) {
            for (int i = 0; i < 9; i++) seen.add(SetMath.nameAt(0, 100, start + i));
            start = SetMath.wrap(start + 9, 100);
        }
        assertEquals(100, seen.size());
    }

    @Test public void setsAreFixedBlocksWithoutLooping() {
        int len = 99; // names 1..99
        assertEquals(0, SetMath.setStart(5, 9, len));
        assertEquals(90, SetMath.lastSetStart(9, len));
        assertEquals(9, SetMath.nextSet(0, 9, len));
        assertEquals(-1, SetMath.nextSet(90, 9, len));
        assertEquals(-1, SetMath.prevSet(0, 9, len));
        assertEquals(81, SetMath.prevSet(90, 9, len));
        assertEquals(9, SetMath.setLength(90, 9, len));
        // Sets of 5 over 99: last set holds 4
        assertEquals(95, SetMath.lastSetStart(5, len));
        assertEquals(4, SetMath.setLength(95, 5, len));
        // Widgets cycle by whole sets
        assertEquals(0, SetMath.nextSetCycling(95, 5, len));
        assertEquals(95, SetMath.prevSetCycling(0, 5, len));
        // A misaligned old position snaps to its set
        assertEquals(18, SetMath.setStart(20, 9, len));
        // Walking forward visits every name exactly once, then stops
        Set<Integer> seen = new HashSet<>();
        int s = 0, steps = 0;
        while (s >= 0) {
            for (int i = 0; i < SetMath.setLength(s, 9, len); i++) assertTrue(seen.add(s + i));
            s = SetMath.nextSet(s, 9, len);
            steps++;
        }
        assertEquals(99, seen.size());
        assertEquals(11, steps);
    }

    @Test public void weeklyPeriodChangesOnSunday() {
        // 2026-11-28 is a Saturday, 2026-11-29 a Sunday.
        long sat = java.time.LocalDate.of(2026, 11, 28).toEpochDay();
        assertEquals(SetMath.period(sat - 1, true), SetMath.period(sat, true));
        assertEquals(SetMath.period(sat, true) + 1, SetMath.period(sat + 1, true));
        assertEquals(sat, SetMath.period(sat, false));
    }

    @Test public void dailyNameWalksRange() {
        long d = 20000;
        for (long day = d; day < d + 50; day++) {
            int idx = SetMath.dailyName(day, 10, 9);
            assertTrue(idx >= 10 && idx < 19);
            assertEquals(SetMath.wrap(idx - 10 + 1, 9) + 10, SetMath.dailyName(day + 1, 10, 9));
        }
    }

    // ---------------- Mastery ----------------

    @Test public void masteryLevelsAndEncoding() {
        Mastery m = new Mastery(100);
        m.record(5, true); m.record(5, true); m.record(5, true);
        assertTrue(m.known(5));
        assertEquals(3, m.level(5));
        m.record(5, false);
        assertEquals(1, m.level(5));
        assertFalse(m.known(5));
        for (int i = 0; i < 10; i++) m.record(7, true);
        assertEquals(Mastery.MAX, m.level(7));
        m.record(9, false);
        assertEquals(0, m.level(9));
        Mastery back = Mastery.decode(m.encode(), 100);
        assertEquals(m.encode(), back.encode());
        assertEquals(100, m.encode().length());
    }

    @Test public void masteryDecodeIsRobust() {
        assertEquals(0, Mastery.decode(null, 100).level(3));
        assertEquals(0, Mastery.decode("x9-", 100).level(0));
        assertEquals(4, Mastery.decode("4", 100).level(0));
        assertEquals(0, Mastery.decode("4", 100).level(1));
        // A longer saved string (e.g. from a future list) is cut, not crashed on.
        assertEquals(100, Mastery.decode("1".repeat(150), 100).encode().length());
    }

    @Test public void weakNamesArePickedMoreOften() {
        Mastery m = new Mastery(100);
        for (int i = 0; i < 5; i++) m.record(1, true); // name 1 fully learned
        int[] pool = {1, 2};
        Random r = new Random(42);
        int ones = 0;
        for (int i = 0; i < 10000; i++) if (m.pick(r, pool, -1) == 1) ones++;
        // weight 1 vs 36: name 1 about 2.7% of the time
        assertTrue("picked learned name too often: " + ones, ones < 600);
        assertTrue("never picked learned name", ones > 50);
    }

    @Test public void pickAvoidsRepeatWhenPossible() {
        Mastery m = new Mastery(100);
        Random r = new Random(1);
        for (int i = 0; i < 1000; i++) assertNotEquals(3, m.pick(r, new int[]{3, 4}, 3));
        assertEquals(3, m.pick(r, new int[]{3}, 3)); // only one choice
    }

    @Test public void weakestOrder() {
        Mastery m = new Mastery(100);
        m.record(1, true); m.record(1, true);
        m.record(2, true);
        int[] w = m.weakest(new int[]{1, 2, 3, 4}, 3);
        assertEquals(3, w[0]);
        assertEquals(4, w[1]);
        assertEquals(2, w[2]);
        assertEquals(2, m.weakest(new int[]{1, 2}, 9).length);
    }

    // ---------------- Quiz ----------------

    @Test public void quizOptionsAreDistinctAndContainAnswer() {
        Random r = new Random(7);
        int[] all = new int[100];
        for (int i = 0; i < 100; i++) all[i] = i;
        for (int mode = 0; mode < 4; mode++) {
            for (int ans = 0; ans < 100; ans++) {
                QuizEngine.Question q = QuizEngine.make(r, mode, ans, all, 4);
                assertEquals(4, q.options.length);
                assertEquals(ans, q.options[q.correctPos]);
                Set<String> texts = new HashSet<>();
                for (int o : q.options) assertTrue("duplicate option text", texts.add(Search.fold(QuizEngine.optionText(mode, o))));
            }
        }
    }

    @Test public void sharedMeaningNeverAppearsAsWrongOption() {
        // Al-Majid (48) and Al-Maajid (65) share "The All-Glorious".
        Random r = new Random(3);
        for (int i = 0; i < 2000; i++) {
            QuizEngine.Question q = QuizEngine.make(r, QuizEngine.ARABIC_TO_MEANING, 48, new int[]{48, 65, 49, 50}, 4);
            for (int o : q.options) assertNotEquals(65, o);
        }
    }

    @Test public void quizWorksWithTinyRange() {
        Random r = new Random(5);
        QuizEngine.Question q = QuizEngine.make(r, QuizEngine.MEANING_TO_ARABIC, 10, new int[]{10}, 4);
        assertEquals(4, q.options.length); // filled from the whole list
    }

    // ---------------- Search ----------------

    @Test public void searchIsForgiving() {
        assertTrue(Search.matches(2, "raheem"));
        assertTrue(Search.matches(2, "Rahim"));
        assertTrue(Search.matches(2, "ar-raheem"));
        assertTrue(Search.matches(2, "الرحيم"));
        assertTrue(Search.matches(2, "رحيم"));
        assertTrue(Search.matches(83, "rauf"));
        assertTrue(Search.matches(83, "ra'uf"));
        assertTrue(Search.matches(14, "forgiving"));
        assertTrue(Search.matches(99, "99"));
        assertFalse(Search.matches(98, "99"));
        assertFalse(Search.matches(0, "0"));
        assertTrue(Search.matches(5, "  "));
        assertFalse(Search.matches(1, "zzz"));
    }

    @Test public void foldStripsVowelMarks() {
        assertEquals(Search.fold("الرحمن"), Search.fold("الرَّحْمَٰنُ"));
        assertEquals(Search.fold("الاكرام"), Search.fold("الْإِكْرَامِ"));
    }

    // ---------------- Video links ----------------

    @Test public void youtubeLinksAreRecognised() {
        String id = "dQw4w9WgXcQ";
        String[] links = {
                "https://www.youtube.com/watch?v=" + id,
                "https://youtube.com/watch?feature=share&v=" + id,
                "https://m.youtube.com/watch?v=" + id + "&t=30s",
                "https://youtu.be/" + id,
                "https://youtu.be/" + id + "?si=abc",
                "https://www.youtube.com/shorts/" + id,
                "https://www.youtube.com/embed/" + id,
                "https://www.youtube.com/live/" + id,
                "  https://youtu.be/" + id + "  "};
        for (String l : links) assertEquals(l, id, VideoLink.youtubeId(l));
        assertNull(VideoLink.youtubeId("https://vimeo.com/123"));
        assertNull(VideoLink.youtubeId(""));
        assertNull(VideoLink.youtubeId(null));
    }

    @Test public void videoFilesAreRecognised() {
        assertTrue(VideoLink.isVideoFile("https://example.com/v/name1.mp4"));
        assertTrue(VideoLink.isVideoFile("https://example.com/v/name1.MP4?token=1"));
        assertFalse(VideoLink.isVideoFile("http://example.com/v/name1.mp4")); // not secure
        assertFalse(VideoLink.isVideoFile("https://example.com/page"));
        assertFalse(VideoLink.isWebLink("youtube.com/watch?v=x"));
    }

    // ---------------- Milestones ----------------

    @Test public void milestones() {
        assertEquals(0, Milestones.reached(Milestones.KNOWN_STEPS, 0));
        assertEquals(1, Milestones.reached(Milestones.KNOWN_STEPS, 1));
        assertEquals(6, Milestones.reached(Milestones.KNOWN_STEPS, 99));
        assertEquals(5, Milestones.reached(Milestones.KNOWN_STEPS, 98));
        assertEquals("10 names learned", Milestones.newlyReached(Milestones.KNOWN_STEPS, Milestones.KNOWN_LABELS, 9, 10));
        assertNull(Milestones.newlyReached(Milestones.KNOWN_STEPS, Milestones.KNOWN_LABELS, 10, 11));
        assertNull(Milestones.newlyReached(Milestones.KNOWN_STEPS, Milestones.KNOWN_LABELS, 11, 10));
        assertEquals(Milestones.KNOWN_STEPS.length, Milestones.KNOWN_LABELS.length);
        assertEquals(Milestones.ANSWER_STEPS.length, Milestones.ANSWER_LABELS.length);
    }
}
