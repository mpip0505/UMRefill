package com.umrefill.app.data.repo;

import androidx.annotation.NonNull;

/** The server refused a change or could not be reached. The local repositories never throw it. */
public class DataException extends RuntimeException {
    public DataException(@NonNull String message, Throwable cause) {
        super(message, cause);
    }
}
