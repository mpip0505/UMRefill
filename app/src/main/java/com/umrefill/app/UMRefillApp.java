package com.umrefill.app;

import android.app.Application;

import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.util.SessionManager;

/**
 * Runs before any screen, including when Android restores a screen after killing the app.
 * Loads the saved data (FR5.1: counters survive a restart) and the saved login.
 */
public class UMRefillApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ServiceLocator.init(this);
        SessionManager.init(this);
    }
}
