
package com.dupeclient;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.CompoundButton;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;

public class ClickGuiPanelService extends Service {

    private static final String TAG = "DupeClientPanel";
    private static final String CHANNEL_ID = "dupe_panel_channel";
    private static final int NOTIFICATION_ID = 1002;

    private WindowManager windowManager;
    private View guiView;

    private MaterialCardView mainWindow;
    private MaterialCardView sidebarCard;
    private MaterialCardView contentCard;

    private TextView closeButton;
    private TextView categoryTitle;
    private TextView categoryDescription;
    private TextView emptyMessage;

    private ScrollView moduleScroll;

    private TextView[] categoryButtons;

    private final int BACKGROUND = Color.parseColor("#090D16");
    private final int CARD_BACKGROUND = Color.parseColor("#0F172A");
    private final int MODULE_BACKGROUND = Color.parseColor("#17263D");
    private final int BLUE = Color.parseColor("#1D4ED8");
    private final int LIGHT_BLUE = Color.parseColor("#60A5FA");
    private final int WHITE = Color.parseColor("#FFFFFF");
    private final int SECONDARY = Color.parseColor("#CBD5E1");
    private final int BORDER = Color.parseColor("#263B5B");

    private final String[] categoryTitles = {
        "DUPE MODULES",
        "UTILITY MODULES",
        "PLAYER MODULES",
        "VISUAL MODULES",
        "WORLD MODULES",
        "MISC MODULES"
    };

    private final String[] categoryDescriptions = {
        "Manage your client modules",
        "Utility related settings",
        "Player related settings",
        "Visual customization settings",
        "World related settings",
        "Miscellaneous settings"
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startPanelForeground();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (guiView != null && guiView.getParent() != null) {
            return START_NOT_STICKY;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                Log.e(TAG, "Overlay permission not granted");
                stopSelf();
                return START_NOT_STICKY;
            }
        }

        try {
            showPanel();
        } catch (Exception e) {
            Log.e(TAG, "Unable to display ClickGUI", e);
            stopSelf();
        }

        return START_NOT_STICKY;
    }

    /*
     * NOTIFICATION
     */

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Dupe Client Panel",
                NotificationManager.IMPORTANCE_LOW
            );

            channel.setDescription("Dupe Client overlay panel");

            NotificationManager manager =
                getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private void startPanelForeground() {

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(this);
        }

        Notification notification = builder
            .setContentTitle("Dupe Client")
            .setContentText("ClickGUI is running")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build();

        startForeground(NOTIFICATION_ID, notification);
    }

    /*
     * SHOW PANEL
     */

    private void showPanel() {

        windowManager = (WindowManager)
            getSystemService(WINDOW_SERVICE);

        if (windowManager == null) {
            throw new IllegalStateException("WindowManager unavailable");
        }

        android.view.ContextThemeWrapper themedContext =
            new android.view.ContextThemeWrapper(
                this,
                com.google.android.material.R.style.Theme_MaterialComponents_DayNight_NoActionBar
            );

        LayoutInflater inflater = LayoutInflater.from(themedContext);

        guiView = inflater.inflate(
            R.layout.clickgui,
            null,
            false
        );

        int margin = dp(6);

        guiView.setPadding(
            margin,
            margin,
            margin,
            margin
        );

        /*
         * PANEL SIZE
         */

        android.util.DisplayMetrics metrics =
            new android.util.DisplayMetrics();

        windowManager.getDefaultDisplay().getMetrics(metrics);

        int panelWidth = (int) (metrics.widthPixels * 0.92f);
        int panelHeight = (int) (metrics.heightPixels * 0.88f);

        int windowType;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            windowType =
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            windowType =
                WindowManager.LayoutParams.TYPE_PHONE;
        }

        WindowManager.LayoutParams params =
            new WindowManager.LayoutParams(
                panelWidth,
                panelHeight,
                windowType,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            );

        /*
         * POSITION
         */

        params.gravity = Gravity.CENTER;
        params.x = -dp(18);
        params.y = 0;

        windowManager.addView(guiView, params);

        findViews();

        configureRoundedDesign();
        configureCloseButton();
        configureCategories();
        configureSwitches();

        selectCategory(0);

        Log.d(TAG, "ClickGUI displayed successfully");
    }

    /*
     * FIND VIEWS
     */

    private void findViews() {

        mainWindow = (MaterialCardView)
            guiView.findViewById(R.id.clickgui_window);

        sidebarCard = (MaterialCardView)
            guiView.findViewById(R.id.cardview66);

        contentCard = (MaterialCardView)
            guiView.findViewById(R.id.cardview67);

        closeButton = (TextView)
            guiView.findViewById(R.id.btn_close_gui);

        categoryTitle = (TextView)
            guiView.findViewById(R.id.tv_category_title);

        categoryDescription = (TextView)
            guiView.findViewById(R.id.textview131);

        emptyMessage = (TextView)
            guiView.findViewById(R.id.tv_empty_modules);

        moduleScroll = (ScrollView)
            guiView.findViewById(R.id.vscroll14);

        categoryButtons = new TextView[] {
            (TextView) guiView.findViewById(R.id.btn_cat_dupe),
            (TextView) guiView.findViewById(R.id.btn_cat_network),
            (TextView) guiView.findViewById(R.id.btn_cat_player),
            (TextView) guiView.findViewById(R.id.btn_cat_visual),
            (TextView) guiView.findViewById(R.id.btn_cat_world),
            (TextView) guiView.findViewById(R.id.btn_cat_misc)
        };
    }

    /*
     * ROUNDED DESIGN
     */

    private void configureRoundedDesign() {

        styleCard(mainWindow, 12, BACKGROUND, BORDER);
        styleCard(sidebarCard, 8, CARD_BACKGROUND, BORDER);
        styleCard(contentCard, 8, CARD_BACKGROUND, BORDER);

        styleCard(
            (MaterialCardView) guiView.findViewById(R.id.cardview68),
            7,
            MODULE_BACKGROUND,
            BORDER
        );

        styleCard(
            (MaterialCardView) guiView.findViewById(R.id.cardview69),
            7,
            MODULE_BACKGROUND,
            BORDER
        );

        styleCard(
            (MaterialCardView) guiView.findViewById(R.id.cardview70),
            7,
            MODULE_BACKGROUND,
            BORDER
        );

        if (closeButton != null) {

            closeButton.setBackground(
                createRoundedSelector(
                    Color.parseColor("#251722"),
                    Color.parseColor("#47232D"),
                    8
                )
            );

            closeButton.setTextColor(
                Color.parseColor("#F87171")
            );
        }

        if (categoryButtons != null) {

            for (int i = 0; i < categoryButtons.length; i++) {

                TextView button = categoryButtons[i];

                if (button == null) continue;

                button.setBackground(
                    createRoundedSelector(
                        MODULE_BACKGROUND,
                        Color.parseColor("#263B5B"),
                        6
                    )
                );
            }
        }
    }

    private void styleCard(
        MaterialCardView card,
        int radiusDp,
        int backgroundColor,
        int strokeColor
    ) {

        if (card == null) return;

        card.setRadius(dp(radiusDp));
        card.setCardBackgroundColor(backgroundColor);
        card.setCardElevation(0f);
        card.setStrokeColor(strokeColor);
        card.setStrokeWidth(dp(1));
        card.setUseCompatPadding(false);
        card.setPreventCornerOverlap(true);
        card.setClipToOutline(true);
    }

    /*
     * CLOSE BUTTON
     */

    private void configureCloseButton() {

        if (closeButton == null) return;

        closeButton.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    stopSelf();
                }
            }
        );
    }

    /*
     * CATEGORY BUTTONS
     */

    private void configureCategories() {

        if (categoryButtons == null) return;

        for (int i = 0; i < categoryButtons.length; i++) {

            final int index = i;

            TextView button = categoryButtons[i];

            if (button == null) continue;

            button.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        selectCategory(index);
                    }
                }
            );
        }
    }

    private void selectCategory(int index) {

        if (index < 0 || index >= categoryTitles.length) {
            return;
        }

        if (categoryTitle != null) {
            categoryTitle.setText(categoryTitles[index]);
        }

        if (categoryDescription != null) {
            categoryDescription.setText(categoryDescriptions[index]);
        }

        boolean showDupeModules = index == 0;

        if (moduleScroll != null) {
            moduleScroll.setVisibility(
                showDupeModules ? View.VISIBLE : View.GONE
            );
        }

        if (emptyMessage != null) {
            emptyMessage.setVisibility(
                showDupeModules ? View.GONE : View.VISIBLE
            );
        }

        if (categoryButtons == null) return;

        for (int i = 0; i < categoryButtons.length; i++) {

            TextView button = categoryButtons[i];

            if (button == null) continue;

            if (i == index) {

                button.setBackground(
                    createRoundedSelector(
                        BLUE,
                        Color.parseColor("#315FC7"),
                        6
                    )
                );

                button.setTextColor(WHITE);
                button.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                );

            } else {

                button.setBackground(
                    createRoundedSelector(
                        MODULE_BACKGROUND,
                        Color.parseColor("#263B5B"),
                        6
                    )
                );

                button.setTextColor(SECONDARY);
                button.setTypeface(
                    null,
                    android.graphics.Typeface.NORMAL
                );
            }
        }

        Log.d(TAG, "Selected category: " + categoryTitles[index]);
    }

    /*
     * MATERIAL SWITCHES
     */

    private void configureSwitches() {

        int[][] states = new int[][] {
            new int[] { android.R.attr.state_checked },
            new int[] {}
        };

        ColorStateList thumbColors = new ColorStateList(
            states,
            new int[] {
                Color.parseColor("#60A5FA"),
                Color.parseColor("#CBD5E1")
            }
        );

        ColorStateList trackColors = new ColorStateList(
            states,
            new int[] {
                Color.parseColor("#1D4ED8"),
                Color.parseColor("#475569")
            }
        );

        int[] switchIds = {
            R.id.sw_no_packet,
            R.id.sw_dupe_status,
            R.id.sw_inventory_viewer
        };

        for (int i = 0; i < switchIds.length; i++) {

            final int switchId = switchIds[i];

            View foundView = guiView.findViewById(switchId);

            if (foundView == null) {
                Log.e(TAG, "No existe la vista: " + switchId);
                continue;
            }

            if (!(foundView instanceof MaterialSwitch)) {
                Log.e(TAG, "La vista no es MaterialSwitch: " + switchId);
                continue;
            }

            final MaterialSwitch materialSwitch =
                (MaterialSwitch) foundView;

            materialSwitch.setVisibility(View.VISIBLE);
            materialSwitch.setEnabled(true);
            materialSwitch.setClickable(true);
            materialSwitch.setFocusable(true);
            materialSwitch.setAlpha(1f);

            android.view.ViewGroup.LayoutParams params =
                materialSwitch.getLayoutParams();

            if (params != null) {
                params.width = dp(64);
                params.height = dp(48);
                materialSwitch.setLayoutParams(params);
            }

            materialSwitch.setMinimumWidth(dp(64));
            materialSwitch.setMinimumHeight(dp(48));

            materialSwitch.setShowText(false);
            materialSwitch.setTextOn("");
            materialSwitch.setTextOff("");

            materialSwitch.setBackgroundColor(Color.TRANSPARENT);
            materialSwitch.setThumbTintList(thumbColors);
            materialSwitch.setTrackTintList(trackColors);

            materialSwitch.setPadding(0, 0, 0, 0);

            materialSwitch.post(new Runnable() {
                @Override
                public void run() {

                    Log.d(
                        TAG,
                        "Switch: "
                            + getResources().getResourceEntryName(switchId)
                            + " | Width: " + materialSwitch.getWidth()
                            + " | Height: " + materialSwitch.getHeight()
                            + " | Visibility: " + materialSwitch.getVisibility()
                    );
                }
            });

            materialSwitch.setOnCheckedChangeListener(
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(
                        CompoundButton button,
                        boolean checked
                    ) {

                        Log.d(
                            TAG,
                            getResources().getResourceEntryName(switchId)
                                + " = " + (checked ? "ON" : "OFF")
                        );
                    }
                }
            );

            Log.d(TAG, "Switch configurado: " + switchId);
        }
    }

    /*
     * ROUNDED DRAWABLES
     */

    private GradientDrawable createRoundedBackground(
        int color,
        int radiusDp
    ) {

        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));

        return drawable;
    }

    private StateListDrawable createRoundedSelector(
        int normalColor,
        int pressedColor,
        int radiusDp
    ) {

        StateListDrawable selector = new StateListDrawable();

        selector.addState(
            new int[] {
                android.R.attr.state_pressed
            },
            createRoundedBackground(pressedColor, radiusDp)
        );

        selector.addState(
            new int[] {},
            createRoundedBackground(normalColor, radiusDp)
        );

        return selector;
    }

    /*
     * DP CONVERSION
     */

    private int dp(float value) {

        float density =
            getResources().getDisplayMetrics().density;

        return (int) (value * density + 0.5f);
    }

    /*
     * CLEANUP
     */

    @Override
    public void onDestroy() {

        if (windowManager != null && guiView != null) {

            try {
                if (guiView.getParent() != null) {
                    windowManager.removeViewImmediate(guiView);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error removing overlay", e);
            }
        }

        guiView = null;
        windowManager = null;

        stopForeground(true);

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
