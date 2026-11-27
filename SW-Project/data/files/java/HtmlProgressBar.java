package com.dupeclient;

import android.app.Activity;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.os.Handler;
import android.os.Looper;

public class HtmlProgressBar {

    private static final String LOADING =
        "file:///android_asset/loading.html";

    private static final String HANG =
        "file:///android_asset/loadinghang.html";

    private static final long LOADING_DURATION = 2180L;
    private static final long HANG_DURATION = 2500L;

    private final Activity activity;
    private final ProgressBar original;

    private FrameLayout container;
    private final WebView[] players = new WebView[2];

    private final boolean[] ready = new boolean[2];
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int current = 0;

    private boolean started = false;
    private boolean finishing = false;
    private boolean destroyed = false;
    private boolean hangPlaying = false;

    private Runnable cycleRunnable;

    private HtmlProgressBar(Activity activity, ProgressBar original) {
        this.activity = activity;
        this.original = original;
        setup();
    }

    public static HtmlProgressBar attach(
        Activity activity,
        int id
    ) {
        View view = activity.findViewById(id);

        if (!(view instanceof ProgressBar)) {
            return null;
        }

        return attach(activity, (ProgressBar) view);
    }

    public static HtmlProgressBar attach(
        Activity activity,
        ProgressBar progressBar
    ) {
        if (activity == null || progressBar == null) {
            return null;
        }

        if (progressBar.getParent() == null) {
            return null;
        }

        return new HtmlProgressBar(activity, progressBar);
    }

    private void setup() {
        if (destroyed || activity.isFinishing()) {
            return;
        }

        if (!(original.getParent() instanceof ViewGroup)) {
            return;
        }

        ViewGroup parent = (ViewGroup) original.getParent();

        int index = parent.indexOfChild(original);

        ViewGroup.LayoutParams oldParams =
            original.getLayoutParams();

        container = new FrameLayout(activity);
        container.setBackgroundColor(Color.TRANSPARENT);

        parent.removeView(original);
        parent.addView(container, index, oldParams);

        original.setVisibility(View.GONE);

        for (int i = 0; i < 2; i++) {
            createPlayer(i);
        }

        players[0].loadUrl(LOADING);
        players[1].loadUrl(LOADING);
    }

    private void createPlayer(final int index) {
        WebView web = new WebView(activity);

        // FONDO ROJO TEMPORAL PARA DIAGNÓSTICO
        web.setBackgroundColor(Color.TRANSPARENT);

        // El primer WebView será visible desde el principio.
        web.setVisibility(
            index == 0 ? View.VISIBLE : View.INVISIBLE
        );

        WebSettings settings = web.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);

        web.setWebViewClient(new WebViewClient() {

            @Override
            public void onPageFinished(
                WebView view,
                String url
            ) {
                if (destroyed || hangPlaying) {
                    return;
                }

                if (url.startsWith(LOADING)) {
                    ready[index] = true;

                    pauseAndReset(index);

                    if (index == 0 && !started) {
                        start();
                    }
                }
            }
        });

        players[index] = web;

        FrameLayout.LayoutParams params =
            new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            );

        container.addView(web, params);
    }

    private void pauseAndReset(final int index) {
        if (destroyed || players[index] == null) {
            return;
        }

        players[index].evaluateJavascript(
            "(function() {" +
            "document.getAnimations().forEach(function(a) {" +
            "try { a.pause(); a.currentTime = 0; } catch(e) {}" +
            "});" +
            "})();",
            null
        );
    }

    private void playAnimations(final int index) {
        if (destroyed || players[index] == null) {
            return;
        }

        players[index].evaluateJavascript(
            "(function() {" +
            "document.getAnimations().forEach(function(a) {" +
            "try { a.currentTime = 0; a.play(); } catch(e) {}" +
            "});" +
            "})();",
            null
        );
    }

    public void start() {
        if (destroyed || started || !ready[0]) {
            return;
        }

        started = true;
        current = 0;

        players[0].setVisibility(View.VISIBLE);
        players[1].setVisibility(View.INVISIBLE);

        playAnimations(0);

        scheduleCycle();
    }

    private void scheduleCycle() {
        if (destroyed || finishing || hangPlaying) {
            return;
        }

        if (cycleRunnable != null) {
            handler.removeCallbacks(cycleRunnable);
        }

        cycleRunnable = new Runnable() {
            @Override
            public void run() {
                nextCycle();
            }
        };

        handler.postDelayed(
            cycleRunnable,
            LOADING_DURATION
        );
    }

    private void nextCycle() {
        if (destroyed || hangPlaying) {
            return;
        }

        if (finishing) {
            playHang();
            return;
        }

        int next = 1 - current;

        if (!ready[next]) {
            handler.postDelayed(
                new Runnable() {
                    @Override
                    public void run() {
                        nextCycle();
                    }
                },
                100
            );
            return;
        }

        players[current].setVisibility(View.INVISIBLE);

        current = next;

        players[current].setVisibility(View.VISIBLE);

        playAnimations(current);

        final int previous = 1 - current;

        handler.postDelayed(
            new Runnable() {
                @Override
                public void run() {
                    if (!destroyed && !finishing) {
                        pauseAndReset(previous);
                    }
                }
            },
            50
        );

        scheduleCycle();
    }

    public void finish() {
        if (destroyed || finishing) {
            return;
        }

        finishing = true;
    }

    private void playHang() {
        if (destroyed || hangPlaying) {
            return;
        }

        hangPlaying = true;

        if (cycleRunnable != null) {
            handler.removeCallbacks(cycleRunnable);
        }

        WebView web = players[current];

        players[1 - current].setVisibility(View.INVISIBLE);

        web.setVisibility(View.VISIBLE);

        web.loadUrl(HANG);

        handler.postDelayed(
            new Runnable() {
                @Override
                public void run() {
                    destroy();
                }
            },
            HANG_DURATION
        );
    }

    public void cancel() {
        destroy();
    }

    public void destroy() {
        if (destroyed) {
            return;
        }

        destroyed = true;

        handler.removeCallbacksAndMessages(null);

        for (int i = 0; i < players.length; i++) {
            WebView web = players[i];

            if (web != null) {
                web.stopLoading();

                if (container != null &&
                    web.getParent() == container) {
                    container.removeView(web);
                }

                web.destroy();
                players[i] = null;
            }
        }

        if (container != null) {
            ViewGroup parent =
                (ViewGroup) container.getParent();

            if (parent != null) {
                int index = parent.indexOfChild(container);

                ViewGroup.LayoutParams params =
                    container.getLayoutParams();

                parent.removeView(container);

                original.setVisibility(View.VISIBLE);

                parent.addView(original, index, params);
            }
        }
    }
}
