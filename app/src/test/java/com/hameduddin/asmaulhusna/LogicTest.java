package com.hameduddin.asmaulhusna;

import static org.junit.Assert.assertArrayEquals;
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

    @Test public void listsHaveTheVerifiedCounts() {
        Names.use("tirmidhi");
        assertEquals(99, Names.count());
        assertEquals(99, Names.total());
        assertEquals("Allah", Names.translit(0));
        assertEquals("As-Sabur", Names.translit(98));
        Names.use("ibnmajah");
        assertEquals(100, Names.count());
        assertEquals("Al-Wahid", Names.translit(1));
        Names.use("ibnhajar");
        assertEquals(99, Names.count());
        assertEquals(99, Names.total());
        assertEquals("Allah", Names.translit(0));
        assertEquals("As-Samad", Names.translit(98));
        assertEquals("Al-Muhit", Names.translit(34));
        Names.use("mishkat");
        assertEquals(103, Names.count());
        assertEquals(103, Names.total());
        Names.use("combined");
        assertEquals(143, Names.count());
        assertEquals(142, Names.total());
        Names.use("nonsense");
        assertEquals("common", Names.listId());
    }

    @Test public void commonRecitationIsTirmidhiWithAhadAllahFirst() {
        Names.use("common");
        assertTrue(Names.allahNumbered());   // Allah is name 1, as in al-Tirmidhi's narration
        assertEquals(100, Names.count());
        assertEquals(100, Names.total());
        assertEquals("1", Names.num(0));
        assertEquals("Ar-Rahman", Names.translit(1));
        // al-Wahid, al-Ahad, as-Samad, then al-Tirmidhi's order unchanged (al-Muntaqim stays before al-'Afuww)
        int w = Names.posOfKey("wahid");
        assertEquals(w + 1, Names.posOfKey("ahad"));
        assertEquals(w + 2, Names.posOfKey("samad"));
        assertEquals(Names.posOfKey("tawwab") + 1, Names.posOfKey("muntaqim"));
        assertEquals("As-Sabur", Names.translit(99));
        assertEquals("100", Names.num(99));
    }


    @Test public void tirmidhiHasNoAhadAndCountsAllahFirst() {
        Names.use("tirmidhi");
        assertEquals(-1, Names.posOfKey("ahad"));
        assertTrue(Names.allahNumbered());
        assertEquals(0, Names.first());
        assertEquals("1", Names.num(0));
        assertEquals("Name 1 of 99", Names.position(0));
        assertEquals("Name 99 of 99", Names.position(98));
        assertEquals("1–9", Names.span(0, 8));
        // Jami' at-Tirmidhi 3507: At-Tawwab, Al-Muntaqim, Al-'Afuww, Ar-Ra'uf, Malik al-Mulk ...
        String[] expected = {"At-Tawwab", "Al-Muntaqim", "Al-'Afuww", "Ar-Ra'uf", "Malik al-Mulk",
                "Dhu al-Jalal wa-l-Ikram", "Al-Muqsit"};
        int t = Names.posOfKey("tawwab");
        for (int i = 0; i < expected.length; i++) assertEquals(expected[i], Names.translit(t + i));
    }

    @Test public void mishkatListMatchesTheHandout() {
        Names.use("mishkat");
        assertTrue(Names.allahNumbered());   // Allah counted as name 1
        assertEquals(0, Names.first());
        assertEquals("1", Names.num(0));
        assertTrue(Names.posOfKey("ahad") > 0);
        // As recited in class (15 December 2026)
        assertEquals("Al-Mun'im", Names.translit(Names.posOfKey("tawwab") + 1));
        assertEquals("Al-Muntaqim", Names.translit(Names.posOfKey("munim") + 1));
        assertEquals("Al-'Afuww", Names.translit(Names.posOfKey("muntaqim") + 1));
        assertEquals("Ar-Rabb", Names.translit(Names.posOfKey("muqsit") - 1));
        assertEquals("Al-Mu'ti", Names.translit(Names.posOfKey("mani") - 1));
        assertEquals("Mishkat Taiba", Names.listedIn(Names.posOfKey("munim")));
        assertEquals("As-Sabur", Names.translit(102));
        assertEquals("Name 103 of 103", Names.position(102));
    }


    @Test public void ibnMajahNamesEachOnce() {
        Names.use("ibnmajah");
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < Names.count(); i++) assertTrue(seen.add(Names.cat(i)));
        assertTrue(Names.posOfKey("ahad") > 0);
    }

    @Test public void combinedHoldsEveryListedName() {
        Names.use("combined");
        for (int l = 0; l < NamesData.LIST.length; l++)
            for (int c : NamesData.LIST[l]) assertTrue("missing " + NamesData.KEY[c], Names.posOfCat(c) >= 0);
        assertEquals(NamesData.KEY.length, Names.count());
    }

    @Test public void everyCatalogueEntryComplete() {
        Set<String> arabic = new HashSet<>(), tr = new HashSet<>(), keys = new HashSet<>();
        for (int c = 0; c < NamesData.KEY.length; c++) {
            for (String f : new String[]{NamesData.KEY[c], NamesData.AR[c], NamesData.TR[c], NamesData.EN[c], NamesData.LISTED_IN[c]}) {
                assertFalse("empty field at " + c, f.trim().isEmpty());
                assertEquals("stray spaces at " + c, f.trim(), f);
            }
            assertTrue("Arabic must be unique: " + c, arabic.add(NamesData.AR[c]));
            assertTrue("repeated: " + NamesData.TR[c], tr.add(NamesData.TR[c]));
            assertTrue("repeated key: " + NamesData.KEY[c], keys.add(NamesData.KEY[c]));
        }
    }

    @Test public void majidAndMaajidDiffer() {
        Names.use("combined");
        assertEquals("Al-Majid", Names.translit(48));
        assertEquals("Al-Maajid", Names.translit(65));
    }

    @Test public void waliAndWaaliDiffer() {
        Names.use("combined");
        assertEquals("Al-Wali", Names.translit(55));
        assertEquals("Al-Waali", Names.translit(77));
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
        Names.use("combined");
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
        Names.use("combined");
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
        Names.use("combined");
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
        Names.use("tirmidhi");
        assertTrue(Search.matches(0, "1"));
        assertTrue(Search.matches(98, "99"));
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

    @Test public void widgetRowsReadRightToLeft() {
        // 9 names: the first row is 1 2 3 from the right, so the boxes left to right hold 3 2 1
        assertEquals(2, SetMath.slot(0, 9));
        assertEquals(0, SetMath.slot(2, 9));
        assertEquals(5, SetMath.slot(3, 9));
        assertEquals(6, SetMath.slot(8, 9));
        assertEquals(2, SetMath.slot(0, 3));
        assertEquals(3, SetMath.slot(3, 5)); // the 5-name list stays top to bottom
    }

    @Test public void milestones() {
        int[] st = Milestones.knownSteps(99);
        String[] lb = Milestones.knownLabels(99);
        assertEquals(st.length, lb.length);
        assertEquals(0, Milestones.reached(st, 0));
        assertEquals(1, Milestones.reached(st, 1));
        assertEquals(6, Milestones.reached(st, 99));
        assertEquals(5, Milestones.reached(st, 98));
        assertEquals("All 99 names learned", lb[lb.length - 1]);
        assertEquals("All 124 names learned", Milestones.knownLabels(124)[5]);
        assertEquals(100, Milestones.knownSteps(100)[5]);
        assertEquals("10 names learned", Milestones.newlyReached(st, lb, 9, 10));
        assertNull(Milestones.newlyReached(st, lb, 10, 11));
        assertNull(Milestones.newlyReached(st, lb, 11, 10));
    }

    @Test public void arabicTextIsTranslatedWholeAndInPieces() {
        L.ar = true;
        try {
            assertEquals("الإعدادات", L.t("Settings"));
            assertEquals("المجموعة 3 من 12", L.t("Set 3 of 12"));
            assertEquals("الاسم 5 من 99", L.t("Name 5 of 99"));
            assertEquals("3 أسماء", L.t("3 names"));
            assertEquals("تدرس: 1 إلى 99  ·  99 اسمًا", L.t("Studying: 1 to 99  ·  99 names"));
            assertEquals("مرات", L.t("5 times").split(" ")[1]);
            assertEquals("صحيح البخاري 834", L.t("Sahih al-Bukhari 834"));
            assertEquals("سنن أبي داود 1516 (صحيح)", L.t("Sunan Abi Dawud 1516 (sahih)"));
            assertEquals("القرآن 2:286", L.t("Qur'an 2:286"));
        } finally {
            L.ar = false;
        }
        assertEquals("Settings", L.t("Settings"));
    }

    @Test public void recitationMatchesNamesAsTheyAreSpoken() {
        assertArrayEquals(new String[]{"ذو", "جلال", "اكرام"}, Recite.tokens("ذُو الْجَلَالِ وَالْإِكْرَامِ"));
        assertArrayEquals(new String[]{"مالك", "ملك"}, Recite.tokens("مَالِكُ الْمُلْكِ"));
        assertEquals("رحمن", Recite.words("الرحمن")[0]);
        assertTrue(Recite.same(Recite.norm("المؤمن"), Recite.tokens("الْمُؤْمِنُ")[0]));
        assertTrue(Recite.same(Recite.norm("المهيمن"), Recite.tokens("الْمُهَيْمِنُ")[0]));
        assertTrue(Recite.same(Recite.norm("القدوس"), Recite.norm("القدّوس")));
        assertTrue(Recite.same(Recite.norm("الرؤوف"), Recite.norm("الرءوف")));   // spelled two ways
        assertFalse(Recite.same(Recite.norm("الرحيم"), Recite.norm("الحكيم")));
        assertFalse(Recite.same(Recite.norm("العزيز"), Recite.norm("الجبار")));
        assertTrue(Recite.filler(Recite.norm("هو")));
        assertTrue(Recite.filler(Recite.norm("الله")));
        assertEquals(2, Recite.matchName(new String[]{"الله", "رحمن", "رحيم"}, "رحيم", 1));
        assertEquals(-1, Recite.matchName(new String[]{"الله", "رحمن", "رحيم"}, "رحيم", 2));
    }

    @Test public void everyNameStartsDifferentlyFromItsNeighbour() {
        // Recitation tells names apart by their first word; neighbours in a list must not look alike.
        for (int l = 0; l < Names.lists(); l++) {
            Names.use(NamesData.LIST_ID[l]);
            for (int i = 1; i < Names.count(); i++) {
                String a = Recite.tokens(Names.arabic(i - 1))[0], b = Recite.tokens(Names.arabic(i))[0];
                assertFalse(NamesData.LIST_ID[l] + " " + a + " / " + b, Recite.same(a, b) && !Names.key(i).startsWith(Names.key(i - 1)));
            }
        }
        Names.use("tirmidhi");
    }

    // ---- Recitation grid, fed with text as the phone's speech recognition writes it (no vowel marks) ----

    private static String plain(String ar) { return ar.replaceAll("[\\u064B-\\u065F\\u0670]", "").replace("ٱ", "ا"); }

    @Test public void aNamePassedOverIsTakenFromAnotherGuess() {
        // Allah, ar-Rahman, (ar-Rahim dropped by the phone), al-Malik: ar-Rahim turns amber
        Recite.Grid g = gridFor("common");
        say(g, "الله الرحمن الملك");
        assertEquals(Recite.Grid.MISSED, g.state[2]);
        // The phone's second guess for the same stretch has it
        boolean got = false;
        for (String w : Recite.words("الله الرحمن الرحيم الملك")) got |= g.rescue(w);
        assertTrue(got);
        assertEquals(Recite.Grid.DONE, g.state[2]);
        // A name far behind, or one not yet reached, is never taken this way
        assertFalse(g.rescue(Recite.words("السميع")[0]));
        Names.use("tirmidhi");
    }

    private static Recite.Grid gridFor(String list) {
        Names.use(list);
        String[] ar = new String[Names.count()];
        for (int i = 0; i < ar.length; i++) ar[i] = Names.arabic(i);
        return new Recite.Grid(ar);
    }

    private static void say(Recite.Grid g, String text) {
        for (String w : Recite.words(text)) g.hear(w);
    }

    private static String names(int... pos) {
        StringBuilder sb = new StringBuilder();
        for (int i : pos) sb.append(plain(Names.arabic(i))).append(' ');
        return sb.toString();
    }

    private static int[] range(int from, int to) {
        int[] r = new int[to - from];
        for (int i = from; i < to; i++) r[i - from] = i;
        return r;
    }

    @Test public void recitingEveryListPerfectlyFillsEveryBox() {
        for (String list : NamesData.LIST_ID) {
            Recite.Grid g = gridFor(list);
            say(g, names(range(0, Names.count())));
            assertEquals(list + " recited", (long) Names.count(), (long) g.count(Recite.Grid.DONE));
            assertEquals(list + " missed", 0, g.count(Recite.Grid.MISSED));
        }
        Names.use("tirmidhi");
    }

    @Test public void openingWordsAndPraiseBetweenNamesAreIgnored() {
        Recite.Grid g = gridFor("tirmidhi");
        say(g, "هو الله الذي لا إله إلا هو الرحمن الرحيم الملك القدوس جل جلاله السلام");
        assertEquals(6, g.count(Recite.Grid.DONE));
        assertEquals(0, g.count(Recite.Grid.MISSED));
        Names.use("tirmidhi");
    }

    @Test public void namesSaidOutOfOrderWithinAFewAreAllCounted() {
        Recite.Grid g = gridFor("tirmidhi");
        say(g, names(0, 1, 2, 4, 3, 5, 7, 6));   // two pairs swapped, as happens when the phone's text arrives late
        assertEquals(8, g.count(Recite.Grid.DONE));
        assertEquals(0, g.count(Recite.Grid.MISSED));
        Names.use("tirmidhi");
    }

    @Test public void aSkippedNameTurnsAmberAtOnce() {
        Recite.Grid g = gridFor("tirmidhi");
        say(g, names(0, 1, 2, 4));               // al-Malik (3) left out
        assertEquals(Recite.Grid.MISSED, g.state[3]);
        assertEquals(1, g.count(Recite.Grid.MISSED));
        say(g, names(3));                         // going back for it still counts
        assertEquals(Recite.Grid.DONE, g.state[3]);
        say(g, names(7));                         // two skipped: still accepted
        assertEquals(Recite.Grid.DONE, g.state[7]);
        assertEquals(2, g.count(Recite.Grid.MISSED));
        Names.use("tirmidhi");
    }

    @Test public void namesOfSeveralWordsAndSpellingsAreRecognised() {
        Recite.Grid g = gridFor("tirmidhi");
        int rauf = Names.posOfKey("rauf"), mulk = Names.posOfKey("malikmulk"), dhul = Names.posOfKey("dhuljalal");
        g.furthest = rauf - 1;
        say(g, "الرءوف مالك الملك ذو الجلال و الإكرام");
        assertEquals(Recite.Grid.DONE, g.state[rauf]);
        assertEquals(Recite.Grid.DONE, g.state[mulk]);
        assertEquals(Recite.Grid.DONE, g.state[dhul]);
        Names.use("tirmidhi");
    }

    @Test public void aOneWordNameIsNotLostBehindALongerOne() {
        Recite.Grid g = gridFor("ibnhajar");
        int maalik = Names.posOfKey("maalik");
        g.furthest = maalik - 1;
        say(g, "المالك الشديد");                   // al-Maalik, not Malik al-Mulk; the next word is a different name
        assertEquals(Recite.Grid.DONE, g.state[maalik]);
        assertEquals(Recite.Grid.DONE, g.state[Names.posOfKey("shadid")]);
        Names.use("tirmidhi");
    }

    @Test public void namesThatDifferOnlyInPatternAreToldApart() {
        Recite.Grid g = gridFor("tirmidhi");
        int ghaffar = Names.posOfKey("ghaffar"), ghafur = Names.posOfKey("ghafur");
        g.furthest = ghaffar - 1;
        say(g, "الغفار");
        assertEquals(Recite.Grid.DONE, g.state[ghaffar]);
        assertEquals(Recite.Grid.TODO, g.state[ghafur]);
        Recite.Grid h = gridFor("ibnhajar");
        int qadeer = Names.posOfKey("qadir_q");
        h.furthest = qadeer - 1;
        say(h, "القدير");
        assertEquals(Recite.Grid.DONE, h.state[qadeer]);
        assertEquals(Recite.Grid.TODO, h.state[Names.posOfKey("qadir")]);
        Names.use("tirmidhi");
    }

    @Test public void wordsFarAheadAreNotTakenAsNames() {
        Recite.Grid g = gridFor("tirmidhi");
        say(g, names(0, 1));
        say(g, plain(Names.arabic(60)));          // a name far down the list: not accepted, nothing skipped
        assertEquals(2, g.count(Recite.Grid.DONE));
        assertEquals(0, g.count(Recite.Grid.MISSED));
        assertTrue(g.holding);
        Names.use("tirmidhi");
    }

    @Test public void wordsCloseToTheNameDueCount() {
        // A real recitation of the Mishkat list, as the phone wrote it (15 December 2026): المبدع for المبدئ,
        // الوارث for الوالي, الغفور for العفو, البعيث for الباعث, البور for البر, plus du'a and extra words.
        Recite.Grid g = gridFor("mishkat");
        String heard = "بسم الله الرحمن الرحيم ولله الأسماء الحسنى فادعوه بها هو الله الذي لا إله إلا هو الرحمن الرحيم الملك القدوس السلام المؤمن المهيمن العزيز الجبار المتكبر الخالق البارئ المصور الغفار القهار الوهاب الرزاق الفتاح العليم القابض الباسط الخافض الرافع المعز المذل السميع البصير الحكم العدل اللطيف الخبير الحليم العظيم الغفور الشكور العلي الكبير الحفيظ المقيت الحسيب الجليل الكريم الرقيب المجيب الواسع الحكيم الودود المجيد البعيث الشهيد الحق الوكيل القوي المتين الولي الحميد المحصي المبدع المعيد المحيي المميت الحي القيوم الحي القيوم الواجد الماجد الواحد الأحد الصمد القادر المقتدر المقدم المؤخر الأول الآخر الظاهر الباطن الوارث المتعال البور التواب المنعم المنتقم الغفور الرؤوف مالك الملك ذو الجلال والإكرام الرب المقسط الجامع الغني المغني المعطي المانع الضار النافع النور الهادي البديع الباقي الورث الرشيد الصبور يا ربي صل وسلم دائما أبدا على حبيبك خير الخلق كلهم";
        for (String w : Recite.words(heard)) g.hear(w);
        assertEquals(g.size(), g.count(Recite.Grid.DONE));
        Names.use("tirmidhi");
    }

    @Test public void skippingThreeOrMoreWaitsForTheRightName() {
        Recite.Grid g = gridFor("tirmidhi");
        say(g, names(0, 1, 2, 3));
        say(g, names(7, 8, 9));                   // names 4 to 6 skipped: too many
        assertEquals(4, g.count(Recite.Grid.DONE));
        assertEquals(0, g.count(Recite.Grid.MISSED));
        assertTrue(g.holding);
        assertEquals(4, g.next());
        say(g, names(4, 5, 6, 7));                // back to the gap, and on
        assertFalse(g.holding);
        assertEquals(8, g.count(Recite.Grid.DONE));
        Names.use("tirmidhi");
    }

    @Test public void strayWordsChangeNothing() {
        Recite.Grid g = gridFor("tirmidhi");
        say(g, "الله كتاب قلم الرحمن");
        assertEquals(2, g.count(Recite.Grid.DONE));
        assertEquals(0, g.count(Recite.Grid.MISSED));
        Names.use("tirmidhi");
    }

    @Test public void theTargetStaysOnTheGap() {
        Recite.Grid g = gridFor("tirmidhi");
        say(g, names(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26));
        say(g, names(35, 36));                    // the phone dropped 28 to 35
        assertEquals(27, g.next());               // the box to watch is still 28, not 38
        assertEquals(Recite.Grid.TODO, g.state[35]);
        say(g, names(27, 28));
        assertEquals(29, g.next());
        Names.use("tirmidhi");
    }

    @Test public void callAndResponseHearsTheWholeName() {
        String[] mulk = Recite.tokens("مَالِكُ الْمُلْكِ");
        assertTrue(Recite.says(Recite.words("مالك الملك"), mulk));
        assertTrue(Recite.says(Recite.words("يا مالكَ المُلك"), mulk));
        assertFalse(Recite.says(Recite.words("الملك"), mulk));
        String[] jalal = Recite.tokens("ذُو الْجَلَالِ وَالْإِكْرَامِ");
        assertTrue(Recite.says(Recite.words("ذو الجلال و الإكرام"), jalal));
        assertFalse(Recite.says(Recite.words("ذو الجلال"), jalal));
        assertFalse(Recite.says(Recite.words("العظيم"), Recite.tokens("الْعَلِيمُ")));
        assertTrue(Recite.says(Recite.words("العليم"), Recite.tokens("الْعَلِيمُ")));
    }
}
