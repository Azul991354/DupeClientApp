package com.dupeclient;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

public class Loading extends Service {

    private WindowManager windowManager;
    private WindowManager.LayoutParams params;
    private FrameLayout overlayView;

    private WebView webView1;
    private WebView webView2;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private static final long CYCLE_DURATION = 2180L;
    private static final long HANG_DURATION = 2500L;

    private long startTime;
    private boolean finishing = false;
    private boolean hangStarted = false;

    private int activeWebView = 0;

    private boolean page1Loaded = false;
    private boolean page2Loaded = false;

    private Runnable swapRunnable;
    private Runnable finishRunnable;
    private Runnable hangRunnable;

    private final String LOADING_HTML =
        "file:///android_asset/loading.html";

    private final String LOADING_HANG_HTML =
        "file:///android_asset/loadinghang.html";


    @Override
    public void onCreate() {
        super.onCreate();

        createNotification();
    }


    private void createNotification() {

        String channelId = "loading_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                channelId,
                "Loading Service",
                NotificationManager.IMPORTANCE_LOW
            );

            NotificationManager manager =
                (NotificationManager) getSystemService(
                    NOTIFICATION_SERVICE
                );

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        Notification notification;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            notification = new Notification.Builder(this, channelId)
                .setContentTitle("DupeClient")
                .setContentText("Loading...")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setOngoing(true)
                .build();

        } else {

            notification = new Notification.Builder(this)
                .setContentTitle("DupeClient")
                .setContentText("Loading...")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setOngoing(true)
                .build();
        }

        startForeground(1, notification);
    }


    @Override
    public int onStartCommand(
        Intent intent,
        int flags,
        int startId
    ) {

        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        String action = intent.getAction();

        if ("com.dupeclient.LOADING_SHOW".equals(action)) {

            showLoading();

        } else if ("com.dupeclient.LOADING_FINISH".equals(action)) {

            finishLoading();

        }

        return START_NOT_STICKY;
    }


    // --------------------------------------------------
    // MOSTRAR LOADING
    // --------------------------------------------------

    private void showLoading() {

        if (Build.VERSION.SDK_INT >= 23 &&
            !Settings.canDrawOverlays(this)) {

            stopSelf();
            return;
        }

        finishing = false;
        hangStarted = false;

        handler.removeCallbacksAndMessages(null);

        if (overlayView != null) {

            startTime = SystemClock.uptimeMillis();

            activeWebView = 0;

            webView1.setVisibility(View.VISIBLE);
            webView2.setVisibility(View.INVISIBLE);

            restartAnimation(webView1);

            scheduleSwapping();

            return;
        }

        createOverlay();
    }


    // --------------------------------------------------
    // CREAR OVERLAY
    // --------------------------------------------------

    private void createOverlay() {

        windowManager = (WindowManager)
            getSystemService(WINDOW_SERVICE);

        if (windowManager == null) {
            stopSelf();
            return;
        }

        overlayView = new FrameLayout(this);

        overlayView.setBackgroundColor(Color.TRANSPARENT);

        webView1 = createWebView(0);
        webView2 = createWebView(1);

        overlayView.addView(
            webView1,
            new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        );

        overlayView.addView(
            webView2,
            new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        );

        webView1.setVisibility(View.VISIBLE);
        webView2.setVisibility(View.INVISIBLE);

        params = new WindowManager.LayoutParams();

        params.width = WindowManager.LayoutParams.MATCH_PARENT;
        params.height = WindowManager.LayoutParams.MATCH_PARENT;

        params.gravity = Gravity.CENTER;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            params.type =
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;

        } else {

            params.type =
                WindowManager.LayoutParams.TYPE_PHONE;
        }

        params.flags =
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE |
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;

        params.format = PixelFormat.TRANSLUCENT;

        try {

            windowManager.addView(overlayView, params);

            startTime = SystemClock.uptimeMillis();

        } catch (Exception e) {

            e.printStackTrace();

            overlayView = null;
            webView1 = null;
            webView2 = null;

            stopSelf();
            return;
        }

        webView1.loadUrl(LOADING_HTML);
        webView2.loadUrl(LOADING_HTML);
    }


    // --------------------------------------------------
    // CREAR WEBVIEW
    // --------------------------------------------------

    private WebView createWebView(final int index) {

        WebView webView = new WebView(this);

        webView.setBackgroundColor(Color.TRANSPARENT);

        webView.setLayerType(
            View.LAYER_TYPE_HARDWARE,
            null
        );

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(true);

        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        webView.setWebViewClient(
            new WebViewClient() {

                @Override
                public void onPageFinished(
                    WebView view,
                    String url
                ) {

                    super.onPageFinished(view, url);

                    if (url == null) return;

                    if (url.startsWith(LOADING_HANG_HTML)) {

                        if (hangStarted && hangRunnable == null) {

                            hangRunnable = new Runnable() {
                                @Override
                                public void run() {
                                    stopSelf();
                                }
                            };

                            handler.postDelayed(
                                hangRunnable,
                                HANG_DURATION
                            );
                        }

                        return;
                    }

                    if (index == 0) {
                        page1Loaded = true;
                    } else {
                        page2Loaded = true;
                    }

                    if (page1Loaded && page2Loaded) {

                        if (!finishing && !hangStarted) {
                            scheduleSwapping();
                        }
                    }
                }
            }
        );

        return webView;
    }


    // --------------------------------------------------
    // REINICIAR ANIMACION HTML
    // --------------------------------------------------

    private void restartAnimation(WebView webView) {

        if (webView == null) return;

        webView.evaluateJavascript(
            "(function() {" +
                "document.getAnimations().forEach(function(a) {" +
                    "a.cancel();" +
                    "a.play();" +
                "});" +
            "})();",
            null
        );
    }


    // --------------------------------------------------
    // ALTERNAR LOS DOS WEBVIEWS
    // --------------------------------------------------

    private void scheduleSwapping() {

        if (finishing || hangStarted) return;

        if (!page1Loaded || !page2Loaded) return;

        if (swapRunnable != null) {
            handler.removeCallbacks(swapRunnable);
        }

        swapRunnable = new Runnable() {

            @Override
            public void run() {

                if (finishing || hangStarted) return;

                activeWebView = activeWebView == 0 ? 1 : 0;

                if (activeWebView == 0) {

                    webView1.setVisibility(View.VISIBLE);
                    webView2.setVisibility(View.INVISIBLE);

                    restartAnimation(webView1);

                } else {

                    webView1.setVisibility(View.INVISIBLE);
                    webView2.setVisibility(View.VISIBLE);

                    restartAnimation(webView2);
                }

                handler.postDelayed(
                    this,
                    CYCLE_DURATION
                );
            }
        };

        handler.postDelayed(
            swapRunnable,
            CYCLE_DURATION
        );
    }


    // --------------------------------------------------
    // TERMINAR LOADING
    // --------------------------------------------------

    private void finishLoading() {

        if (overlayView == null) {
            stopSelf();
            return;
        }

        if (finishing || hangStarted) return;

        finishing = true;

        if (swapRunnable != null) {
            handler.removeCallbacks(swapRunnable);
        }

        long elapsed =
            SystemClock.uptimeMillis() - startTime;

        long position =
            elapsed % CYCLE_DURATION;

        long remaining =
            CYCLE_DURATION - position;

        long totalDelay =
            remaining + CYCLE_DURATION;

        finishRunnable = new Runnable() {

            @Override
            public void run() {

                showHangAnimation();
            }
        };

        handler.postDelayed(
            finishRunnable,
            totalDelay
        );
    }


    // --------------------------------------------------
    // ANIMACION FINAL
    // --------------------------------------------------

    private void showHangAnimation() {

        if (overlayView == null || hangStarted) {
            return;
        }

        hangStarted = true;

        finishing = true;

        if (swapRunnable != null) {
            handler.removeCallbacks(swapRunnable);
        }

        if (finishRunnable != null) {
            handler.removeCallbacks(finishRunnable);
        }

        webView2.setVisibility(View.INVISIBLE);
        webView1.setVisibility(View.VISIBLE);

        if (hangRunnable != null) {
            handler.removeCallbacks(hangRunnable);
            hangRunnable = null;
        }

        webView1.loadUrl(LOADING_HANG_HTML);
    }


    // --------------------------------------------------
    // DESTRUIR SERVICIO
    // --------------------------------------------------

    @Override
    public void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        if (webView1 != null) {

            webView1.stopLoading();
            webView1.destroy();

            webView1 = null;
        }

        if (webView2 != null) {

            webView2.stopLoading();
            webView2.destroy();

            webView2 = null;
        }

        if (overlayView != null && windowManager != null) {

            try {
                windowManager.removeView(overlayView);

            } catch (Exception e) {
                e.printStackTrace();
            }

            overlayView = null;
        }

        super.onDestroy();
    }


    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}