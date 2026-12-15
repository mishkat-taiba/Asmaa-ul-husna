package com.hameduddin.asmaulhusna;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Detailed content for each name (explanation, where it is from, du'a, class notes).
 *
 * The content lives in app/src/main/assets/content.json. If R.string.content_url is set, the app
 * also downloads the latest copy of that file, so class notes can be updated without publishing
 * a new version of the app. Whichever copy has the higher "version" number is used.
 */
public final class Content {
    public static final String EXPLANATION = "explanation";
    public static final String SOURCE = "source";
    public static final String DUA = "dua";
    public static final String CLASS_NOTES = "class_notes";
    /** Link to a video explanation: a YouTube link, or a direct .mp4 file. */
    public static final String VIDEO = "video";
    /** Arabic only: the first sentence of al-Ghazali's explanation, with editorial punctuation (lead_ar). */
    public static final String LEAD = "lead";

    private static final String CACHE = "content.json";
    private static JSONObject[] byIndex;
    private static JSONObject root;
    private static JSONArray groups;
    private static boolean fetching;

    private Content() {}

    /** A field for the name at a position in the active list. */
    public static synchronized String get(Context c, int pos, String key) {
        load(c);
        JSONObject o = byIndex[Names.cat(pos)];
        if (o == null) return "";
        // In Arabic, written text comes from the Arabic fields only (explanation_ar, source_ar, ...).
        if (L.ar && !key.equals(VIDEO) && !key.equals(DUA)) return o.optString(key + "_ar", "").trim();
        return o.optString(key, "").trim();
    }

    /** A field that holds an object, such as a du'a {arabic, translation, note, reference}; null if none. */
    public static synchronized JSONObject getObject(Context c, int pos, String key) {
        load(c);
        JSONObject o = byIndex[Names.cat(pos)];
        return o == null ? null : o.optJSONObject(key);
    }

    private static void load(Context c) {
        if (byIndex != null) return;
        JSONObject bundled = parse(readAsset(c));
        JSONObject cached = parse(readCache(c));
        JSONObject use = bundled;
        if (cached != null && (use == null || cached.optInt("version") > use.optInt("version"))) use = cached;
        byIndex = new JSONObject[NamesData.KEY.length];
        root = null;
        groups = null;
        if (use == null) return;
        root = use;
        groups = use.optJSONArray("groups");
        JSONArray arr = use.optJSONArray("names");
        if (arr == null) return;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            int cat = Names.catOfKey(o.optString("key", ""));
            if (cat < 0) {
                // Older files numbered the names 0..99 in the order of version 1.4 (the start of the combined list).
                int n = o.optInt("n", -1);
                int[] old = NamesData.LIST[NamesData.LIST.length - 1];
                if (n >= 0 && n < 100) cat = old[n];
            }
            if (cat >= 0) byIndex[cat] = o;
        }
    }

    /** Names by need: array of {title, note, names: [name keys]}. May be null. */
    public static synchronized JSONArray groups(Context c) {
        load(c);
        return groups;
    }

    /** "About the lists": a title, a note and sections (heading, text, reference). May be null. */
    public static synchronized JSONObject listsInfo(Context c) {
        load(c);
        if (root == null) return null;
        JSONObject a = L.ar ? root.optJSONObject("lists_info_ar") : null;
        return a != null ? a : L.ar ? null : root.optJSONObject("lists_info");
    }

    /** The introduction page: a title and a list of sections (heading, arabic, text, reference). */
    public static synchronized JSONObject intro(Context c) {
        load(c);
        if (root == null) return null;
        JSONObject a = L.ar ? root.optJSONObject("introduction_ar") : null;
        return a != null ? a : L.ar ? null : root.optJSONObject("introduction");
    }

    /** Downloads newer content in the background, then runs onUpdated on the main thread. */
    public static void refreshFromWeb(Context ctx, Runnable onUpdated) {
        Context c = ctx.getApplicationContext();
        String url = c.getString(R.string.content_url).trim();
        synchronized (Content.class) {
            if (url.isEmpty() || fetching) return;
            fetching = true;
        }
        new Thread(() -> {
            boolean changed = false;
            try {
                HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
                con.setConnectTimeout(8000);
                con.setReadTimeout(8000);
                con.setUseCaches(false);
                if (con.getResponseCode() == 200) {
                    String body = readAll(con.getInputStream());
                    JSONObject fresh = parse(body);
                    synchronized (Content.class) {
                        JSONObject current = parse(readCache(c));
                        JSONObject bundled = parse(readAsset(c));
                        int best = Math.max(current == null ? 0 : current.optInt("version"),
                                bundled == null ? 0 : bundled.optInt("version"));
                        if (fresh != null && fresh.optJSONArray("names") != null && fresh.optInt("version") > best) {
                            try (FileOutputStream out = new FileOutputStream(new File(c.getFilesDir(), CACHE))) {
                                out.write(body.getBytes(StandardCharsets.UTF_8));
                            }
                            byIndex = null;
                            changed = true;
                        }
                    }
                }
                con.disconnect();
            } catch (Exception ignored) {
                // Offline or file not reachable: keep using what we have.
            } finally {
                synchronized (Content.class) { fetching = false; }
            }
            if (changed && onUpdated != null) new Handler(Looper.getMainLooper()).post(onUpdated);
        }).start();
    }

    private static JSONObject parse(String s) {
        if (s == null) return null;
        try { return new JSONObject(s); } catch (Exception e) { return null; }
    }

    private static String readAsset(Context c) {
        try (InputStream in = c.getAssets().open(CACHE)) { return readAll(in); } catch (Exception e) { return null; }
    }

    private static String readCache(Context c) {
        File f = new File(c.getFilesDir(), CACHE);
        if (!f.exists()) return null;
        try (InputStream in = new FileInputStream(f)) { return readAll(in); } catch (Exception e) { return null; }
    }

    private static String readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int r;
        while ((r = in.read(buf)) != -1) bos.write(buf, 0, r);
        return bos.toString(StandardCharsets.UTF_8.name());
    }
}
