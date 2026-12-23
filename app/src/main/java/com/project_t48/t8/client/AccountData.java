package com.project_t48.t8.client;

import androidx.annotation.NonNull;

import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * What the application keeps on the phone's disk for an account, and what signing out erases of it. This is the list
 * itself, without disk access: {@link AccountDataPurge} applies it, {@code AccountDataTest} pins it.
 *
 * <h2>Erased on voluntary sign-out</h2>
 * <ul>
 *   <li>the JSON files of the {@link enumRefKeyCommon.Scope#ACCOUNT ACCOUNT} keys (account information —
 *       address and dates —, points, group lists, membership requests, account identifier),
 *       {@link enumRefKeyCommon.Scope#SECRET SECRET} keys (keys of the groups and of the stream) and
 *       {@link enumRefKeyCommon.Scope#LEGACY LEGACY} keys (keys of earlier versions, which may contain
 *       data of an account);</li>
 *   <li>the {@link #FILES_FOLDERS} folders of the private storage: group media of earlier versions and
 *       captures waiting to be sent;</li>
 *   <li>the {@link #CACHE_FOLDERS} folders of the cache: images reduced for sending, problem reports
 *       (screenshots and logs, which may show the account's messages);</li>
 *   <li>the serverless groups ({@code mesh-…} folders: charters, messages, device key): HiF keeps nothing
 *       of them, so they are lost (owner, 2026-11-15);</li>
 *   <li>Glide's disk cache and memory cache: avatars, group backgrounds and media of the conversations
 *       of the account left, kept by address;</li>
 *   <li>the pending sendings: WorkManager's jobs are cancelled and their orders
 *       ({@code serviceUploadFile}) deleted;</li>
 *   <li>the notifications still displayed (a sending failure names a file of the account left).</li>
 * </ul>
 *
 * <h2>Kept</h2>
 * <ul>
 *   <li>the settings ({@code setting}): display, accent colour, sound, chosen server, refresh
 *       period... They describe the device and the tastes of the person holding it; signing out must
 *       not make them do it all again, and they contain no account data;</li>
 *   <li>the installation identifiers, the versions of the catalogues already loaded ({@code
 *       versionActualModule}) and those the server announces;</li>
 *   <li>the catalogue of circles and the news: the same for all accounts, erasing them would protect
 *       no one and would have them downloaded again;</li>
 *   <li>T7's device token ({@code t7-session}): it designates the device, not the session (see
 *       T7's {@code accounts.logout});</li>
 *   <li>the Keystore key that encrypts the secrets (it only serves on this device), the « notifications
 *       already asked for » state ({@code activityPermission}) and the notification channels: device settings.</li>
 * </ul>
 */
public final class AccountData {

    /**
     * The folders of the private storage ({@code getFilesDir()}) that only serve the current account: the group media
     * that earlier versions copied there, and the photos and videos taken in the application to be sent.
     */
    public static final List<String> FILES_FOLDERS = List.of(
            fonctionUserPreferences.GROUP_MEDIA_DIR, fonctionUserPreferences.CAPTURE_DIR);

    /**
     * The folders of the cache ({@code getCacheDir()}) that only serve the current account: the images reduced before
     * their upload.
     */
    public static final List<String> CACHE_FOLDERS = List.of(fonctionUserPreferences.RESIZE_DIR,
            com.project_t48.t8.report.ReportFiles.FOLDER, com.project_t48.t8.instances.InstanceFiles.DIR,
            com.project_t48.t8.mesh.MeshMedia.PLAYER_DIR, com.project_t48.t8.chat.FormatFiles.DIR);

    private AccountData() {
    }

    /**
     * The keys whose file is erased on sign-out: the account's data, its secrets, and the keys of earlier versions.
     *
     * @return the list, in the enumeration's declaration order
     */
    @NonNull
    public static List<enumRefKeyCommon> keysToErase() {
        final List<enumRefKeyCommon> keys = new ArrayList<>();
        for (enumRefKeyCommon key : enumRefKeyCommon.values()) {
            switch (key.scope()) {
                case ACCOUNT, SECRET, LEGACY -> keys.add(key);
                case SHARED, DEVICE -> {
                }
            }
        }
        return keys;
    }

    /**
     * The keys whose file is kept on sign-out.
     */
    @NonNull
    public static List<enumRefKeyCommon> keysToKeep() {
        final List<enumRefKeyCommon> keys = new ArrayList<>(List.of(enumRefKeyCommon.values()));
        keys.removeAll(keysToErase());
        return keys;
    }

    /**
     * What this phone holds of the contents of one side of the Underground (HiF UNDERGROUND.md §6.3): the groups, the
     * requests, the keys, the texts waiting to leave and the alerts. Nothing of it exists on the other side; the account
     * itself, its profile, its points and its session stay.
     */
    @NonNull
    public static List<enumRefKeyCommon> keysOfContents() {
        return List.of(enumRefKeyCommon.All, enumRefKeyCommon.Suivi, enumRefKeyCommon.Public,
                enumRefKeyCommon.Protected, enumRefKeyCommon.Private, enumRefKeyCommon.Conversations,
                enumRefKeyCommon.requestGroupPrivate, enumRefKeyCommon.RequestPrivateGroup,
                enumRefKeyCommon.wsCommon, enumRefKeyCommon.wsPrivate, enumRefKeyCommon.outbox, enumRefKeyCommon.alertInbox);
    }

    /**
     * The account's group lists, from which the identifiers whose media must be cleaned are taken.
     */
    @NonNull
    public static List<enumRefKeyCommon> groupListKeys() {
        return List.of(enumRefKeyCommon.All, enumRefKeyCommon.Suivi, enumRefKeyCommon.Public,
                enumRefKeyCommon.Protected, enumRefKeyCommon.Private);
    }
}
