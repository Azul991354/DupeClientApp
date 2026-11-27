package com.dupeclient;

import android.app.Activity;
import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;

import java.io.InputStream;

public class ClickGuiOverlayService extends Service {

    private static final String TAG = "DUPE_OVERLAY";
    private static final String CHANNEL_ID = "dupe_overlay_channel";
    private static final int NOTIFICATION_ID = 1001;

    private WindowManager windowManager;
    private FrameLayout overlayButton;
    private WindowManager.LayoutParams params;

    private float touchX;
    private float touchY;
    private int startX;
    private int startY;
    private boolean moved;

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    public static void start(Activity activity) {

        if (activity == null || activity.isFinishing()) {
            return;
        }

        try {
            if (Build.VERSION.SDK_INT >= 23 &&
                    !Settings.canDrawOverlays(activity)) {

                Intent permissionIntent = new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + activity.getPackageName())
                );

                activity.startActivity(permissionIntent);
                return;
            }

            Intent intent = new Intent(
                    activity,
                    ClickGuiOverlayService.class
            );

            if (Build.VERSION.SDK_INT >= 26) {
                activity.startForegroundService(intent);
            } else {
                activity.startService(intent);
            }

        } catch (Exception e) {
            Log.e(TAG, "Service start failed", e);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();

        Log.d(TAG, "Overlay service created");

        if (Build.VERSION.SDK_INT >= 23 &&
                !Settings.canDrawOverlays(this)) {
            Log.e(TAG, "Overlay permission not granted");
            stopSelf();
            return;
        }

        windowManager = (WindowManager)
                getSystemService(WINDOW_SERVICE);

        try {
            createNotification();
            createOverlayButton();

        } catch (Exception e) {
            Log.e(TAG, "Overlay initialization failed", e);
            stopSelf();
        }
    }

    private void createNotification() {

        if (Build.VERSION.SDK_INT >= 26) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Dupe Client Overlay",
                            NotificationManager.IMPORTANCE_LOW
                    );

            NotificationManager manager =
                    (NotificationManager)
                    getSystemService(NOTIFICATION_SERVICE);

            manager.createNotificationChannel(channel);
        }

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= 26) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }

        builder.setContentTitle("Dupe Client")
                .setContentText("Floating button is active")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setOngoing(true);

        startForeground(
                NOTIFICATION_ID,
                builder.build()
        );
    }

    private void createOverlayButton() {

        overlayButton = new FrameLayout(this);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#090D16"));
        background.setCornerRadius(dp(14));
        background.setStroke(
                dp(1),
                Color.parseColor("#60A5FA")
        );

        overlayButton.setBackground(background);
        overlayButton.setElevation(dp(8));
        overlayButton.setClipToOutline(true);

        ImageView logo = new ImageView(this);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setPadding(dp(6), dp(6), dp(6), dp(6));

        boolean imageLoaded = false;

        int imageId = getResources().getIdentifier(
                "squaredlogo",
                "drawable",
                getPackageName()
        );

        if (imageId != 0) {
            try {
                logo.setImageResource(imageId);
                imageLoaded = true;
            } catch (Exception e) {
                Log.e(TAG, "Drawable loading failed", e);
            }
        }

        if (!imageLoaded) {
            try {
                InputStream input =
                        getAssets().open("squaredlogo.png");

                Bitmap bitmap = BitmapFactory.decodeStream(input);
                input.close();

                if (bitmap != null) {
                    logo.setImageBitmap(bitmap);
                    imageLoaded = true;
                }

            } catch (Exception e) {
                Log.e(TAG, "Assets loading failed", e);
            }
        }

        if (!imageLoaded) {
            Log.e(TAG, "squaredlogo.png not found");
        }

        FrameLayout.LayoutParams imageParams =
                new FrameLayout.LayoutParams(
                        -1,
                        -1,
                        Gravity.CENTER
                );

        overlayButton.addView(logo, imageParams);

        int windowType;

        if (Build.VERSION.SDK_INT >= 26) {
            windowType =
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            windowType =
                    WindowManager.LayoutParams.TYPE_PHONE;
        }

        params = new WindowManager.LayoutParams(
                dp(56),
                dp(56),
                windowType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = dp(15);
        params.y = dp(180);

        setupTouchListener();

        windowManager.addView(overlayButton, params);

        Log.d(TAG, "Floating button created");
    }

    private void setupTouchListener() {

        overlayButton.setOnTouchListener(
                new View.OnTouchListener() {

            @Override
            public boolean onTouch(View view, MotionEvent event) {

                switch (event.getAction()) {

                    case MotionEvent.ACTION_DOWN:

                        touchX = event.getRawX();
                        touchY = event.getRawY();

                        startX = params.x;
                        startY = params.y;

                        moved = false;

                        return true;

                    case MotionEvent.ACTION_MOVE:

                        float deltaX = event.getRawX() - touchX;
                        float deltaY = event.getRawY() - touchY;

                        if (Math.abs(deltaX) > dp(5) ||
                                Math.abs(deltaY) > dp(5)) {
                            moved = true;
                        }

                        if (moved) {

                            params.x = startX + (int) deltaX;
                            params.y = startY + (int) deltaY;

                            try {
                                windowManager.updateViewLayout(
                                        overlayButton,
                                        params
                                );
                            } catch (Exception e) {
                                Log.e(TAG, "Movement failed", e);
                            }
                        }

                        return true;

                    case MotionEvent.ACTION_UP:

                        if (!moved) {
                            openClickGui();
                        }

                        return true;
                }

                return false;
            }
        });
    }

    private void openClickGui() {

        try {
            Intent intent = new Intent(
                    this,
                    ClickGuiPanelService.class
            );

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }

        } catch (Exception e) {
            Log.e(TAG, "ClickGUI launch failed", e);
        }
    }

    @Override
    public int onStartCommand(
            Intent intent,
            int flags,
            int startId
    ) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        if (overlayButton != null && windowManager != null) {
            try {
                windowManager.removeView(overlayButton);
            } catch (Exception e) {
                Log.e(TAG, "Overlay removal failed", e);
            }

            overlayButton = null;
        }

        Log.d(TAG, "Overlay service destroyed");
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
