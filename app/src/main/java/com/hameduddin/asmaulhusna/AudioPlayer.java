package com.hameduddin.asmaulhusna;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.PowerManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Plays the recitation files in app/src/main/assets/audio/ (000.mp3 = Allah, 001.mp3 ... 099.mp3).
 * A queue of names is played in order, then repeated a set number of times or looped.
 */
public final class AudioPlayer {

    /** Repeat choices shown in the app. 0 means loop until stopped. */
    public static final int[] REPEATS = {1, 3, 5, 7, 11, 33, 0};

    public static String repeatLabel(int r) {
        return r == 0 ? "Loop" : r == 1 ? "Once" : r + "×";
    }

    public interface Listener {
        void onPlaybackChanged(boolean playing, int nameIndex);
    }

    private static AudioPlayer instance;

    public static synchronized AudioPlayer get(Context c) {
        if (instance == null) instance = new AudioPlayer(c.getApplicationContext());
        return instance;
    }

    private final Context app;
    private MediaPlayer mp;
    private int[] queue = new int[0];
    private int pos;
    private int passesLeft; // -1 = loop
    private Listener listener;

    private AudioPlayer(Context app) {
        this.app = app;
    }

    public static String path(int idx) {
        return String.format(java.util.Locale.US, "audio/%03d.mp3", idx);
    }

    public static boolean hasAudio(Context c, int idx) {
        try (AssetFileDescriptor afd = c.getAssets().openFd(path(idx))) {
            return afd != null;
        } catch (Exception e) {
            return false;
        }
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public boolean isPlaying() {
        return mp != null;
    }

    public int currentIndex() {
        return mp != null && pos < queue.length ? queue[pos] : -1;
    }

    /**
     * Plays the given names. repeat = how many times to play the whole list (0 = loop).
     * Returns false if none of the names has a recording yet.
     */
    public boolean play(int[] names, int repeat) {
        stop();
        List<Integer> ok = new ArrayList<>();
        for (int idx : names) if (hasAudio(app, idx)) ok.add(idx);
        if (ok.isEmpty()) return false;
        queue = new int[ok.size()];
        for (int i = 0; i < queue.length; i++) queue[i] = ok.get(i);
        pos = 0;
        passesLeft = repeat <= 0 ? -1 : repeat;
        return startCurrent();
    }

    public void stop() {
        if (mp != null) {
            try { mp.stop(); } catch (Exception ignored) { }
            mp.release();
            mp = null;
        }
        notifyListener();
    }

    private boolean startCurrent() {
        if (mp != null) { mp.release(); mp = null; }
        try (AssetFileDescriptor afd = app.getAssets().openFd(path(queue[pos]))) {
            MediaPlayer p = new MediaPlayer();
            p.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            p.setWakeMode(app, PowerManager.PARTIAL_WAKE_LOCK);
            p.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            p.setOnCompletionListener(m -> advance());
            p.prepare();
            p.start();
            mp = p;
            notifyListener();
            return true;
        } catch (Exception e) {
            stop();
            return false;
        }
    }

    private void advance() {
        pos++;
        if (pos >= queue.length) {
            if (passesLeft != -1) {
                passesLeft--;
                if (passesLeft <= 0) {
                    stop();
                    return;
                }
            }
            pos = 0;
        }
        startCurrent();
    }

    private void notifyListener() {
        if (listener != null) listener.onPlaybackChanged(isPlaying(), currentIndex());
    }
}
