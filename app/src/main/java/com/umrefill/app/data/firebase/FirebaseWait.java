package com.umrefill.app.data.firebase;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.umrefill.app.data.repo.DataException;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Turns Firebase's callbacks into the blocking calls the repositories promise. Not for the main thread. */
final class FirebaseWait {
    private static final long ANSWER_TIMEOUT_SECONDS = 10;
    /** Short, because a write made offline is already safe and the user is waiting. */
    private static final long WRITE_TIMEOUT_SECONDS = 4;

    private FirebaseWait() {}

    /** Waits for the server. Throws DataException if it refuses or doesn't answer in time. */
    static <T> T forResult(@NonNull Task<T> task) {
        return await(task, ANSWER_TIMEOUT_SECONDS);
    }

    private static <T> T await(@NonNull Task<T> task, long seconds) {
        try {
            return Tasks.await(task, seconds, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw new DataException("Firebase refused the request", e.getCause());
        } catch (TimeoutException e) {
            throw new DataException("Firebase did not answer in time", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DataException("Interrupted", e);
        }
    }

    /**
     * Waits for a Firestore write. With no connection Firestore keeps the write on the phone and
     * sends it later, even after a restart, so a timeout counts as saved. A refusal still throws.
     */
    static void forWrite(@NonNull Task<Void> task) {
        try {
            await(task, WRITE_TIMEOUT_SECONDS);
        } catch (DataException e) {
            if (!(e.getCause() instanceof TimeoutException)) throw e;
        }
    }
}
