
package me.theoria.barlinex.util;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;

public class AgeSignalState {

    private static boolean adsAllowed = false;
    private static boolean ageSignalsReady = false;

    private static final List<Runnable> listeners = new ArrayList<>();

    private static final Handler handler =
            new Handler(Looper.getMainLooper());

    private static final Runnable timeoutRunnable =
            () -> setAdsAllowed(false);

    public static synchronized boolean areAdsAllowed() {
        return adsAllowed;
    }

    public static synchronized boolean areAgeSignalsReady() {
        return ageSignalsReady;
    }

    public static void startTimeout() {
        synchronized (AgeSignalState.class) {
            if (ageSignalsReady) {
                return;
            }

            handler.removeCallbacks(timeoutRunnable);
            handler.postDelayed(timeoutRunnable, 15_000);
        }
    }

    public static void setAdsAllowed(boolean allowed) {
        List<Runnable> pendingListeners;

        synchronized (AgeSignalState.class) {
            if (ageSignalsReady) {
                return;
            }

            adsAllowed = allowed;
            ageSignalsReady = true;

            handler.removeCallbacks(timeoutRunnable);

            pendingListeners = new ArrayList<>(listeners);
            listeners.clear();
        }

        for (Runnable listener : pendingListeners) {
            listener.run();
        }
    }

    public static void whenReady(Runnable listener) {
        boolean runImmediately;

        synchronized (AgeSignalState.class) {
            runImmediately = ageSignalsReady;

            if (!runImmediately) {
                listeners.add(listener);
            }
        }

        if (runImmediately) {
            listener.run();
        }
    }

    public static synchronized void removeListener(Runnable listener) {
        listeners.remove(listener);
    }
}


