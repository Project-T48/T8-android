package com.project_t48.t8.shell;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Outline;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.project_t48.t8.R;
import com.project_t48.t8.client.AppAccount;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelUserUpdate;

/**
 * The header of the account, at the top of « Moi » (HiF INTERFACE-V2-PARTIES.md, part 3; owner, 2026-11-30: « Avatar,
 * nom, cercle, points »): the avatar in a ring of the ambiance, the name, then two micro-cards, the circle held and
 * the points. Display only: no rule of the circles changes here.
 *
 * <p>The same header tops the profile (part 6; owner, 2026-12-01: « comme l'en-tête de Moi »), both laid from
 * {@code include_user_header}.
 *
 * <p>Everything happens on the UI thread: the screen sends the stream's and the timer's callbacks there first.
 */
public final class UserHeader {

    /** The Logcat tag of the header. */
    static final String TAG = "T8Header";
    /** The side of the avatar, for its decoding. */
    private static final int AVATAR_DP = 88;

    private final TextView name;
    private final TextView points;
    private final TextView circle;
    private final ImageView avatar;
    /** The chat session: the name and the photo of the user are read in its directory. */
    @NonNull
    private final ChatSession session;

    /**
     * Wires the header and writes what is known.
     *
     * @param header  the view holding {@code include_user_header} (« Moi », the profile)
     * @param session the chat session of the process
     */
    public UserHeader(@NonNull View header, @NonNull ChatSession session) {
        this.session = session;
        final Context context = header.getContext();
        final Look look = Look.of(context);
        name = header.findViewById(R.id.me_name);
        points = header.findViewById(R.id.me_points);
        circle = header.findViewById(R.id.me_circle);
        avatar = header.findViewById(R.id.me_avatar);
        circle.setBackground(look.micro(true));
        points.setBackground(look.micro(true));

        // the ring of the ambiance, the micro-card inside it until the photo comes
        final GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(look.color(R.color.v2_micro));
        ring.setStroke(context.getResources().getDimensionPixelSize(R.dimen.v2_edge), look.ambiance().accent());
        header.findViewById(R.id.me_avatar_ring).setBackground(ring);
        final Drawable placeholder = ContextCompat.getDrawable(context, R.drawable.account_box);
        if (placeholder != null) {
            final Drawable tinted = placeholder.mutate();
            tinted.setTintList(ColorStateList.valueOf(look.color(R.color.v2_text_secondary)));
            avatar.setBackground(tinted);
        }
        avatar.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        avatar.setClipToOutline(true);

        refreshUser();
        refreshPoints();
        refreshCircle();
    }

    /**
     * Reads the name and the photo of the user logged in again. A profile not in memory (the stream cut, the phone
     * started again without network) leaves what is shown: a refresh never empties the header (owner, 2026-12-06).
     */
    public void refreshUser() {
        final var user = session.users().await(fonctionUserPreferences.getIdUserCurrent());
        if (user == null) {
            Log.i(TAG, "profil du compte pas en mémoire (flux coupé ?) : le nom et la photo affichés restent");
            return;
        }
        name.setText(user.getName() != null ? user.getName() : "");
        UserAvatarLoader.load(session.avatars(), avatar, user, AVATAR_DP);
    }

    /** Reads the balance of points again. */
    public void refreshPoints() {
        points.setText(PointsText.format(points.getResources(), (float) AppAccount.state().points()));
    }

    /**
     * Reads the circle held again; hidden while HiF has never said it. Once shown, a reading that finds nothing (the
     * connection lost, a refresh before the stream is back) leaves it shown: only another circle replaces it (owner,
     * 2026-12-06: « perdre la connexion au serveur fait perdre les données (cercle user) lors des réactualisations »).
     * Logcat {@value #TAG} says why nothing was found.
     */
    public void refreshCircle() {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(session, idUser);
        final modelCircle actual = rule.getActualCircle();
        final boolean known = rule.isResolved() && actual != null && actual.getName() != null
                && !actual.getName().isEmpty();
        if (known) {
            circle.setText(actual.getName());
            circle.setVisibility(View.VISIBLE);
            return;
        }
        // never shown yet: no empty micro-card
        final boolean shown = circle.getText() != null && circle.getText().length() > 0;
        if (!shown) circle.setVisibility(View.GONE);
        final var rights = AppAccount.state().rights();
        Log.w(TAG, "cercle tenu introuvable : droits " + (rights == null ? "absents" : "du cercle « " + rights.idCircle()
                + " »") + ", catalogue de " + AppAccount.state().circles().size() + " cercle(s), profil "
                + (session.users().peek(idUser) == null ? "pas en mémoire" : "en mémoire")
                + (shown ? " : le cercle affiché reste" : " : rien à afficher"));
    }

    /**
     * Applies a change of profile from the stream. The stream also tells those of the other members: the header shows
     * only the user logged in, and only its name and its photo.
     */
    public void onUserUpdate(@NonNull modelUserUpdate update) {
        if (update.getRefUpdate() != enumRefUserUpdate.name && update.getRefUpdate() != enumRefUserUpdate.photo) return;
        if (!fonctionUserPreferences.getIdUserCurrent().equals(update.getIdUser())) return;
        refreshUser();
    }
}
