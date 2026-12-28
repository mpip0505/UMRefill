package com.umrefill.app.data;

import android.content.Context;

import androidx.annotation.NonNull;

import com.google.firebase.FirebaseApp;
import com.umrefill.app.data.fake.FakeImpactRepository;
import com.umrefill.app.data.fake.FakeStoreFile;
import com.umrefill.app.data.fake.FakeRefillPointRepository;
import com.umrefill.app.data.fake.FakeReportRepository;
import com.umrefill.app.data.fake.FakeUserRepository;
import com.umrefill.app.data.firebase.FirebaseRefillPointRepository;
import com.umrefill.app.data.firebase.FirebaseReportRepository;
import com.umrefill.app.data.firebase.FirebaseUserRepository;
import com.umrefill.app.data.repo.ImpactRepository;
import com.umrefill.app.data.repo.RefillPointRepository;
import com.umrefill.app.data.repo.ReportRepository;
import com.umrefill.app.data.repo.UserRepository;

import java.io.File;

/**
 * The one place that decides which repository implementation the app uses.
 * Screens call ServiceLocator.refillPoints() etc. and never create repositories themselves.
 *
 * With app/google-services.json in the build, login, refill points and reports are shared through
 * Firebase. Without it (teammates, unit tests) everything stays on the phone. Refill counters
 * (Module 5) are always local.
 */
public final class ServiceLocator {
    private static final String STORE_FILE = "umrefill_store.json";

    private static RefillPointRepository refillPoints;
    private static ReportRepository reports;
    private static UserRepository users;
    private static ImpactRepository impact;

    private ServiceLocator() {}

    /**
     * Called once by UMRefillApp. Loads the data saved by the last run, and saves every change
     * from now on, to a private file in the app's storage (see FakeStoreFile).
     */
    public static synchronized void init(@NonNull Context context) {
        FakeStoreFile.attach(new File(context.getFilesDir(), STORE_FILE));
        // Firebase starts itself before this runs, but only if the build has the config file.
        if (!FirebaseApp.getApps(context).isEmpty()) {
            FirebaseRefillPointRepository shared = new FirebaseRefillPointRepository();
            refillPoints = shared;
            reports = new FirebaseReportRepository(shared);
            users = new FirebaseUserRepository(context, shared);
        }
    }

    public static synchronized RefillPointRepository refillPoints() {
        if (refillPoints == null) refillPoints = new FakeRefillPointRepository();
        return refillPoints;
    }

    public static synchronized ReportRepository reports() {
        if (reports == null) reports = new FakeReportRepository(refillPoints());
        return reports;
    }

    public static synchronized UserRepository users() {
        if (users == null) users = new FakeUserRepository();
        return users;
    }

    public static synchronized ImpactRepository impact() {
        if (impact == null) impact = new FakeImpactRepository();
        return impact;
    }
}
