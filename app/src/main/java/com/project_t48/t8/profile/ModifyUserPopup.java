package com.project_t48.t8.profile;

import android.content.Context;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.model.modelUserUpdate;

/**
 * The window that changes the name, the signature or the reading of the reported contents (13th circle) of the user
 * logged in. Only the page Compte opens it.
 *
 * <p>A window with the wave of v2 (HiF INTERFACE-V2-PARTIES.md, part 6; owner, 2026-12-01: « Fenêtre à vague »): the
 * name and the signature are typed in a T9 field and saved by « Enregistrer » ({@link #editText}); the reading is a
 * switch of the page, and this window asks before sending it ({@link #confirmCheck}). The change goes to the server by
 * HTTP, then to the other sessions by the stream. The profile shown does not change here: it follows the confirmation
 * that the stream sends back (see {@code ProfileViewModel}).
 *
 * <p>Without the global service ready the sending would fail: the window does not open, a dialog says so. A refusal
 * of the server or a failure leaves the window open for another try, and says so by a toast (a {@code Snackbar} would
 * be hidden behind the window, which takes the focus).
 */
public final class ModifyUserPopup {

    /**
     * The replies by which the server names what it refused; any other reply counts as accepted.
     */
    private static final String REFUSED_REF = "refNoExist", REFUSED_USER = "userNoExist", REFUSED_INTERNAL = "internal";

    @NonNull
    private final Context context;
    /**
     * The chat session: it says whether the stream is open, without which the change would not leave.
     */
    @NonNull
    private final ChatSession session;
    /** The window open, or {@code null}. */
    @Nullable
    private AlertDialog window;

    /**
     * @param context the screen that opens the window
     * @param session the chat session of the process
     */
    public ModifyUserPopup(@NonNull Context context, @NonNull ChatSession session) {
        this.context = context;
        this.session = session;
    }

    /**
     * Is the reply of the server to a change a refusal?
     */
    static boolean isRefused(@Nullable String reply) {
        return REFUSED_REF.equals(reply) || REFUSED_USER.equals(reply) || REFUSED_INTERNAL.equals(reply);
    }

    /**
     * The text that names what the window changes, or 0 for a change it does not offer.
     */
    @StringRes
    static int label(@NonNull enumRefUserUpdate ref) {
        return switch (ref) {
            case name -> R.string.change_name;
            case signature -> R.string.change_signe;
            case read13Circle -> R.string.change_read13_circle;
            default -> 0;
        };
    }

    public boolean isShowing() {
        return window != null && window.isShowing();
    }

    /**
     * Closes the window if it is open.
     */
    public void dismiss() {
        if (window != null && window.isShowing()) window.dismiss();
        window = null;
    }

    /**
     * Offers to type the name or the signature, in a T9 field, saved by « Enregistrer ».
     *
     * @param ref      {@code name} or {@code signature}
     * @param idUser   the user changed
     * @param oldValue the current value, offered in the field
     */
    public void editText(@NonNull enumRefUserUpdate ref, @NonNull String idUser, @Nullable String oldValue) {
        if (!canOpen()) return;
        dismiss();
        final WaveWindow wave = WaveWindow.create(context);
        final int label = label(ref);
        if (label != 0) wave.title(label);
        final int kind = ref == enumRefUserUpdate.signature
                ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS;
        final EditText field = wave.field(0, oldValue != null ? oldValue : "", kind);
        if (label != 0) field.setContentDescription(context.getText(label));
        final modelUserUpdate update = update(ref, idUser);
        final Button[] save = new Button[1];
        save[0] = wave.action(R.string.profile_edit_save, WaveWindow.Kind.MAIN, shown -> {
            update.setValueUpdate(field.getText().toString());
            send(update, save[0], null);
        });
        wave.action(R.string.profile_edit_cancel, WaveWindow.Kind.NEUTRAL, null);
        window = wave.show("profil, " + ref.name());
    }

    /**
     * Asks before sending the reading of the reported contents that the switch of the page now shows.
     *
     * @param idUser    the user changed
     * @param wanted    the reading asked by the switch
     * @param abandoned run when the window closes without the change accepted (cancelled, refused, closed by the
     *                  page): the page puts its switch back on the account
     */
    public void confirmCheck(@NonNull String idUser, boolean wanted, @NonNull Runnable abandoned) {
        if (!canOpen()) {
            abandoned.run();
            return;
        }
        dismiss();
        final WaveWindow wave = WaveWindow.create(context)
                .title(R.string.profile_read13_label)
                .message(wanted ? R.string.profile_read13_confirm_on : R.string.profile_read13_confirm_off);
        final modelUserUpdate update = update(enumRefUserUpdate.read13Circle, idUser);
        update.setValueUpdate(String.valueOf(wanted));
        final boolean[] accepted = new boolean[1];
        final Button[] confirm = new Button[1];
        confirm[0] = wave.action(wanted ? R.string.profile_read13_confirm_yes_on : R.string.profile_read13_confirm_yes_off,
                WaveWindow.Kind.MAIN, shown -> send(update, confirm[0], () -> accepted[0] = true));
        wave.action(R.string.profile_edit_cancel, WaveWindow.Kind.NEUTRAL, null);
        final AlertDialog shown = wave.show("profil, lecture du 13ème cercle");
        if (shown == null) {
            abandoned.run();
            return;
        }
        shown.setOnDismissListener(d -> {
            if (!accepted[0]) abandoned.run();
        });
        window = shown;
    }

    /**
     * The window can open: the stream is open, or a dialog says that the service is missing.
     */
    private boolean canOpen() {
        if (session.isStreamOpen()) return true;
        new fonctionT8Dialog(context).popupInfo(R.string.error_service_missing_title,
                R.string.error_service_missing_profile, false).show();
        return false;
    }

    @NonNull
    private static modelUserUpdate update(@NonNull enumRefUserUpdate ref, @NonNull String idUser) {
        final modelUserUpdate update = new modelUserUpdate();
        update.setIdUser(idUser);
        update.setRefUpdate(ref);
        return update;
    }

    /**
     * Sends the change. The action is off while the request runs (one change at a time). The application context is
     * taken here: the reply comes later, when the screen may already be gone.
     *
     * @param accepted run once the server accepted, before the window closes
     */
    private void send(@NonNull modelUserUpdate update, @NonNull Button action, @Nullable Runnable accepted) {
        final Context application = context.getApplicationContext();
        action.setEnabled(false);
        t8Call.run(() -> t8Client.get(application).users().updateProfile(
                        update.getIdUser(), update.getRefUpdate(), update.getValueUpdate()),
                new t8Call.onResult<String>() {
                    @Override
                    public void onSuccess(String reply) {
                        // only an accepted change deserves to go to the other sessions
                        if (isRefused(reply)) {
                            failed(application, action);
                            return;
                        }
                        update.setKeyForUpdate(fonctionUserPreferences.getPrivateKeyUser().getKeyUpdate());
                        webSocketHiF.sendMsgUpdateUser(update);
                        // the public identity the instances show follows (HiF owner, 2026-12-08)
                        com.project_t48.t8.instances.AppInstances.publicIdentityChanged();
                        if (accepted != null) accepted.run();
                        dismiss();
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        failed(application, action);
                    }
                });
    }

    /**
     * The change did not pass: the window stays open for another try.
     */
    private static void failed(@NonNull Context context, @NonNull Button action) {
        action.setEnabled(true);
        fonctionSnackBarService.make(context, R.string.error_text_inconnue, Snackbar.LENGTH_LONG).show();
    }
}
