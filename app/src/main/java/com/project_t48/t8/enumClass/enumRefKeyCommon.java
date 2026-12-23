package com.project_t48.t8.enumClass;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The keys of the JSON files that {@code fonctionUserPreferences} stores in the application's private folder ({@code
 * <key>.json}), and the group type that also serves as a label for the lists.
 *
 * <p>Each key says what its content belongs to ({@link Scope}): this is the list that signing out reads to know what
 * to erase. A new key must therefore state its scope, the compiler requires it, and {@code AccountDataTest} pins the
 * classification.
 */
public enum enumRefKeyCommon {
    /**
     * Key of an earlier version: nothing writes or reads it any more.
     */
    modelInfoT8(Scope.LEGACY),
    /**
     * The application's news: the same list for all accounts.
     */
    news(Scope.SHARED),
    /**
     * The groups' keys (secret, encrypted by the Keystore).
     */
    wsCommon(Scope.SECRET),
    /**
     * The catalogue of circles: the same for all accounts. A user's circle is in their profile, not here.
     */
    Circle(Scope.SHARED),
    /**
     * The stream's private key (secret, encrypted by the Keystore).
     */
    wsPrivate(Scope.SECRET),
    /**
     * The account information returned at login: address, dates, reading of the 13th circle.
     */
    users(Scope.ACCOUNT),
    /**
     * The account's points balance.
     */
    pointsUserCurrent(Scope.ACCOUNT),
    /**
     * The account's circle rights, computed by HiF (modelCircleRights).
     */
    circleRights(Scope.ACCOUNT),
    /**
     * The application's settings: display, server, sound... They describe the device.
     */
    setting(Scope.DEVICE),
    /**
     * Group type: the followed groups. Also serves as a page label.
     */
    Suivi(Scope.ACCOUNT),
    /**
     * All the groups known to the account.
     */
    All(Scope.ACCOUNT),
    /**
     * Group type: the public groups.
     */
    Public(Scope.ACCOUNT),
    /**
     * Group type: the protected groups.
     */
    Protected(Scope.ACCOUNT),
    /**
     * Group type: the private groups.
     */
    Private(Scope.ACCOUNT),
    /**
     * Key of an earlier version: nothing writes or reads it any more.
     */
    groupSuivi(Scope.LEGACY),
    /**
     * Key of an earlier version: nothing writes or reads it any more.
     */
    groupMessage(Scope.LEGACY),
    /**
     * The installation identifier (it designates the device, not an account).
     */
    idUniqueGenerate(Scope.DEVICE),

    /**
     * The identifier of the signed-in account: erased, no one is signed in any more.
     */
    idUserCurrent(Scope.ACCOUNT),

    /**
     * The account's membership requests for private groups.
     */
    requestGroupPrivate(Scope.ACCOUNT),
    /**
     * Label of the requests page; a file of this name is treated like the requests.
     */
    RequestPrivateGroup(Scope.ACCOUNT),
    /**
     * Label of the « Conversations » page (HiF CONVERSATIONS.md, owner 2026-12-08): the account's conversations with
     * one other person, out of « Suivi ». No file carries this name; it is erased with the account like the other lists.
     */
    Conversations(Scope.ACCOUNT),
    /**
     * The versions of the modules the server announces: the same for all accounts.
     */
    versionNewModule(Scope.SHARED),
    /**
     * The second installation identifier, the one for files (it designates the device).
     */
    idUniqueGenerateToFile(Scope.DEVICE),
    /**
     * The versions of the catalogues (circles, news) and of the application already loaded on this device: they go
     * with the kept catalogues.
     */
    versionActualModule(Scope.DEVICE),
    /**
     * The texts HiF has not recorded yet (offline send queue, T7's Limbo): messages of the account, hence encrypted
     * and erased on sign-out.
     */
    outbox(Scope.SECRET),
    /**
     * The « Alertes » section ({@code alerts.HeraldInbox}): the alerts received by the account (events, maintenance)
     * and the days HiF keeps them; encrypted and erased on sign-out.
     */
    alertInbox(Scope.SECRET),
    /**
     * The instances the account has visited and what the last visit read there (its points over there; {@code T7
     * identity.NarthexBook}): account data, erased on sign-out.
     */
    instances(Scope.ACCOUNT),
    /**
     * The favourite instances, followed in real time (T7 {@code temple.ShrineRules}; owner, 2026-11-17): their public
     * addresses in the order chosen. Account data, erased at logout.
     */
    instanceFavourites(Scope.ACCOUNT),
    /**
     * The last line of the history of the bans this phone has seen ({@code exclusion.ExclusionHistory}): what is newer is
     * told at the next opening. Account data, erased on sign-out.
     */
    exclusionSeen(Scope.ACCOUNT),
    /**
     * The link signed by the former main server during a change of server ({@code T7 identity.ExodusMove}), kept
     * until the new one accepts it. The former one has closed the account's sessions: the link must survive the
     * sign-out that follows. It is a public document of the identity chain, not a secret.
     */
    identityMove(Scope.DEVICE),
    /**
     * The public address of the main server as its card gave it ({@code client.MainOrigin}), for the address typed:
     * sent on every call. Device data, like the choice of server.
     */
    mainOrigin(Scope.DEVICE),
    /**
     * The texts other instances have not recorded yet, by canonical address ({@code instances.InstanceOutboxes},
     * HiF DISCUSSION.md phase 2): encrypted, erased at logout, like {@link #outbox}.
     */
    instanceOutbox(Scope.SECRET),
    /**
     * The identity each HiF gives itself on its card, by canonical address ({@code instances.InstanceProfiles}, HiF
     * beta-61): public data, kept through a logout.
     */
    instanceProfiles(Scope.DEVICE),
    /**
     * What the master gave of the identity at the last login by password ({@code T7 identity.Ark}, HiF
     * IDENTITY.md §5.7): the chain, the card and the copy of the account, for an emergency migration. Account data:
     * encrypted, erased at logout.
     */
    identityKept(Scope.SECRET),
    /**
     * The seed of the device key this installation registers in the card ({@code T7 identity.DeviceKey}): it signs
     * the consent to an emergency migration. Secret, erased at logout.
     */
    identityDevice(Scope.SECRET),
    /**
     * The old master an emergency replaced ({@code T7 identity.RuinFlow}): its address, to offer the return, the final
     * copy or the deletion when it answers again. Must outlive the logout that follows the emergency: device data.
     */
    identityFormer(Scope.DEVICE),
    /**
     * The number of the format T7 wrote its store in ({@code T7 host.Store.openFormat}, owner's choice M4; HiF
     * T8-VERS-T7.md, phase 8). It describes the installation, not an account: it survives the logout.
     */
    storeFormat(Scope.DEVICE),
    /**
     * The messages sent in single view this account opened on this device ({@code chat.FormatViews}, HiF FORMATS.md):
     * a media still in the cache is not shown again. Account data, erased at logout.
     */
    viewOnceSeen(Scope.ACCOUNT);

    /**
     * What a file's content belongs to: this is what decides whether it survives a sign-out.
     */
    public enum Scope {
        /**
         * An account's data (profile, groups, points, requests): erased on sign-out, so that the next account on the
         * same phone does not find it.
         */
        ACCOUNT,
        /**
         * An account's secret (group keys, stream key): like {@link #ACCOUNT}, and encrypted on disk. {@code
         * fonctionUserPreferences.purgeSecrets} erases them too, on its own.
         */
        SECRET,
        /**
         * The server's data, the same for all accounts (catalogue of circles, news, announced versions): kept,
         * erasing it would protect no one and would have it downloaded again.
         */
        SHARED,
        /**
         * What describes the installation or the tastes of the person holding the phone (settings, installation
         * identifier, versions already loaded): kept.
         */
        DEVICE,
        /**
         * A key that no code writes any more: a file left by an earlier version may contain an account's data, it is
         * erased if it exists.
         */
        LEGACY
    }

    private final Scope scope;

    enumRefKeyCommon(Scope scope) {
        this.scope = scope;
    }

    /**
     * @return the scope of what this file contains
     */
    @NonNull
    public Scope scope() {
        return scope;
    }

    /**
     * @param scope a scope
     * @return the keys of this scope, in declaration order
     */
    @NonNull
    public static List<enumRefKeyCommon> keysOf(@NonNull Scope scope) {
        final List<enumRefKeyCommon> keys = new ArrayList<>();
        for (enumRefKeyCommon key : values()) {
            if (key.scope == scope) keys.add(key);
        }
        return keys;
    }
}
