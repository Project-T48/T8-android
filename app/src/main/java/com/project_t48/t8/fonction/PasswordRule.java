package com.project_t48.t8.fonction;

import androidx.annotation.Nullable;

/**
 * HiF's rule for a new password (registration, migration form): the T10 policy of the HiF realm — at least
 * {@value #MIN_LENGTH} characters, one uppercase letter, one lowercase letter, one digit and one special character
 * among {@link #SPECIAL} (HiF {@code realm/HiF.passwordMinLength}, T10 {@code PasswordPolicySupport} defaults). T8
 * checks it before sending, so that a refusal never comes without its reason (owner, 2026-11-22). The login keeps
 * its own check: an older account may have a shorter password, and T10 asks to replace it.
 */
public final class PasswordRule {

    /** HiF's minimum length (realm/HiF.java). */
    public static final int MIN_LENGTH = 16;

    /** The special characters T10 counts, one of which is required (PasswordPolicySupport.DEFAULT_SPECIAL_CHARACTERS). */
    public static final String SPECIAL = "@$!%*?&#_+=^§-";

    private PasswordRule() {
    }

    /** Whether a new password follows the rule. */
    public static boolean accepts(@Nullable CharSequence password) {
        if (password == null || password.length() < MIN_LENGTH) return false;
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        boolean special = false;
        for (int i = 0; i < password.length(); i++) {
            final char c = password.charAt(i);
            if (c >= 'A' && c <= 'Z') upper = true;
            else if (c >= 'a' && c <= 'z') lower = true;
            else if (c >= '0' && c <= '9') digit = true;
            else if (SPECIAL.indexOf(c) >= 0) special = true;
        }
        return upper && lower && digit && special;
    }
}
