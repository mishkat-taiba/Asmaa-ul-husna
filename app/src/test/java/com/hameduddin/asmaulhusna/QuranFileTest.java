package com.hameduddin.asmaulhusna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

/** Checks app/src/main/assets/quran.json, the Qur'an study made by tools/quran_study.py. */
public class QuranFileTest {

    @SuppressWarnings("unchecked")
    private static Map<String, Object> load() throws Exception {
        Path p = Paths.get("src/main/assets/quran.json");
        if (!Files.exists(p)) p = Paths.get("app/src/main/assets/quran.json");
        return (Map<String, Object>) new ContentFileTest.Json(new String(Files.readAllBytes(p), StandardCharsets.UTF_8)).parse();
    }

    private static boolean known(Map<String, Object> root, String key) {
        return Names.catOfKey(key) >= 0 || ((Map<String, Object>) root.get("extra")).containsKey(key);
    }

    @SuppressWarnings("unchecked")
    @Test public void quranFileIsConsistent() throws Exception {
        Map<String, Object> root = load();
        Map<String, Object> names = (Map<String, Object>) root.get("names");
        for (Map.Entry<String, Object> e : names.entrySet()) {
            assertTrue("unknown name key " + e.getKey(), known(root, e.getKey()));
            Map<String, Object> n = (Map<String, Object>) e.getValue();
            int count = ((Double) n.get("count")).intValue();
            if (!Boolean.TRUE.equals(n.get("sample")))
                assertEquals("count and verse list differ for " + e.getKey(), count, ((List<Object>) n.get("refs")).size());
            for (Object r : (List<Object>) n.get("refs"))
                assertTrue("bad verse reference " + r, ((String) r).matches("\\d{1,3}:\\d{1,3}"));
        }
        // Well known totals, as a guard against a broken search
        assertEquals(2699, ((Double) ((Map<String, Object>) names.get("allah")).get("count")).intValue());
        assertEquals(57, ((Double) ((Map<String, Object>) names.get("rahman")).get("count")).intValue());
        assertEquals(91, ((Double) ((Map<String, Object>) names.get("ghafur")).get("count")).intValue());
        assertEquals(114, ((Double) ((Map<String, Object>) names.get("rahim")).get("count")).intValue());

        List<Object> themes = (List<Object>) root.get("themes");
        for (Object o : (List<Object>) root.get("pairs")) {
            Map<String, Object> p = (Map<String, Object>) o;
            assertTrue("pair key " + p.get("a"), known(root, (String) p.get("a")));
            assertTrue("pair key " + p.get("b"), known(root, (String) p.get("b")));
            assertTrue("pair theme " + p.get("theme"), themes.contains(p.get("theme")));
            assertEquals(((Double) p.get("count")).intValue(), ((List<Object>) p.get("refs")).size());
        }
        // every verse number shown can be opened
        Path vp = Paths.get("src/main/assets/verses.json");
        if (!Files.exists(vp)) vp = Paths.get("app/src/main/assets/verses.json");
        Map<String, Object> verses = (Map<String, Object>) ((Map<String, Object>) new ContentFileTest.Json(
                new String(Files.readAllBytes(vp), StandardCharsets.UTF_8)).parse()).get("verses");
        for (Map.Entry<String, Object> e : names.entrySet()) {
            for (Object r : (List<Object>) ((Map<String, Object>) e.getValue()).get("refs"))
                assertTrue("verse text missing for " + r, verses.containsKey(r));
            Map<String, Object> verbs = (Map<String, Object>) ((Map<String, Object>) e.getValue()).get("verbs");
            if (verbs != null)
                for (Object r : (List<Object>) verbs.get("refs")) assertTrue("verse text missing for " + r, verses.containsKey(r));
        }
        for (Object o : (List<Object>) root.get("passages"))
            for (Object k : (List<Object>) ((Map<String, Object>) o).get("keys")) assertTrue("passage key " + k, known(root, (String) k));
    }
}
