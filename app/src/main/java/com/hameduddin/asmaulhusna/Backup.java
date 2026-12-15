package com.hameduddin.asmaulhusna;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Export and import of everything the user has made: notes, progress and settings, as one small JSON file
 * the user keeps where they like (Drive, WhatsApp, a computer). Nothing leaves the phone unless they choose.
 */
final class Backup {
    private Backup() {}

    static final String MIME = "application/json";
    private static final String APP = "asma-ul-husna";

    static String fileName() {
        return "asma-ul-husna-backup-" + java.time.LocalDate.now() + ".json";
    }

    /** Writes the backup to a file the user picked. */
    static void write(Context c, Uri to) throws Exception {
        SharedPreferences sp = c.getSharedPreferences("asma_prefs", Context.MODE_PRIVATE);
        JSONObject values = new JSONObject();
        for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            Object v = e.getValue();
            JSONObject o = new JSONObject();
            if (v instanceof String) o.put("t", "s").put("v", v);
            else if (v instanceof Integer) o.put("t", "i").put("v", v);
            else if (v instanceof Long) o.put("t", "l").put("v", v);
            else if (v instanceof Float) o.put("t", "f").put("v", ((Float) v).doubleValue());
            else if (v instanceof Boolean) o.put("t", "b").put("v", v);
            else if (v instanceof Set) {
                JSONArray a = new JSONArray();
                for (Object x : (Set<?>) v) a.put(String.valueOf(x));
                o.put("t", "set").put("v", a);
            } else continue;
            values.put(e.getKey(), o);
        }
        JSONObject root = new JSONObject().put("app", APP).put("format", 1)
                .put("saved", java.time.LocalDateTime.now().toString()).put("values", values);
        try (OutputStream out = c.getContentResolver().openOutputStream(to, "wt")) {
            if (out == null) throw new java.io.IOException("cannot write");
            out.write(root.toString(1).getBytes(StandardCharsets.UTF_8));
        }
    }

    /** Reads a backup and replaces the app's data with it. Throws if the file is not one of this app's backups. */
    static void read(Context c, Uri from) throws Exception {
        String text;
        try (InputStream in = c.getContentResolver().openInputStream(from)) {
            if (in == null) throw new java.io.IOException("cannot read");
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                b.write(buf, 0, n);
                if (b.size() > 5_000_000) throw new java.io.IOException("too large");
            }
            text = b.toString("UTF-8");
        }
        JSONObject root = new JSONObject(text);
        if (!APP.equals(root.optString("app"))) throw new IllegalArgumentException("not a backup of this app");
        JSONObject values = root.getJSONObject("values");
        SharedPreferences.Editor e = c.getSharedPreferences("asma_prefs", Context.MODE_PRIVATE).edit().clear();
        for (java.util.Iterator<String> it = values.keys(); it.hasNext(); ) {
            String k = it.next();
            JSONObject o = values.getJSONObject(k);
            switch (o.optString("t")) {
                case "s": e.putString(k, o.getString("v")); break;
                case "i": e.putInt(k, o.getInt("v")); break;
                case "l": e.putLong(k, o.getLong("v")); break;
                case "f": e.putFloat(k, (float) o.getDouble("v")); break;
                case "b": e.putBoolean(k, o.getBoolean("v")); break;
                case "set": {
                    JSONArray a = o.getJSONArray("v");
                    Set<String> s = new HashSet<>();
                    for (int i = 0; i < a.length(); i++) s.add(a.getString(i));
                    e.putStringSet(k, s);
                    break;
                }
                default: break;
            }
        }
        e.commit();
    }
}
