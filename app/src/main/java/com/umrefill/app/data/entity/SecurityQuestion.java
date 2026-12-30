package com.umrefill.app.data.entity;

/**
 * Allowed values for {@link User#securityQuestion} (FR1.2).
 * The app is local-only and cannot send a reset email, so a forgotten password is reset by
 * answering the account's security question. The question text lives in strings.xml (EN/BM).
 */
public final class SecurityQuestion {
    public static final String PRIMARY_SCHOOL = "PRIMARY_SCHOOL";
    public static final String HOMETOWN = "HOMETOWN";
    public static final String FIRST_PET = "FIRST_PET";

    private SecurityQuestion() {}
}
