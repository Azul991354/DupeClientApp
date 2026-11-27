package com.dupeclient;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import java.util.ArrayList;
import java.util.WeakHashMap;

public class AutoLoading {

    private static boolean initialized = false;

    private static final WeakHashMap<Activity,
        ArrayList<HtmlProgressBar>> loaders =
            new WeakHashMap<>();

    private static final WeakHashMap<Activity,
        ArrayList<ProgressBar>> detected =
            new WeakHashMap<>();

    public static void initialize(Application app) {

        if (initialized || app == null) {
            return;
        }

        initialized = true;

        app.registerActivityLifecycleCallbacks(
            new Application.ActivityLifecycleCallbacks() {

                @Override
                public void onActivityCreated(
                    Activity activity,
                    Bundle state
                ) {
                }

                @Override
                public void onActivityStarted(Activity activity) {
                    scanActivity(activity);
                }

                @Override
                public void onActivityResumed(Activity activity) {
                    scanActivity(activity);
                }

                @Override
                public void onActivityPaused(Activity activity) {
                }

                @Override
                public void onActivityStopped(Activity activity) {
                }

                @Override
                public void onActivitySaveInstanceState(
                    Activity activity,
                    Bundle state
                ) {
                }

                @Override
                public void onActivityDestroyed(Activity activity) {
                    removeActivity(activity);
                }
            }
        );
    }

    private static void scanActivity(Activity activity) {

        if (activity == null ||
            activity.isFinishing() ||
            activity.isDestroyed()) {
            return;
        }

        ArrayList<HtmlProgressBar> activityLoaders =
            loaders.get(activity);

        if (activityLoaders == null) {
            activityLoaders = new ArrayList<>();
            loaders.put(activity, activityLoaders);
        }

        ArrayList<ProgressBar> activityDetected =
            detected.get(activity);

        if (activityDetected == null) {
            activityDetected = new ArrayList<>();
            detected.put(activity, activityDetected);
        }

        ArrayList<ProgressBar> bars = new ArrayList<>();

        findProgressBars(
            activity.getWindow().getDecorView(),
            bars
        );

        for (ProgressBar bar : bars) {

            if (activityDetected.contains(bar)) {
                continue;
            }

            HtmlProgressBar loader =
                HtmlProgressBar.attach(activity, bar);

            if (loader != null) {
                activityDetected.add(bar);
                activityLoaders.add(loader);
            }
        }
    }

    private static void findProgressBars(
        View view,
        ArrayList<ProgressBar> result
    ) {

        if (view instanceof ProgressBar) {
            result.add((ProgressBar) view);
            return;
        }

        if (view instanceof ViewGroup) {

            ViewGroup group = (ViewGroup) view;

            for (int i = 0; i < group.getChildCount(); i++) {
                findProgressBars(
                    group.getChildAt(i),
                    result
                );
            }
        }
    }

    private static void removeActivity(Activity activity) {

        ArrayList<HtmlProgressBar> activityLoaders =
            loaders.remove(activity);

        detected.remove(activity);

        if (activityLoaders != null) {
            for (HtmlProgressBar loader : activityLoaders) {
                loader.cancel();
            }
        }
    }
}
