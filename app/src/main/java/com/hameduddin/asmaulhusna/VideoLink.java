package com.hameduddin.asmaulhusna;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Works out what kind of video link a teacher pasted. Pure Java so it can be unit tested. */
public final class VideoLink {
    private VideoLink() {}

    private static final Pattern YT = Pattern.compile(
            "(?:youtube(?:-nocookie)?\\.com/(?:watch\\?(?:.*&)?v=|embed/|shorts/|live/|v/)|youtu\\.be/)([A-Za-z0-9_-]{11})");

    /** The 11-character YouTube video id, or null if this is not a YouTube link. */
    public static String youtubeId(String url) {
        if (url == null) return null;
        Matcher m = YT.matcher(url.trim());
        return m.find() ? m.group(1) : null;
    }

    /** A direct video file the phone can play itself (for example on a website or Google Cloud). */
    public static boolean isVideoFile(String url) {
        if (url == null) return false;
        String u = url.trim().toLowerCase(java.util.Locale.ROOT);
        int q = u.indexOf('?');
        if (q >= 0) u = u.substring(0, q);
        return u.startsWith("https://") && (u.endsWith(".mp4") || u.endsWith(".webm") || u.endsWith(".m4v"));
    }

    public static boolean isWebLink(String url) {
        return url != null && url.trim().startsWith("https://");
    }
}
