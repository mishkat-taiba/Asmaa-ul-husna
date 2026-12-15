package com.hameduddin.asmaulhusna;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

/**
 * The video explanation on a name's page. YouTube links play embedded (with a button to open
 * them in YouTube if a video refuses to play inside apps). Direct .mp4 links play in the app.
 */
final class VideoEmbed {
    private final Activity a;
    private final Ui ui;
    private WebView web;
    private VideoView video;
    private View fullscreenView;
    private WebChromeClient.CustomViewCallback fullscreenCallback;

    VideoEmbed(Activity a, Ui ui) {
        this.a = a;
        this.ui = ui;
    }

    /**
     * The video box. Without a link it shows a placeholder ("coming soon"). With a YouTube link it
     * shows the video's thumbnail and a play button; tapping plays it embedded. A .mp4 link plays
     * in the app. Any other https link opens in the browser.
     */
    View create(String url) {
        release();
        url = url == null ? "" : url.trim();
        if (url.isEmpty() || !VideoLink.isWebLink(url)) {
            // No video yet: say so plainly, like the other sections, rather than show a play button that does nothing.
            return ui.text("To be added.", 16 * ui.scale, ui.sub, false);
        }
        LinearLayout box = ui.column();
        int width = a.getResources().getDisplayMetrics().widthPixels - ui.dp(68);
        int height = Math.max(ui.dp(160), width * 9 / 16);
        FrameLayout frame = new FrameLayout(a);
        frame.setBackground(ui.pill(0xFF1B1F1D, 0, 14));
        frame.setClipToOutline(true);
        box.addView(frame, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));

        String id = VideoLink.youtubeId(url);
        if (url.isEmpty() || !VideoLink.isWebLink(url)) {
            addPlayOverlay(frame, "Video explanation coming soon");
            frame.setOnClickListener(v -> Toast.makeText(a, L.t("The video for this name has not been added yet."), Toast.LENGTH_SHORT).show());
        } else if (id != null) {
            android.widget.ImageView thumb = new android.widget.ImageView(a);
            thumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            frame.addView(thumb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            loadThumbnail(thumb, "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg");
            addPlayOverlay(frame, null);
            frame.setOnClickListener(v -> playYoutube(frame, id));
            box.addView(openButton("Open in YouTube", "https://www.youtube.com/watch?v=" + id));
        } else if (VideoLink.isVideoFile(url)) {
            final String file = url;
            addPlayOverlay(frame, null);
            frame.setOnClickListener(v -> playFile(frame, file));
        } else {
            final String link = url;
            addPlayOverlay(frame, "Watch the video");
            frame.setOnClickListener(v -> open(link));
        }
        return box;
    }

    private void addPlayOverlay(FrameLayout frame, String caption) {
        frame.setContentDescription(L.t(caption != null ? caption : "Play the video"));
        LinearLayout o = ui.column();
        o.setGravity(android.view.Gravity.CENTER);
        android.widget.ImageView play = new android.widget.ImageView(a);
        play.setImageResource(R.drawable.ic_play);
        play.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        play.setColorFilter(Color.WHITE);
        play.setPadding(ui.dp(16), ui.dp(16), ui.dp(14), ui.dp(16));
        play.setBackground(ui.pill(0x99000000, 0xFFFFFFFF, 32));
        o.addView(play, new LinearLayout.LayoutParams(ui.dp(64), ui.dp(64)));
        if (caption != null) {
            TextView c = ui.centered(caption, 13, 0xFFE0E0E0, false);
            c.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), 0);
            o.addView(c, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = android.view.Gravity.CENTER;
        frame.addView(o, lp);
    }

    private void loadThumbnail(android.widget.ImageView into, String url) {
        new Thread(() -> {
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                android.graphics.Bitmap b;
                try (java.io.InputStream in = c.getInputStream()) { b = android.graphics.BitmapFactory.decodeStream(in); }
                c.disconnect();
                if (b != null) into.post(() -> into.setImageBitmap(b));
            } catch (Exception ignored) {
                // Offline: the dark box with the play button is shown instead.
            }
        }).start();
    }

    private void playYoutube(FrameLayout frame, String id) {
        frame.removeAllViews();
        frame.setOnClickListener(null);
        web = new WebView(a);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false); // the user just tapped play
        web.setBackgroundColor(Color.BLACK);
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onShowCustomView(View view, CustomViewCallback cb) { enterFullscreen(view, cb); }
            @Override public void onHideCustomView() { exitFullscreen(); }
        });
        String html = "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>html,body{margin:0;height:100%;background:#000}iframe{border:0;width:100%;height:100%}</style></head><body>"
                + "<iframe src='https://www.youtube-nocookie.com/embed/" + id + "?playsinline=1&rel=0&autoplay=1'"
                + " referrerpolicy='strict-origin-when-cross-origin'"
                + " allow='accelerometer; autoplay; encrypted-media; gyroscope; picture-in-picture; fullscreen'"
                + " allowfullscreen></iframe></body></html>";
        // A real https origin is needed: YouTube refuses to play embeds that send no referrer (error 153).
        web.loadDataWithBaseURL("https://" + a.getPackageName() + "/", html, "text/html", "utf-8", null);
        frame.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void playFile(FrameLayout frame, String url) {
        frame.removeAllViews();
        frame.setOnClickListener(null);
        video = new VideoView(a);
        MediaController mc = new MediaController(a);
        mc.setAnchorView(video);
        video.setMediaController(mc);
        video.setVideoURI(Uri.parse(url));
        video.setOnPreparedListener(mp -> video.start());
        video.setOnErrorListener((mp, what, extra) -> {
            Toast.makeText(a, L.t("This video could not be played."), Toast.LENGTH_SHORT).show();
            return true;
        });
        FrameLayout.LayoutParams vlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        vlp.gravity = android.view.Gravity.CENTER;
        frame.addView(video, vlp);
    }

    private void open(String url) {
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(a, L.t("No app can open this link."), Toast.LENGTH_SHORT).show();
        }
    }

    private View openButton(String label, String url) {
        TextView b = ui.smallButton(label, v -> open(url));
        b.setLayoutParams(ui.margins(ViewGroup.LayoutParams.MATCH_PARENT, 0, 6));
        return b;
    }

    boolean isFullscreen() {
        return fullscreenView != null;
    }

    private void enterFullscreen(View view, WebChromeClient.CustomViewCallback cb) {
        if (fullscreenView != null) { cb.onCustomViewHidden(); return; }
        fullscreenView = view;
        fullscreenCallback = cb;
        ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        view.setBackgroundColor(Color.BLACK);
        decor.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    void exitFullscreen() {
        if (fullscreenView == null) return;
        ((ViewGroup) a.getWindow().getDecorView()).removeView(fullscreenView);
        fullscreenView = null;
        if (fullscreenCallback != null) fullscreenCallback.onCustomViewHidden();
        fullscreenCallback = null;
    }

    void pause() {
        if (web != null) web.onPause();
        if (video != null && video.isPlaying()) video.pause();
    }

    void resume() {
        if (web != null) web.onResume();
    }

    /** Stops and frees the current player (call when changing name or leaving the page). */
    void release() {
        exitFullscreen();
        if (web != null) {
            web.loadUrl("about:blank");
            ViewGroup parent = (ViewGroup) web.getParent();
            if (parent != null) parent.removeView(web);
            web.destroy();
            web = null;
        }
        if (video != null) {
            video.stopPlayback();
            video = null;
        }
    }
}
