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

    /** Builds the player for a link, or returns null if the link is empty or not usable. */
    View create(String url) {
        release();
        if (url == null || url.trim().isEmpty() || !VideoLink.isWebLink(url)) return null;
        url = url.trim();
        LinearLayout box = ui.column();
        int width = a.getResources().getDisplayMetrics().widthPixels - ui.dp(68);
        int height = Math.max(ui.dp(160), width * 9 / 16);

        String id = VideoLink.youtubeId(url);
        if (id != null) {
            web = new WebView(a);
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setMediaPlaybackRequiresUserGesture(true);
            web.setBackgroundColor(Color.BLACK);
            web.setWebChromeClient(new WebChromeClient() {
                @Override public void onShowCustomView(View view, CustomViewCallback cb) {
                    enterFullscreen(view, cb);
                }
                @Override public void onHideCustomView() {
                    exitFullscreen();
                }
            });
            String html = "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'>"
                    + "<style>html,body{margin:0;height:100%;background:#000}iframe{border:0;width:100%;height:100%}</style></head><body>"
                    + "<iframe src='https://www.youtube-nocookie.com/embed/" + id + "?playsinline=1&rel=0&modestbranding=1'"
                    + " referrerpolicy='strict-origin-when-cross-origin'"
                    + " allow='accelerometer; autoplay; encrypted-media; gyroscope; picture-in-picture; fullscreen'"
                    + " allowfullscreen></iframe></body></html>";
            // A real https origin is needed: YouTube refuses to play embeds that send no referrer (error 153).
            web.loadDataWithBaseURL("https://" + a.getPackageName() + "/", html, "text/html", "utf-8", null);
            box.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
            box.addView(openButton("Open in YouTube", "https://www.youtube.com/watch?v=" + id));
        } else if (VideoLink.isVideoFile(url)) {
            FrameLayout frame = new FrameLayout(a);
            frame.setBackgroundColor(Color.BLACK);
            video = new VideoView(a);
            MediaController mc = new MediaController(a);
            mc.setAnchorView(video);
            video.setMediaController(mc);
            video.setVideoURI(Uri.parse(url));
            video.setOnPreparedListener(mp -> video.seekTo(1)); // show the first frame
            video.setOnErrorListener((mp, what, extra) -> {
                Toast.makeText(a, "This video could not be played.", Toast.LENGTH_SHORT).show();
                return true;
            });
            FrameLayout.LayoutParams vlp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            vlp.gravity = android.view.Gravity.CENTER;
            frame.addView(video, vlp);
            box.addView(frame, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
        } else {
            box.addView(openButton("▶︎ Watch the video", url));
        }
        return box;
    }

    private View openButton(String label, String url) {
        TextView b = ui.smallButton(label, v -> {
            try {
                a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Exception e) {
                Toast.makeText(a, "No app can open this link.", Toast.LENGTH_SHORT).show();
            }
        });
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
