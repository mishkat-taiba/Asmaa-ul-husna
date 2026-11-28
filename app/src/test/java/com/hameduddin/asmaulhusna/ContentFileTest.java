package com.hameduddin.asmaulhusna;

import static org.junit.Assert.assertEquals;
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
        assertEquals("content.json must have 100 entries (Allah + 99)", 100, names.size());
        Set<Integer> seen = new HashSet<>();
        for (Object o : names) {
            Map<String, Object> n = (Map<String, Object>) o;
            int num = ((Double) n.get("n")).intValue();
            assertTrue("name number out of range: " + num, num >= 0 && num < 100);
            assertTrue("name number used twice: " + num, seen.add(num));
            for (String k : new String[]{"explanation", "source", "dua", "class_notes", "video"}) {
                assertTrue("\"" + k + "\" missing or not text for n=" + num, n.get(k) instanceof String);
            }
            assertEquals("entry n=" + num + " is labelled for a different name", Names.translit(num), n.get("name"));
            String video = ((String) n.get("video")).trim();
            assertTrue("video for n=" + num + " must be a full https:// link (YouTube or .mp4): " + video,
                    video.isEmpty() || VideoLink.isWebLink(video));
        }

        Map<String, Object> intro = (Map<String, Object>) root.get("introduction");
        assertTrue("introduction needs sections", ((List<Object>) intro.get("sections")).size() > 0);

        for (Object o : (List<Object>) root.get("groups")) {
            Map<String, Object> g = (Map<String, Object>) o;
            assertTrue("group without title", g.get("title") instanceof String);
            Object dua = g.get("dua");
            if (dua != null) {
                Map<String, Object> d = (Map<String, Object>) dua;
                assertTrue("du'a in group \"" + g.get("title") + "\" needs Arabic and a reference",
                        d.get("arabic") instanceof String && d.get("reference") instanceof String
                                && !((String) d.get("reference")).trim().isEmpty());
            }
            for (Object n : (List<Object>) g.get("names")) {
                int num = ((Double) n).intValue();
                assertTrue("group \"" + g.get("title") + "\" has invalid name number " + num, num >= 0 && num < 100);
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
