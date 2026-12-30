package com.umrefill.app.ui.common;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.util.AppExecutors;

/** Reloads a visible screen when another phone changes a refill point. */
public final class LivePoints {
    private LivePoints() {}

    /**
     * Call once from onCreate (activity) or onViewCreated with getViewLifecycleOwner() (fragment).
     * The screen still loads itself in onResume; {@code reload} runs on the main thread after that.
     */
    public static void observe(@NonNull LifecycleOwner screen, @NonNull Runnable reload) {
        Runnable onChange = () -> AppExecutors.main().execute(() -> {
            if (screen.getLifecycle().getCurrentState()
                    .isAtLeast(Lifecycle.State.STARTED)) {
                reload.run();
            }
        });
        screen.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onStart(@NonNull LifecycleOwner owner) {
                ServiceLocator.refillPoints().addChangeListener(onChange);
            }

            @Override
            public void onStop(@NonNull LifecycleOwner owner) {
                ServiceLocator.refillPoints().removeChangeListener(onChange);
            }
        });
    }
}
