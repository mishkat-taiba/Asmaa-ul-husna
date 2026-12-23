package com.hameduddin.asmaulhusna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Checks app/src/main/assets/content.json, so a typo made while editing it on GitHub
 * stops the build with a clear message instead of reaching students.
 */
public class ContentFileTest {

    private static Object load() throws Exception {
        Path p = Paths.get("src/main/assets/content.json");
        if (!Files.exists(p)) p = Paths.get("app/src/main/assets/content.json");
        String s = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
        return new Json(s).parse();
    }

    @SuppressWarnings("unchecked")
    @Test public void contentFileIsValid() throws Exception {
        Map<String, Object> root = (Map<String, Object>) load();
        assertTrue("\"version\" must be a number", root.get("version") instanceof Double);

        List<Object> names = (List<Object>) root.get("names");
        assertEquals("content.json must have one entry per name in the catalogue", NamesData.KEY.length, names.size());
        Set<String> seen = new HashSet<>();
        for (Object o : names) {
            Map<String, Object> n = (Map<String, Object>) o;
            String key = (String) n.get("key");
            int cat = Names.catOfKey(key);
            assertTrue("unknown name key: " + key, cat >= 0);
            assertTrue("name key used twice: " + key, seen.add(key));
            Object dua = n.get("dua");
            assertTrue("\"dua\" must be text or {arabic, translation, reference} for " + key,
                    dua instanceof String || dua instanceof Map);
            if (dua instanceof Map) {
                Map<String, Object> dm = (Map<String, Object>) dua;
                assertFalse("du'a without Arabic for " + key, ((String) dm.get("arabic")).trim().isEmpty());
                assertFalse("du'a without its source for " + key, ((String) dm.get("reference")).trim().isEmpty());
            }
            for (String k : new String[]{"explanation", "source", "class_notes", "video"}) {
                assertTrue("\"" + k + "\" missing or not text for " + key, n.get(k) instanceof String);
            }
            assertFalse("every name needs a source (a verse or a hadith): " + key, ((String) n.get("source")).trim().isEmpty());
            assertEquals("entry " + key + " is labelled for a different name", NamesData.TR[cat], n.get("name"));
            // Arabic mode: every name has its source in Arabic; Arabic text carries no Latin letters or edition markup
            assertFalse("no Arabic source for " + key, String.valueOf(n.get("source_ar")).trim().isEmpty());
            for (String k : new String[]{"source_ar", "explanation_ar", "explanation_source_ar", "lead_ar"}) {
                Object v = n.get(k);
                if (v == null) continue;
                assertFalse(k + " of " + key + " has Latin letters or markup: " + v,
                        ((String) v).matches("(?s).*[A-Za-z@#|~].*"));
            }
            // Home's Arabic line: al-Ghazali's opening sentence, his words unchanged, only punctuation added
            if (n.get("explanation_ar") != null) {
                String lead = String.valueOf(n.get("lead_ar"));
                assertTrue("no lead_ar for " + key, lead.endsWith("."));
                String bare = lead.replaceAll("[،؛:.]", "").replaceAll("\\s+", " ").trim();
                String text = ((String) n.get("explanation_ar")).replaceAll("[،؛:.]", "").replaceAll("\\s+", " ").trim();
                assertTrue("lead_ar of " + key + " is not the start of the explanation: " + lead,
                        text.equals(bare) || text.startsWith(bare + " "));
            }
            if (n.get("explanation_ar") != null)
                assertFalse("explanation_ar of " + key + " still has the servant's share",
                        ((String) n.get("explanation_ar")).matches("(?s).*(وأما العبد|ومدخل العبد|وكل عبد|تنبيه$).*"));
            String video = ((String) n.get("video")).trim();
            assertTrue("video for " + key + " must be a full https:// link (YouTube or .mp4): " + video,
                    video.isEmpty() || VideoLink.isWebLink(video));
        }

        Map<String, Object> lists = (Map<String, Object>) root.get("lists_info");
        assertTrue("lists_info needs sections", ((List<Object>) lists.get("sections")).size() > 0);

        Map<String, Object> intro = (Map<String, Object>) root.get("introduction");
        assertTrue("introduction needs sections", ((List<Object>) intro.get("sections")).size() > 0);

        for (String k : new String[]{"introduction_ar", "lists_info_ar"}) {
            Map<String, Object> m = (Map<String, Object>) root.get(k);
            assertTrue(k + " needs sections", m != null && ((List<Object>) m.get("sections")).size() > 0);
        }
        for (Object o : (List<Object>) root.get("groups")) {
            Map<String, Object> g = (Map<String, Object>) o;
            assertTrue("group without title", g.get("title") instanceof String);
            assertTrue("group without an Arabic title: " + g.get("title"), g.get("title_ar") instanceof String);
            Object dua = g.get("dua");
            if (dua != null) {
                Map<String, Object> d = (Map<String, Object>) dua;
                assertTrue("du'a in group \"" + g.get("title") + "\" needs Arabic and a reference",
                        d.get("arabic") instanceof String && d.get("reference") instanceof String
                                && !((String) d.get("reference")).trim().isEmpty());
            }
            for (Object n : (List<Object>) g.get("names")) {
                assertTrue("group \"" + g.get("title") + "\" has an unknown name key " + n, Names.catOfKey((String) n) >= 0);
            }
        }
    }

    /** Minimal JSON reader for the test (org.json is not available in plain unit tests). */
    static final class Json {
        private final String s;
        private int i;

        Json(String s) { this.s = s; }

        Object parse() {
            Object v = value();
            ws();
            if (i != s.length()) throw err("extra text after the end");
            return v;
        }

        private RuntimeException err(String m) {
            int line = 1;
            for (int k = 0; k < Math.min(i, s.length()); k++) if (s.charAt(k) == '\n') line++;
            return new IllegalArgumentException("content.json line " + line + ": " + m);
        }

        private void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }

        private Object value() {
            ws();
            if (i >= s.length()) throw err("unexpected end");
            char c = s.charAt(i);
            if (c == '{') return object();
            if (c == '[') return array();
            if (c == '"') return string();
            if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
            if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
            if (s.startsWith("null", i)) { i += 4; return null; }
            int st = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
            if (st == i) throw err("unexpected character '" + c + "' (missing quote or comma?)");
            return Double.parseDouble(s.substring(st, i));
        }

        private Map<String, Object> object() {
            Map<String, Object> m = new LinkedHashMap<>();
            i++;
            ws();
            if (s.charAt(i) == '}') { i++; return m; }
            while (true) {
                ws();
                if (s.charAt(i) != '"') throw err("expected a \"name\"");
                String k = string();
                ws();
                if (s.charAt(i++) != ':') throw err("expected ':'");
                m.put(k, value());
                ws();
                char c = s.charAt(i++);
                if (c == '}') return m;
                if (c != ',') throw err("expected ',' or '}'");
            }
        }

        private List<Object> array() {
            List<Object> a = new ArrayList<>();
            i++;
            ws();
            if (s.charAt(i) == ']') { i++; return a; }
            while (true) {
                a.add(value());
                ws();
                char c = s.charAt(i++);
                if (c == ']') return a;
                if (c != ',') throw err("expected ',' or ']'");
            }
        }

        private String string() {
            StringBuilder b = new StringBuilder();
            i++;
            while (true) {
                if (i >= s.length()) throw err("text not closed with \"");
                char c = s.charAt(i++);
                if (c == '"') return b.toString();
                if (c == '\n') throw err("line break inside text; use \\n instead");
                if (c == '\\') {
                    char e = s.charAt(i++);
                    switch (e) {
                        case 'n': b.append('\n'); break;
                        case 't': b.append('\t'); break;
                        case 'u': b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; break;
                        default: b.append(e);
                    }
                } else {
                    b.append(c);
                }
            }
        }
    }
}
