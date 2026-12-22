package com.project_t48.t8.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelUserUpdate;

/**
 * What the « Compte » tab shows of the signed-in user, as values and not as views.
 *
 * <p>The profile and the account data may not have arrived (first launch, failure): the texts are then empty, the 13+
 * reading « no » and the dates {@code null}. The screen is displayed empty rather than crashing.
 *
 * @param idUser           the signed-in user
 * @param name             their name
 * @param signature        their signature
 * @param email            the login address
 * @param read13Circle     do they read reported content (13th circle)?
 * @param birthDate        their date of birth, or {@code null} if it is unknown
 * @param registrationDate their registration date, or {@code null} if it is unknown
 */
public record ProfileAccount(@NonNull String idUser, @NonNull String name, @NonNull String signature,
                             @NonNull String email, boolean read13Circle,
                             @Nullable Long birthDate, @Nullable Long registrationDate) {

    /**
     * A date of birth of 0 or less is a date the user did not give.
     */
    public boolean hasBirthDate() {
        return birthDate != null && birthDate >= 1;
    }

    /**
     * Applies a profile change confirmed by the server.
     *
     * <p>The stream also announces the other members' changes: these change nothing here. Nor does the photo: it is
     * not read in this account (the avatar at the top of the screen follows it).
     *
     * @return the modified account, or {@code null} if the change does not concern this account. A change that
     *         concerns this account always returns a new account, even if the value is the same: the screen also uses
     *         it to know that the requested change went through
     */
    @Nullable
    public ProfileAccount apply(@NonNull modelUserUpdate update) {
        if (update.getRefUpdate() == null || !idUser.equals(update.getIdUser())) return null;
        final String value = update.getValueUpdate() != null ? update.getValueUpdate() : "";
        return switch (update.getRefUpdate()) {
            case name -> new ProfileAccount(idUser, value, signature, email, read13Circle, birthDate, registrationDate);
            case signature -> new ProfileAccount(idUser, name, value, email, read13Circle, birthDate, registrationDate);
            case read13Circle -> new ProfileAccount(idUser, name, signature, email, Boolean.parseBoolean(value), birthDate, registrationDate);
            default -> null;
        };
    }
}
