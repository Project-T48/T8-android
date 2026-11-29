package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.function.Predicate;
import com.projectt48.T7.chat.GroupRegistry;
import com.projectt48.T7.chat.OstracismRegistry;
import com.projectt48.T7.chat.UserDirectory;

/**
 * L'état de la conversation que l'application tient en mémoire : qui sont les utilisateurs
 * rencontrés, quels groupes sont connectés et ce qu'ils contiennent, les avatars téléchargés, les
 * utilisateurs expulsés, et si le flux temps réel est ouvert.
 *
 * <p>C'est l'état que {@code modelCommonWs} gardait en champs statiques, relogé ici en objets que l'on
 * peut construire, passer et remplacer par de faux dans un test. Chaque morceau a un propriétaire :
 *
 * <table>
 *   <caption>De modelCommonWs à ChatSession</caption>
 *   <tr><th>ancien champ</th><th>nouveau propriétaire</th></tr>
 *   <tr><td>usersForServices, usersRequestedAt, usersMonitor, onSocketThread</td><td>{@link #users()}</td></tr>
 *   <tr><td>imageUser</td><td>{@link #avatars()}</td></tr>
 *   <tr><td>listUserReported</td><td>{@link #reports()}</td></tr>
 *   <tr><td>groupConnected (et les messages qu'il porte)</td><td>{@link #groups()}</td></tr>
 *   <tr><td>connected</td><td>{@link #isStreamOpen()}</td></tr>
 *   <tr><td>nbMessageGroupUsers</td><td>supprimé (jamais lu)</td></tr>
 * </table>
 *
 * <h2>Cycle de vie</h2>
 * La session vit autant que le processus : le flux, les services et la bulle qui survivent à
 * l'activité l'écrivent et la lisent sans écran. Elle n'est pas un {@code ViewModel}, un service en
 * arrière-plan n'ayant pas d'écran propriétaire. {@code T8Context.session()} la donne ; elle se
 * vide par {@link #clear()} à la déconnexion, pour que le compte suivant ne trouve rien de l'ancien.
 */
public final class ChatSession {

    @NonNull
    private final StreamState stream;
    @NonNull
    private final UserDirectory users;
    @NonNull
    private final GroupRegistry groups;
    @NonNull
    private final AvatarCache avatars;
    @NonNull
    private final OstracismRegistry reports;
    @NonNull
    private final Predicate<String> hasCommonKey;

    /**
     * @param hasCommonKey dit si la clé commune d'un groupe est connue : sans elle, un groupe connecté
     *                     ne peut pas encore recevoir de message
     */
    public ChatSession(@NonNull StreamState stream, @NonNull UserDirectory users, @NonNull GroupRegistry groups,
                       @NonNull AvatarCache avatars, @NonNull OstracismRegistry reports,
                       @NonNull Predicate<String> hasCommonKey) {
        this.stream = stream;
        this.users = users;
        this.groups = groups;
        this.avatars = avatars;
        this.reports = reports;
        this.hasCommonKey = hasCommonKey;
    }

    @NonNull
    public UserDirectory users() {
        return users;
    }

    @NonNull
    public GroupRegistry groups() {
        return groups;
    }

    @NonNull
    public AvatarCache avatars() {
        return avatars;
    }

    @NonNull
    public OstracismRegistry reports() {
        return reports;
    }

    /**
     * Vrai tant que le flux temps réel est ouvert.
     */
    public boolean isStreamOpen() {
        return stream.isOpen();
    }

    public void setStreamOpen(boolean open) {
        stream.setOpen(open);
    }

    /**
     * Le groupe est connecté et sa clé commune est connue : un message peut en partir.
     */
    public boolean isGroupReady(@Nullable String idGroup) {
        return groups.isConnected(idGroup) && idGroup != null && hasCommonKey.test(idGroup);
    }

    /**
     * Oublie tout ce qui vient du compte : profils, groupes et messages, avatars, signalements.
     * Appelée à la déconnexion (volontaire, session perdue ou remise à zéro), pour que le compte
     * suivant ne retrouve rien de l'ancien.
     *
     * <p>L'état du flux n'est pas touché : il dit si le transport est ouvert, pas à qui il sert, et
     * c'est la fermeture du flux qui le baisse.
     */
    public void clear() {
        users.clear();
        groups.clear();
        avatars.clear();
        reports.clear();
    }
}
