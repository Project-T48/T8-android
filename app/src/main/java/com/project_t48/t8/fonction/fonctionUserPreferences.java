package com.project_t48.t8.fonction;


import com.projectt48.T6.model.modelCircleRights;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Environment;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.AccountData;
import com.project_t48.t8.client.AccountDataPurge;
import com.project_t48.t8.client.sessionStorageAndroid;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.model.ModelSetting;
import com.project_t48.t8.model.modelActualVersionModule;
import com.projectt48.T6.model.modelCircle;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.settings.ServerChoice;
import com.project_t48.t8.settings.SettingChange;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelIdUniqueGenerate;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T6.model.modelNew;
import com.projectt48.T6.model.modelVersionModule;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import androidx.annotation.Nullable;
import com.projectt48.T7.chat.GroupForgetting;

public class fonctionUserPreferences {

    private static final String TAG = "fonctionUserPreferences";

    /**
     * The application's context, read when used: frozen in a static field, it stayed null forever if the class was
     * loaded before {@code Application.onCreate}.
     */
    private static Context appContext() {
        return T8Context.getAppContext();
    }

    private static final Gson GSON = new Gson();

    /**
     * A single lock for all the files: reads are shared, writes — and any read-modify-write sequence — go one by one.
     * Without it, two threads modifying the same group list overwrote each other, and a reader could come across a
     * truncated file.
     */
    private static final ReentrantReadWriteLock fileLock = new ReentrantReadWriteLock();

    /**
     * The settings and the current identifier are read at each display: their last read is kept, which any write of
     * the file invalidates. Only objects that no one modifies are kept here — {@code enregistrement} always starts
     * from a fresh read.
     */
    private static volatile ModelSetting settingCache;
    private static volatile String idUserCache;

    /**
     * The installation identifier when the disk refuses to keep it: stable for the session.
     */
    private static volatile String idGenerateFallback;

    /**
     * The files that carry secrets: the stream's private key and each group's keys. They are encrypted by the
     * Keystore ({@link fonctionSecretCipher}) before being written.
     */
    private static final EnumSet<enumRefKeyCommon> SECRET_KEYS =
            EnumSet.copyOf(enumRefKeyCommon.keysOf(enumRefKeyCommon.Scope.SECRET));

    /**
     * The private storage folder where earlier versions copied the groups' media ({@code T8/GroupId_<id>}).
     */
    public static final String GROUP_MEDIA_DIR = "T8";

    /**
     * The private storage folder of the photos and videos taken in the application to be sent.
     */
    public static final String CAPTURE_DIR = "T8_capture";

    /**
     * The cache folder of the images reduced before their upload.
     */
    public static final String RESIZE_DIR = "T8_Resize";

    /**
     * The clear JSON of the secrets, kept in memory for the lifetime of the process: the disk only serves to find
     * them again at the next launch, and nothing is decrypted at each read. It is also what makes it possible to work
     * if the Keystore refuses to write — the secret is then never put in clear on the disk, it disappears with the
     * process.
     */
    private static final ConcurrentHashMap<enumRefKeyCommon, String> secretMemory = new ConcurrentHashMap<>();

    /**
     * Full reset: erases T7's session tokens, the stream's secrets, the account's data ({@link AccountData}) and the
     * chat session held in memory (profiles, avatars, reports of the account left). Used by {@code cleanAndReboot},
     * when the server no longer knows the current user: their groups, their profile and their pending sendings are of
     * no more use to anyone. The settings stay.
     */
    public static void removeAllPreferences(Context context) {
        // T7's tokens (session and device) and the stream's keys do not survive a full reset: without them, the
        // backup of an account left would be of use to no one
        sessionStorageAndroid.clear(context);
        purgeSecrets();
        T8Context.session().clear();
        AccountDataPurge.run(context, true);
    }

    /**
     * Erases the data files of the current account ({@link AccountData#keysToErase()}) and forgets its identifier.
     * The settings, the installation identifiers and the catalogues are not touched.
     *
     * <p>Quick (a few small files) and without waiting: it runs before the next screen is displayed, so that the next
     * account finds nothing of the former one. The rest of the cleaning — media folders, caches — belongs to {@link
     * AccountDataPurge}, off the display thread.
     */
    public static void purgeAccountFiles() {
        fileLock.writeLock().lock();
        try {
            erase(AccountData.keysToErase());
            idUserCache = null;
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /**
     * Erases the files of the contents only ({@link AccountData#keysOfContents()}): the account changed sides of the
     * Underground and stays signed in.
     */
    public static void purgeContentsFiles() {
        fileLock.writeLock().lock();
        try {
            erase(AccountData.keysOfContents());
            missingKeyLogged.clear();
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /** The caller holds the write lock. */
    private static void erase(@NonNull List<enumRefKeyCommon> keys) {
        for (enumRefKeyCommon key : keys) {
            secretMemory.remove(key);
            final File file = fileOf(key);
            file.delete();
            new File(file.getPath() + ".tmp").delete();
        }
    }

    /**
     * The identifiers of the groups the current account knows, from its lists and its requests: what is needed to
     * find the media folders to clean before erasing these lists.
     */
    @NonNull
    public static Set<String> knownGroupIds() {
        final Set<String> ids = new LinkedHashSet<>();
        for (enumRefKeyCommon key : AccountData.groupListKeys()) {
            for (modelGroup group : getGroupByType(key)) {
                if (group != null && group.getIdGroup() != null) ids.add(group.getIdGroup());
            }
        }
        for (modelRequestGroup request : getRequestGroup(null)) {
            if (request != null && request.getIdGroup() != null) ids.add(request.getIdGroup());
        }
        return ids;
    }

    /**
     * Erases the stream's private key and the groups' keys, on disk as well as in memory. Called on sign-out and on
     * full reset.
     */
    public static void purgeSecrets() {
        fileLock.writeLock().lock();
        try {
            for (enumRefKeyCommon key : SECRET_KEYS) {
                secretMemory.remove(key);
                final File file = fileOf(key);
                file.delete();
                new File(file.getPath() + ".tmp").delete();
            }
            // the next account's missing keys are logged again (defect D13)
            missingKeyLogged.clear();
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /**
     * Encrypts the secrets that an earlier version wrote in clear. Called at launch; reading accepts a file still in
     * clear anyway, the migration is only a catch-up.
     */
    public static void migrateSecrets() {
        fileLock.writeLock().lock();
        try {
            for (enumRefKeyCommon key : SECRET_KEYS) {
                final File file = fileOf(key);
                if (!file.isFile()) continue;

                final String stored = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
                if (stored.isBlank() || fonctionSecretCipher.isSealed(stored)) continue;

                secretMemory.put(key, stored);
                writeSecret(key, stored);
            }
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "migration des secrets : " + e);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    private static File fileOf(@NonNull enumRefKeyCommon key) {
        return new File(appContext().getFilesDir(), key + ".json");
    }

    /**
     * Writes the object as JSON. The file is replaced in one block: the writing is done in a neighbouring file,
     * renamed afterwards — a stop in the middle of writing leaves the old content, never a half-written file.
     *
     * <p>The secrets files are encrypted; writing {@code null} on one of them deletes it.
     *
     * @param removeOldData kept for the callers: the old content is always replaced
     */
    private static void writeObjectFormatJSON(@NonNull enumRefKeyCommon key, Object object, boolean removeOldData) {
        fileLock.writeLock().lock();
        try {
            if (SECRET_KEYS.contains(key)) {
                if (object == null) {
                    purgeSecret(key);
                } else {
                    final String json = GSON.toJson(object);
                    secretMemory.put(key, json);
                    writeSecret(key, json);
                }
                return;
            }

            final File file = fileOf(key);
            final File temp = new File(file.getPath() + ".tmp");
            if (!writeDurably(temp, GSON.toJson(object))) return;
            replace(temp, file);
            if (key == enumRefKeyCommon.setting) settingCache = null;
            if (key == enumRefKeyCommon.idUserCurrent) idUserCache = null;
        } catch (Exception e) {
            Log.w(TAG, "écriture de " + key + " : " + e);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /**
     * Writes the text in the temporary file and forces its writing to disk before it is renamed. Without {@code
     * fsync}, after a power cut the renaming could be applied while the data was not: the file read back was empty,
     * read as « missing », and the settings, the groups or the stream key started again from scratch without a
     * message.
     *
     * @return false if the writing failed; the temporary file is then deleted
     */
    private static boolean writeDurably(@NonNull File temp, @NonNull String text) {
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.flush();
            out.getFD().sync();
            return true;
        } catch (IOException e) {
            Log.w(TAG, "écriture de " + temp.getName() + " : " + e);
            temp.delete();
            return false;
        }
    }

    /**
     * Puts the temporary file in place of the final file, in one block.
     */
    private static void replace(@NonNull File temp, @NonNull File file) {
        try {
            Files.move(temp.toPath(), file.toPath(),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Log.w(TAG, "remplacement de " + file.getName() + " : " + e);
            temp.delete();
        }
    }

    /**
     * Writes an encrypted secret. If the Keystore refuses, the old file is deleted rather than left at an outdated
     * value, and nothing is written in clear. To be called under the lock.
     */
    private static void writeSecret(@NonNull enumRefKeyCommon key, @NonNull String json) {
        final File file = fileOf(key);
        final String sealed = fonctionSecretCipher.seal(json, key.name());
        if (sealed == null) {
            Log.w(TAG, key + " non écrit : chiffrement indisponible");
            file.delete();
            return;
        }

        final File temp = new File(file.getPath() + ".tmp");
        if (!writeDurably(temp, sealed)) return;
        replace(temp, file);
    }

    private static void purgeSecret(@NonNull enumRefKeyCommon key) {
        secretMemory.remove(key);
        final File file = fileOf(key);
        file.delete();
        new File(file.getPath() + ".tmp").delete();
    }

    /**
     * Reads the object, or {@code null} if the file is missing, unreadable or corrupt: content that cannot be read
     * back counts as absent, the application then starts again from the default value.
     */
    @androidx.annotation.Nullable
    private static Object readObjectFromModel(@NonNull enumRefKeyCommon key, @NonNull Type model) {
        fileLock.readLock().lock();
        try {
            if (SECRET_KEYS.contains(key)) {
                final String json = readSecret(key);
                return json != null ? GSON.fromJson(json, model) : null;
            }

            final File file = fileOf(key);
            if (!file.exists()) return null;
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                return GSON.fromJson(br, model);
            }
        } catch (IOException | JsonParseException e) {
            Log.w(TAG, "lecture de " + key + " : " + e);
            return null;
        } finally {
            fileLock.readLock().unlock();
        }
    }

    /**
     * The clear JSON of a secret: memory first, then the disk. A file still in clear (earlier version) is read as is;
     * an unreadable encrypted file — key lost, file coming from another device — counts as absent.
     */
    @androidx.annotation.Nullable
    private static String readSecret(@NonNull enumRefKeyCommon key) throws IOException {
        final String remembered = secretMemory.get(key);
        if (remembered != null) return remembered;

        final File file = fileOf(key);
        if (!file.isFile()) return null;

        final String stored = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        if (stored.isBlank()) return null;

        final String json = fonctionSecretCipher.isSealed(stored)
                ? fonctionSecretCipher.open(stored, key.name()) : stored;
        if (json != null) secretMemory.put(key, json);
        return json;
    }

    /**
     * The settings read once, read again after each write. Do not modify the returned object.
     */
    @androidx.annotation.Nullable
    private static ModelSetting readSettingCached() {
        ModelSetting setting = settingCache;
        if (setting != null) return setting;

        // loaded under the read lock: a write cannot slip in between the reading of the file and its caching, it
        // necessarily invalidates afterwards
        fileLock.readLock().lock();
        try {
            setting = settingCache;
            if (setting == null) {
                setting = readSetting();
                settingCache = setting;
            }
            return setting;
        } finally {
            fileLock.readLock().unlock();
        }
    }

    @androidx.annotation.Nullable
    private static ModelSetting readSetting() {
        return (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
    }

    @androidx.annotation.Nullable
    public static modelUserExtra getUsersExtra(String idUser) {
        HashMap<String, modelUserExtra> hashMap = (HashMap<String, modelUserExtra>)
                readObjectFromModel(enumRefKeyCommon.users, new TypeToken<HashMap<String, modelUserExtra>>() {
                }.getType());
        if (hashMap == null) hashMap = new HashMap<>();

        return hashMap.get(idUser);
    }

    /**
     * Applies a profile change received from the stream: the name, the signature and the photo's address live in the
     * in-memory profile, the reading of the 13th circle in the user's kept data.
     *
     * <p>The in-memory profile only: called from a stream callback, this method must neither ask the server for
     * anything nor wait.
     *
     * @param session the chat session that keeps the profiles and the avatars
     */
    public static void updateUser(@NonNull ChatSession session, String idUser, @NonNull modelUserUpdate modelUserUpdate) {
        if (idUser == null || modelUserUpdate.getRefUpdate() == null) return;

        switch (modelUserUpdate.getRefUpdate()) {
            case name: {
                final modelUserWs known = session.users().peek(idUser);
                if (known != null) known.setName(modelUserUpdate.getValueUpdate());
                break;
            }
            case signature: {
                final modelUserWs known = session.users().peek(idUser);
                if (known != null) known.setSignature(modelUserUpdate.getValueUpdate());
                break;
            }
            case photo: {
                final modelUserWs known = session.users().peek(idUser);
                if (known != null) known.setPhotoUser(modelUserUpdate.getValueUpdate());
                // The avatar filed in memory is that of the former photo, or the « introuvable » image that the
                // screen set for lack of a photo: forgotten, it is downloaded again at the next display, from the new
                // address. Glide's disk cache is keyed by address: nothing to purge as long as the address changes,
                // as for the first upload; a future change of photo will therefore have to upload under another file
                // name, otherwise Glide would serve the old image again.
                session.avatars().remove(idUser);
                break;
            }
            case read13Circle:
                fileLock.writeLock().lock();
                try {
                    HashMap<String, modelUserExtra> hashMap = (HashMap<String, modelUserExtra>)
                            readObjectFromModel(enumRefKeyCommon.users, new TypeToken<HashMap<String, modelUserExtra>>() {
                            }.getType());
                    if (hashMap == null || hashMap.get(idUser) == null) break;

                    hashMap.get(idUser).setRead13Circle(Boolean.parseBoolean(modelUserUpdate.getValueUpdate()));
                    writeObjectFormatJSON(enumRefKeyCommon.users, hashMap, true);
                } finally {
                    fileLock.writeLock().unlock();
                }
                break;
            default:
                break;
        }
    }

    public static void setUsersExtra(@NonNull modelUserExtra usersExtra) {
        fileLock.writeLock().lock();
        try {
            HashMap<String, modelUserExtra> hashMap = (HashMap<String, modelUserExtra>)
                    readObjectFromModel(enumRefKeyCommon.users, new TypeToken<HashMap<String, modelUserExtra>>() {
                    }.getType());
            if (hashMap == null) hashMap = new HashMap<>();
            hashMap.remove(usersExtra.getIdUser());
            hashMap.put(usersExtra.getIdUser(), usersExtra);
            writeObjectFormatJSON(enumRefKeyCommon.users, hashMap, true);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    @NonNull
    public static modelActualVersionModule getActualVersionModule() {
        modelActualVersionModule actualVersionModule = (modelActualVersionModule) readObjectFromModel(enumRefKeyCommon.versionActualModule, new TypeToken<modelActualVersionModule>() {
        }.getType());
        if (actualVersionModule == null) actualVersionModule = new modelActualVersionModule();

        return actualVersionModule;
    }

    public static void setActualVersionModule(modelActualVersionModule actualVersionModule) {
        writeObjectFormatJSON(enumRefKeyCommon.versionActualModule, actualVersionModule, true);
    }

    public static void setNewVersionModule(modelVersionModule newVersionModule) {
        writeObjectFormatJSON(enumRefKeyCommon.versionNewModule, newVersionModule, true);
    }

    /**
     * Keeps the keys HiF sent with a registration. Defect D13 (tests of 2026-11-24): they join the keys kept instead of
     * replacing them all; a registration names only some groups, and the others lost their key.
     *
     * @return what the merge did, for the log; {@code null} when nothing was received
     */
    @androidx.annotation.Nullable
    public static com.projectt48.T7.chat.GroupKeys.Merge setCommonKey(
            @androidx.annotation.Nullable ArrayList<modelKeyGroupUser> keyGroupUsers) {
        if (keyGroupUsers == null) return null;

        fileLock.writeLock().lock();
        try {
            final com.projectt48.T7.chat.GroupKeys.Merge merge = com.projectt48.T7.chat.GroupKeys.merged(
                    readCommonKeys(), keyGroupUsers);
            writeObjectFormatJSON(enumRefKeyCommon.wsCommon, merge.keys(), true);
            for (modelKeyGroupUser key : keyGroupUsers) {
                if (key != null && key.getIdGroup() != null) missingKeyLogged.remove(key.getIdGroup());
            }
            return merge;
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /**
     * Drops the key of a group the account left or was removed from (defect D13: the keys are no longer replaced as a
     * whole at each registration, so a key leaves with its group).
     *
     * @return whether a key was kept for it
     */
    public static boolean forgetCommonKey(@androidx.annotation.Nullable String idGroup) {
        if (idGroup == null) return false;

        fileLock.writeLock().lock();
        try {
            final ArrayList<modelKeyGroupUser> keys = GroupForgetting.withoutKey(readCommonKeys(), idGroup);
            if (keys == null) return false;
            writeObjectFormatJSON(enumRefKeyCommon.wsCommon, keys, true);
            return true;
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /** The keys of the groups kept on the phone, {@code null} when none. */
    @androidx.annotation.Nullable
    @SuppressWarnings("unchecked")
    private static ArrayList<modelKeyGroupUser> readCommonKeys() {
        return (ArrayList<modelKeyGroupUser>) readObjectFromModel(enumRefKeyCommon.wsCommon,
                new TypeToken<ArrayList<modelKeyGroupUser>>() {
                }.getType());
    }

    /**
     * The groups whose missing key was logged (defect D13): every action of a group asks for its key, often several
     * times a second while typing; one line per group until a key for it arrives.
     */
    private static final Set<String> missingKeyLogged = ConcurrentHashMap.newKeySet();

    /** What the card of the main server said; {@code null} before it was read. */
    @androidx.annotation.Nullable
    public static com.project_t48.t8.client.MainOrigin.Read getMainOrigin() {
        return (com.project_t48.t8.client.MainOrigin.Read) readObjectFromModel(enumRefKeyCommon.mainOrigin,
                new TypeToken<com.project_t48.t8.client.MainOrigin.Read>() {
                }.getType());
    }

    public static void setMainOrigin(@NonNull com.project_t48.t8.client.MainOrigin.Read read) {
        writeObjectFormatJSON(enumRefKeyCommon.mainOrigin, read, false);
    }

    /** The single views opened on this device (HiF FORMATS.md); empty without any. */
    @NonNull
    public static java.util.Set<String> getViewOnceSeen() {
        final java.util.List<String> seen = (java.util.List<String>) readObjectFromModel(enumRefKeyCommon.viewOnceSeen,
                new TypeToken<java.util.List<String>>() {
                }.getType());
        return seen == null ? new java.util.LinkedHashSet<>() : new java.util.LinkedHashSet<>(seen);
    }

    public static void setViewOnceSeen(@NonNull java.util.Set<String> seen) {
        writeObjectFormatJSON(enumRefKeyCommon.viewOnceSeen, new java.util.ArrayList<>(seen), true);
    }

    /** The old master an emergency replaced, its address; {@code null} without one. */
    @androidx.annotation.Nullable
    public static String getIdentityFormer() {
        return (String) readObjectFromModel(enumRefKeyCommon.identityFormer, new TypeToken<String>() {
        }.getType());
    }

    public static void setIdentityFormer(@androidx.annotation.Nullable String server) {
        writeObjectFormatJSON(enumRefKeyCommon.identityFormer, server, true);
    }

    /**
     * The raw JSON of a file, as T7 reads it through the host {@code Store} ({@code PreferencesStore}, HiF
     * T8-VERS-T7.md, phase 2): the same files and the same JSON as before the move; {@code null} without a file.
     */
    @androidx.annotation.Nullable
    public static String readJson(@NonNull enumRefKeyCommon key) {
        fileLock.readLock().lock();
        try {
            if (SECRET_KEYS.contains(key)) return readSecret(key);
            final File file = fileOf(key);
            if (!file.exists()) return null;
            return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Log.w(TAG, "lecture de " + key + " : " + e);
            return null;
        } finally {
            fileLock.readLock().unlock();
        }
    }

    /** Writes the raw JSON T7 gives (encrypted for a secret file); {@code null} removes the file. */
    public static void writeJson(@NonNull enumRefKeyCommon key, @androidx.annotation.Nullable String json) {
        fileLock.writeLock().lock();
        try {
            if (SECRET_KEYS.contains(key)) {
                if (json == null) {
                    purgeSecret(key);
                } else {
                    secretMemory.put(key, json);
                    writeSecret(key, json);
                }
                return;
            }
            final File file = fileOf(key);
            if (json == null) {
                if (file.exists() && !file.delete()) Log.w(TAG, key + " non effacé");
                return;
            }
            final File temp = new File(file.getPath() + ".tmp");
            if (!writeDurably(temp, json)) return;
            replace(temp, file);
        } catch (Exception e) {
            Log.w(TAG, "écriture de " + key + " : " + e);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /** The identities the HiF gave on their cards, by address; {@code null} without a file. */
    @androidx.annotation.Nullable
    @SuppressWarnings("unchecked")
    public static java.util.Map<String, com.project_t48.t8.instances.InstanceProfiles.Known> getInstanceProfiles() {
        return (java.util.Map<String, com.project_t48.t8.instances.InstanceProfiles.Known>) readObjectFromModel(
                enumRefKeyCommon.instanceProfiles,
                new TypeToken<java.util.HashMap<String, com.project_t48.t8.instances.InstanceProfiles.Known>>() {
                }.getType());
    }

    public static void setInstanceProfiles(
            @NonNull java.util.Map<String, com.project_t48.t8.instances.InstanceProfiles.Known> profiles) {
        writeObjectFormatJSON(enumRefKeyCommon.instanceProfiles, profiles.isEmpty() ? null
                : new java.util.HashMap<>(profiles), false);
    }

    /** The favourite instances, their addresses in the order chosen; empty without a file. */
    @NonNull
    @SuppressWarnings("unchecked")
    public static java.util.List<String> getInstanceFavourites() {
        final ArrayList<String> read = (ArrayList<String>) readObjectFromModel(enumRefKeyCommon.instanceFavourites,
                new TypeToken<ArrayList<String>>() {
                }.getType());
        return read == null ? new ArrayList<>() : read;
    }

    /** Writes the favourite instances; an empty list removes the file. */
    public static void setInstanceFavourites(@NonNull java.util.List<String> favourites) {
        writeObjectFormatJSON(enumRefKeyCommon.instanceFavourites, favourites.isEmpty() ? null : new ArrayList<>(favourites), false);
    }

    @androidx.annotation.Nullable
    public static modelKeyGroupUser getCommonKey(String idGroup) {
        final ArrayList<modelKeyGroupUser> kept = readCommonKeys();
        if (kept != null && idGroup != null) {
            for (modelKeyGroupUser key : kept) {
                if (key != null && idGroup.equals(key.getIdGroup())) return key;
            }
        }
        // defect D13: a missing key silently blocked every action of the group; said once per group
        if (idGroup != null && missingKeyLogged.add(idGroup)) {
            Log.w(TAG, "pas de clé gardée pour le groupe " + idGroup + " (" + (kept == null ? 0 : kept.size())
                    + " clé(s) gardée(s)) : ses messages, « il écrit », modifications et pièces jointes ne partent pas");
        }
        return null;
    }

    @NonNull
    public static modelKeyPrivateUser getPrivateKeyUser() {

        modelKeyPrivateUser key = (modelKeyPrivateUser) readObjectFromModel(enumRefKeyCommon.wsPrivate, new TypeToken<modelKeyPrivateUser>() {
        }.getType());
        if (key == null) key = new modelKeyPrivateUser();

        return key;
    }

    @NonNull
    public static String versionCodeT8() {
        // the APK's version, declared in build.gradle: no more second copy in the resources
        return com.project_t48.t8.BuildConfig.VERSION_NAME;
    }

    @NonNull
    public static ArrayList<modelNew> getNews() {
        ArrayList<modelNew> modelNews = (ArrayList<modelNew>) readObjectFromModel(enumRefKeyCommon.news, new TypeToken<ArrayList<modelNew>>() {
        }.getType());
        if (modelNews == null) modelNews = new ArrayList<modelNew>();
        return modelNews;
    }

    public static void setNews(ArrayList<modelNew> news) {
        writeObjectFormatJSON(enumRefKeyCommon.news, news, true);
    }

    /**
     * Keeps the group list of a type.
     *
     * <p>For the general list ({@code All}) the given list is added to what is kept: a known group is replaced, a new
     * group added, none is removed. For the other types it replaces the kept list — the old version ignored {@code
     * groups} and rewrote the old content, which left the lists by type empty.
     *
     * <p>The caller's list is never modified.
     */
    public static void setGroupByType(@androidx.annotation.Nullable ArrayList<modelGroup> groups, @NonNull enumRefKeyCommon key) {
        if (groups == null) return;

        fileLock.writeLock().lock();
        try {
            if (key != enumRefKeyCommon.All) {
                writeObjectFormatJSON(key, new ArrayList<>(groups), true);
                return;
            }

            final ArrayList<modelGroup> actualGroup = getGroupByType(key);
            final HashMap<String, Integer> positions = new HashMap<>();
            for (int i = 0; i < actualGroup.size(); i++) {
                if (actualGroup.get(i).getIdGroup() != null) positions.put(actualGroup.get(i).getIdGroup(), i);
            }
            for (modelGroup incoming : groups) {
                if (incoming == null) continue;
                final Integer position = incoming.getIdGroup() != null ? positions.get(incoming.getIdGroup()) : null;
                if (position != null) {
                    actualGroup.set(position, incoming);
                } else {
                    actualGroup.add(incoming);
                    if (incoming.getIdGroup() != null) positions.put(incoming.getIdGroup(), actualGroup.size() - 1);
                }
            }
            writeObjectFormatJSON(key, actualGroup, true);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /**
     * Reads a type's list, has it modified, and writes it back — all under the write lock.
     *
     * <p>Each read and each write took the lock separately, not their sequence: if the screen and the stream modified
     * the same list at the same time, one of the two writes was lost. The lock is reentrant, so {@code change} may
     * call the other methods of this class.
     *
     * @param change receives the kept list (a copy, modifiable) and returns it modified; {@code null} if nothing is
     *         to be written
     */
    public static void modifyGroupList(@NonNull enumRefKeyCommon key,
                                       @NonNull java.util.function.UnaryOperator<ArrayList<modelGroup>> change) {
        fileLock.writeLock().lock();
        try {
            final ArrayList<modelGroup> modified = change.apply(getGroupByType(key));
            if (modified != null) writeObjectFormatJSON(key, modified, true);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /**
     * Forgets a group its creator deleted: it leaves the group lists, its membership requests and its key are erased.
     * What the server no longer says must not come back to the screen at the next start, nor be written again at the
     * next reconnection.
     *
     * <p>All of it is done under the write lock, and only the lists that contained the group are rewritten. The media
     * of the local folder are separate ({@link #purgeGroup}): they are cleaned off the stream's thread.
     */
    public static void forgetGroup(@androidx.annotation.Nullable String idGroup) {
        if (idGroup == null) return;

        fileLock.writeLock().lock();
        try {
            for (enumRefKeyCommon key : AccountData.groupListKeys()) {
                modifyGroupList(key, groups -> GroupForgetting.withoutGroup(groups, idGroup));
            }

            final ArrayList<modelRequestGroup> requests =
                    GroupForgetting.withoutRequests(getRequestGroup(null), idGroup);
            if (requests != null) writeObjectFormatJSON(enumRefKeyCommon.requestGroupPrivate, requests, true);

            forgetCommonKey(idGroup);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    public static void updateGroupByType(@androidx.annotation.Nullable modelGroup group) {
        if (group == null) return;

        fileLock.writeLock().lock();
        try {
            final ArrayList<modelGroup> actualGroup = getGroupByType(enumRefKeyCommon.All);
            for (int i = 0; i < actualGroup.size(); i++) {
                if (actualGroup.get(i).getIdGroup() != null
                        && actualGroup.get(i).getIdGroup().equals(group.getIdGroup())) {
                    actualGroup.set(i, group);
                    break;
                }
            }
            writeObjectFormatJSON(enumRefKeyCommon.All, actualGroup, true);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    @NonNull
    public static ArrayList<modelGroup> getGroupByType(@NonNull enumRefKeyCommon key) {
        ArrayList<modelGroup> groups = (ArrayList<modelGroup>) readObjectFromModel(key, new TypeToken<ArrayList<modelGroup>>() {
        }.getType());
        if (groups == null) groups = new ArrayList<modelGroup>();
        return groups;
    }
    public static void setPrivateKey(modelKeyPrivateUser modelPrivateKey) {
        writeObjectFormatJSON(enumRefKeyCommon.wsPrivate, modelPrivateKey, true);
    }

    @NonNull
    public static ArrayList<modelRequestGroup> getRequestGroup(@Nullable enumRefActionGroupSuivi enumRefActionGroup) {
        ArrayList<modelRequestGroup> list = new ArrayList<>();
        ArrayList<modelRequestGroup> actualList = (ArrayList<modelRequestGroup>) readObjectFromModel(enumRefKeyCommon.requestGroupPrivate, new TypeToken<ArrayList<modelRequestGroup>>() {
        }.getType());
        if (actualList != null) {
            for (modelRequestGroup requestGroup : actualList) {
                if (enumRefActionGroup == null || enumRefActionGroup.equals(requestGroup.getRefActionGroupSuivi()))
                    list.add(requestGroup);
            }
        }

        return list;
    }

    @androidx.annotation.Nullable
    public static modelGroup getModelGroupByRequest(@NonNull String idGroup, @Nullable enumRefActionGroupSuivi enumRefActionGroup) {
        modelGroup group = null;
        if (!getGroupByType(enumRefKeyCommon.All).isEmpty()) {
            for (modelRequestGroup requestGroup : getRequestGroup(enumRefActionGroup)) {
                if ((enumRefActionGroup == null && idGroup.equals(requestGroup.getIdGroup())) || (Objects.equals(requestGroup.getRefActionGroupSuivi(), enumRefActionGroup) && idGroup.equals(requestGroup.getIdGroup()))) {
                    for (modelGroup modelGroup : getGroupByType(enumRefKeyCommon.All)) {
                        if (idGroup.equals(modelGroup.getIdGroup())) {
                            group = modelGroup;
                            break;
                        }
                    }
                    break;
                }
            }
        }
        return group;
    }

    @androidx.annotation.Nullable
    public static modelRequestGroup getModelRequest(@NotNull String idGroup, @Nullable String idUser) {
        modelRequestGroup group = null;
        if (!getGroupByType(enumRefKeyCommon.All).isEmpty()) {
            for (modelRequestGroup requestGroup : getRequestGroup(null)) {
                if ((idUser == null && idGroup.equals(requestGroup.getIdGroup()))
                        || (idUser != null && idUser.equals(requestGroup.getIdUserRequest()) && idGroup.equals(requestGroup.getIdGroup()))) {
                    group = requestGroup;
                    break;
                }
            }

        }
        return group;
    }

    @NonNull
    public static ArrayList<modelGroup> getListModelGroupByRequest(enumRefActionGroupSuivi enumRefActionGroup) {
        ArrayList<modelGroup> group = new ArrayList<>();
        ArrayList<String> groupId = new ArrayList<>();
        if (!getGroupByType(enumRefKeyCommon.All).isEmpty()) {
            for (modelRequestGroup requestGroup : getRequestGroup(enumRefActionGroup)) {

                if (Objects.equals(requestGroup.getRefActionGroupSuivi(), enumRefActionGroup)) {
                    for (modelGroup modelGroup : getGroupByType(enumRefKeyCommon.All)) {
                        if (requestGroup.getIdGroup().equals(modelGroup.getIdGroup()) && !groupId.contains(requestGroup.getIdGroup())) {
                            group.add(modelGroup);
                            groupId.add(requestGroup.getIdGroup());
                        }
                    }
                }
            }
        }

        return group;
    }

    public static void setRequestGroup(ArrayList<modelRequestGroup> groupPrivate) {
        writeObjectFormatJSON(enumRefKeyCommon.requestGroupPrivate, groupPrivate, true);
    }

    /**
     * Replaces the request of the same group and the same user, or adds it if there is none: it was only added when
     * the whole list was empty.
     */
    public static void updateRequestGroup(@NonNull modelRequestGroup updateRequest) {
        fileLock.writeLock().lock();
        try {
            ArrayList<modelRequestGroup> requests = getRequestGroup(null);
            boolean replaced = false;
            for (int i = 0; i < requests.size(); i++) {
                final modelRequestGroup stored = requests.get(i);
                if (stored.getIdGroup() != null && stored.getIdUserRequest() != null
                        && stored.getIdGroup().equals(updateRequest.getIdGroup())
                        && stored.getIdUserRequest().equals(updateRequest.getIdUserRequest())) {
                    requests.set(i, updateRequest);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) requests.add(updateRequest);

            writeObjectFormatJSON(enumRefKeyCommon.requestGroupPrivate, requests, true);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /**
     * The very first start of a new installation: it will be asked for its master server after the introduction.
     * Called only while the introduction has never been read, so an older installation is never asked.
     */
    public static void markMasterServerPending() {
        fileLock.writeLock().lock();
        try {
            ModelSetting setting = readSetting();
            if (setting == null) setting = new ModelSetting();
            if (setting.isMasterServerPending()) return;
            setting.setMasterServerPending(true);
            writeObjectFormatJSON(enumRefKeyCommon.setting, setting, true);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /** Does this installation still have to choose its master server? */
    public static boolean isMasterServerPending() {
        final ModelSetting setting = readSettingCached();
        return setting != null && setting.isMasterServerPending();
    }

    /** Has this installation chosen a server of its own (master-server screen or settings)? See {@code ServerChoice}. */
    public static boolean hasChosenServer() {
        final ModelSetting setting = readSettingCached();
        return setting != null && com.project_t48.t8.settings.ServerChoice.chosen(setting.getUrlBase(),
                setting.getCustomServer());
    }

    /**
     * Must the master server be asked before any call? A new installation, or nobody signed in without a server of its
     * own (owner, 2026-11-22). See {@code ServerChoice#mustAskMaster}.
     */
    public static boolean mustAskMasterServer() {
        return com.project_t48.t8.settings.ServerChoice.mustAskMaster(isMasterServerPending(), hasChosenServer(),
                !getIdUserCurrent().isEmpty());
    }

    /**
     * The user confirmed a master server: it becomes the server of this installation ({@code custom} with its
     * address), with the id of the key it showed.
     *
     * @param url the address, as {@code ServerAddress} gives it ({@code https://host[:port]/})
     * @param kid the id of its signing key, or {@code null} when it showed none
     */
    public static void retainMasterServer(@NonNull String url, @androidx.annotation.Nullable String kid) {
        fileLock.writeLock().lock();
        try {
            ModelSetting setting = readSetting();
            if (setting == null) setting = new ModelSetting();
            setting.setUrlBase(enumUrlBase.custom);
            setting.setCustomServer(url);
            setting.setMasterServerKid(kid);
            setting.setMasterServerPending(false);
            writeObjectFormatJSON(enumRefKeyCommon.setting, setting, true);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /** The id of the signing key of the master server, as confirmed by the user; {@code null} when unknown. */
    @androidx.annotation.Nullable
    public static String getMasterServerKid() {
        final ModelSetting setting = readSettingCached();
        return setting != null ? setting.getMasterServerKid() : null;
    }

    public static void FirstEnregistrement(@androidx.annotation.Nullable Boolean FirstRead) {
        fileLock.writeLock().lock();
        try {
            ModelSetting setting = readSetting();
            if (setting == null) {
                setting = new ModelSetting();
            }
            if (FirstRead == null) {
                FirstRead = false;
            }
            setting.setFirstRead(FirstRead);
            writeObjectFormatJSON(enumRefKeyCommon.setting, setting, true);
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    public static void enregistrement(@NonNull Context context, @NonNull enumSetting key, @androidx.annotation.Nullable Object value) {
        // read, modify, write: without the lock, two settings changed together erased each other
        final boolean purge;
        fileLock.writeLock().lock();
        try {
            purge = enregistrementLocked(key, value);
        } finally {
            fileLock.writeLock().unlock();
        }
        // the purge touches the public disk: it does not have to hold the preferences lock
        if (purge) purgeGroupSuivi(context);
        // the theme or the ambiance changed: a bubble posed reads its look again (bug of 2026-12-01)
        com.project_t48.t8.bubble.BubbleTheme.settingSaved(key);
        // the wait between two tries to reach the server again applies from the next try
        if (key == enumSetting.reconnectDelay) com.project_t48.t8.settings.ReconnectDelay.apply();
    }

    /**
     * @return true if the new setting requires purging the kept media
     */
    private static boolean enregistrementLocked(@NonNull enumSetting key, @androidx.annotation.Nullable Object value) {
        // a fresh read, never the cache: the object is modified here
        ModelSetting setting = readSetting();
        if (setting == null) {
            setting = new ModelSetting();
            // the file is born of another setting: without this choice, the model's default boolean (dark) would be
            // read as an explicit choice
            setting.setThemeChoice(ThemeChoice.SYSTEM);
        }
        final boolean purge = SettingChange.apply(setting, key, value);
        writeObjectFormatJSON(enumRefKeyCommon.setting, setting, true);
        return purge;
    }

    /**
     * The local folder of a group's media, which {@link #purgeGroup} empties. Messages' media are no longer read
     * there: the chat displays them from the resource server (Glide, session token), without a copy on the phone.
     * This folder therefore only serves to clean what earlier versions left there.
     *
     * <p>This folder is private to the application. It used to be in the public gallery (DCIM): images of
     * conversations that must disappear after a delay stayed there, visible to any application allowed to read the
     * gallery, and backed up with it. No code writes there any more (downloading over FTP disappeared with T7);
     * {@link #purgeGroup} also cleans the old folder.
     *
     * @return {@code null} if the identifier cannot serve as a folder name
     */
    @androidx.annotation.Nullable
    public static File getGroupMediaDirectory(@androidx.annotation.Nullable String idGroup) {
        if (!isFolderName(idGroup)) return null;
        return new File(T8Context.getAppContext().getFilesDir(), GROUP_MEDIA_DIR + "/GroupId_" + idGroup);
    }

    private static boolean isFolderName(@androidx.annotation.Nullable String name) {
        return name != null && !name.isEmpty() && !name.contains("/") && !name.contains("\\")
                && !name.equals(".") && !name.equals("..");
    }

    /**
     * The old public folder of a group's media, which the purge still deletes.
     */
    @SuppressWarnings("deprecation")
    @androidx.annotation.Nullable
    private static File legacyGroupMediaDirectory(@androidx.annotation.Nullable String idGroup) {
        if (!isFolderName(idGroup)) return null;
        return new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
                + "/T8/GroupId_" + idGroup);
    }

    /**
     * The folder of the photos and videos taken in the application to be sent. They used to be written in the public
     * gallery (DCIM/Camera, Movies): they stayed there after the sending, visible to any application that reads the
     * gallery, even before the user had chosen to send them to a private group — and direct writing in these folders
     * fails under scoped storage, the sending then leaving with the path of a missing file.
     */
    @NonNull
    public static File getCaptureDirectory() {
        final File directory = new File(T8Context.getAppContext().getFilesDir(), CAPTURE_DIR);
        //noinspection ResultOfMethodCallIgnored
        directory.mkdirs();
        return directory;
    }

    /**
     * Deletes the captures older than the delay: a photo « prepared for the next sending » and never sent does not
     * stay indefinitely.
     */
    public static void purgeOldCaptures(long maxAgeMs) {
        final File[] files = getCaptureDirectory().listFiles();
        if (files == null) return;

        final long limit = System.currentTimeMillis() - maxAgeMs;
        for (File file : files) {
            if (file.isFile() && file.lastModified() < limit) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
    }

    /**
     * Erases the media and the file kept for each followed group.
     */
    public static void purgeGroupSuivi(@NonNull Context context) {
        ArrayList<modelRequestGroup> groupSuivis =
                (ArrayList<modelRequestGroup>) readObjectFromModel(enumRefKeyCommon.requestGroupPrivate, new TypeToken<ArrayList<modelRequestGroup>>() {
                }.getType());
        if (groupSuivis != null && !groupSuivis.isEmpty()) {
            for (modelRequestGroup groupSuivi : groupSuivis) {
                purgeGroup(context, groupSuivi.getIdGroup());
            }
        }
    }

    /**
     * Erases a group's media and the internal file that carries its identifier.
     */
    public static void purgeGroup(@NonNull Context context, @androidx.annotation.Nullable String idGroup) {
        final File directory = getGroupMediaDirectory(idGroup);
        if (directory == null) return;

        deleteDirectory(directory);
        // the old public folder: it may still contain images from before the move
        final File legacy = legacyGroupMediaDirectory(idGroup);
        if (legacy != null) deleteDirectory(legacy);
        try {
            context.deleteFile(idGroup);
        } catch (IllegalArgumentException ignored) {
            // an identifier that contains a path separator designates no internal file
        }
    }

    /**
     * Deletes a folder with its content. Each file is deleted, then the folder itself: the previous version went down
     * the tree without ever deleting anything.
     */
    public static void deleteDirectory(@NonNull File directoryToBeDeleted) {
        File[] allContents = directoryToBeDeleted.listFiles();
        if (allContents != null) {
            for (File file : allContents) {
                deleteDirectory(file);
            }
        }
        directoryToBeDeleted.delete();
    }

    /**
     * The chosen theme. Without a settings file, or if the user has chosen nothing, the application follows the
     * system; a file from before the choice keeps its old boolean as an explicit choice ({@link ThemeChoice}).
     */
    @androidx.annotation.NonNull
    public static ThemeChoice getThemeChoice() {
        ModelSetting setting = readSettingCached();
        return ModelSetting.themeChoiceOf(setting);
    }

    /** Shake to report a problem; the build's default without a readable setting. */
    public static boolean isShakeReport() {
        final ModelSetting setting = readSettingCached();
        return setting == null ? ModelSetting.SHAKE_REPORT_BY_DEFAULT : setting.isShakeReport();
    }

    /** Receive the weak alerts; yes without a readable setting. */
    public static boolean isWeakAlerts() {
        final ModelSetting setting = readSettingCached();
        return setting == null || setting.isWeakAlerts();
    }

    /** Share the text typed between the account's devices (defect D15); on without a readable setting. */
    public static boolean isShareDrafts() {
        final ModelSetting setting = readSettingCached();
        return setting == null || setting.isShareDrafts();
    }

    /** The weak kinds a page of the Alerts section declined; none without a readable setting. */
    @NonNull
    public static java.util.Set<String> getDeclinedAlerts() {
        final ModelSetting setting = readSettingCached();
        return setting == null ? java.util.Set.of() : setting.getDeclinedAlerts();
    }

    public static boolean isStartWebSocket() {
        ModelSetting setting = readSettingCached();
        if (setting != null) {
            return setting.isStartWebSocket();
        } else {
            return false;
        }
    }

    public static boolean getFirstRead() {
        ModelSetting setting = readSettingCached();
        if (setting != null) {
            return setting.isFirstRead();
        } else {
            return false;
        }
    }

    /**
     * The colour the user chose in the settings, or 0 when none was ever chosen: the v2 screens then take the T9
     * default of each mode (design/Look), the v1 screens the first colour of the palette ({@link #getColorTheme}).
     */
    public static int getChosenColorTheme() {
        final ModelSetting setting = readSettingCached();
        return setting != null ? setting.getColorTheme() : 0;
    }

    /**
     * The colour of the ambiance chosen for one mode (part 6, the couple): 0 for the T9 default, {@code null} while the
     * couple was never saved (design/AmbianceCouple then reads {@link #getChosenColorTheme}).
     */
    @androidx.annotation.Nullable
    public static Integer getAmbiance(boolean dark) {
        final ModelSetting setting = readSettingCached();
        if (setting == null) return null;
        return dark ? setting.getAmbianceDark() : setting.getAmbianceLight();
    }

    public static int getColorTheme() {
        ModelSetting setting = readSettingCached();
        if (setting != null && setting.getColorTheme() != 0) {
            return setting.getColorTheme();
        } else {
            return appContext().getResources().getIntArray(R.array.array_color_accent)[0];
        }
    }

    /** The wait between two tries to reach the server again, in seconds; 0 when nothing was chosen. */
    public static int getReconnectSeconds() {
        ModelSetting setting = readSettingCached();
        return setting == null ? 0 : setting.getReconnectSeconds();
    }

    public static int getTimeRefresh() {
        ModelSetting setting = readSettingCached();
        if (setting != null) {
            return setting.getTimeRefresh();
        } else {
            return 300;
        }
    }

    public static boolean getAutoTime() {
        ModelSetting setting = readSettingCached();
        if (setting != null) {
            return setting.isAutoTime();
        } else {
            return false;
        }
    }

    /**
     * The HTTPS address of the server chosen in the settings. The real-time stream derives from it in T7: the {@code
     * ws://} addresses held here separately were no longer read.
     */
    public static String getBaseUrl() {
        return ServerChoice.baseUrl(getServer(), getCustomServer(), enumUrlBase.byDefault());
    }

    /**
     * The server chosen in the settings; that of an installation that has chosen nothing if the file carries none.
     */
    @NonNull
    public static enumUrlBase getServer() {
        ModelSetting setting = readSettingCached();
        return setting != null && setting.getUrlBase() != null ? setting.getUrlBase() : enumUrlBase.byDefault();
    }

    /**
     * The address of the custom server, brought down to {@code https://host[:port]/}; empty if none is entered.
     */
    @NonNull
    public static String getCustomServer() {
        ModelSetting setting = readSettingCached();
        return setting != null && setting.getCustomServer() != null ? setting.getCustomServer() : "";
    }

    public static boolean getSon() {
        ModelSetting setting = readSettingCached();
        if (setting != null) {
            return setting.isSon();
        } else {
            return false;
        }
    }


    @NonNull
    public static String getIdUserCurrent() {
        String idUser = idUserCache;
        if (idUser != null) return idUser;

        // loaded under the read lock, like the settings: a write invalidates afterwards
        fileLock.readLock().lock();
        try {
            idUser = idUserCache;
            if (idUser == null) {
                idUser = (String) readObjectFromModel(enumRefKeyCommon.idUserCurrent, new TypeToken<String>() {
                }.getType());
                if (idUser == null) return "";
                idUserCache = idUser;
            }
            return idUser;
        } finally {
            fileLock.readLock().unlock();
        }
    }

    public static void setIdUserCurrent(String id) {
        writeObjectFormatJSON(enumRefKeyCommon.idUserCurrent, id, true);

    }

    /**
     * « Taille d'importation »: how many messages of a group are read at a time, at its opening and at each scroll to
     * the top (owner, 2026-12-06: « une vraie pagination »); 5 to 100, as the slider of the settings. A wish only: each
     * HiF caps it at its own « Messages par page » (HiF 2.0.0-beta-98; owner, 2026-12-06: « Le garder plafonné »).
     */
    public static int getSizeImport() {

        ModelSetting setting = readSettingCached();

        if (setting == null || setting.getSizeImport() == 0) {
            return 45;
        } else {
            return Math.max(5, Math.min(100, setting.getSizeImport()));
        }
    }

    @NonNull
    public static Boolean getCompressImage() {
        ModelSetting setting = readSettingCached();
        if (setting != null) {
            return setting.isCompressImage();
        } else {
            return false;
        }
    }

    /**
     * Tints the view's background with the accent colour the user has chosen in the settings.
     *
     * <p>It is the only tint the theme cannot carry: it changes from one user to another, whereas {@code values/} and
     * {@code values-night/} only describe light and dark. The theme's tints are in the resources
     * ({@code @color/t8_surface}, {@code backgroundTint}).
     */
    public static void tintAccent(@NonNull View view) {
        view.setBackgroundTintList(ColorStateList.valueOf(getColorTheme()));
    }

    /**
     * Generates the installation identifiers that are missing, or whose content is empty.
     */
    private static void setIdGenerate() {

        ArrayList<enumRefKeyCommon> nameId = new ArrayList<>();
        nameId.add(enumRefKeyCommon.idUniqueGenerate);
        nameId.add(enumRefKeyCommon.idUniqueGenerateToFile);
        nameId.forEach((name) -> {

            modelIdUniqueGenerate generate = (modelIdUniqueGenerate) readObjectFromModel(name, new TypeToken<modelIdUniqueGenerate>() {
            }.getType());
            if (generate == null || generate.getIdentifier() == null || generate.getIdentifier().isEmpty()) {
                generate = new modelIdUniqueGenerate();
                generate.setIdentifier(fonctionIdUtil.generate(enumLength.idLong));
                writeObjectFormatJSON(name, generate, true);
            }
        });

    }

    /**
     * The installation identifier, generated at the first request. The test was inverted: a valid identifier was
     * regenerated at each call, and an empty one never.
     */
    public static String getIdGenerate() {
        fileLock.writeLock().lock();
        try {
            modelIdUniqueGenerate generate = (modelIdUniqueGenerate) readObjectFromModel(enumRefKeyCommon.idUniqueGenerate, new TypeToken<modelIdUniqueGenerate>() {
            }.getType());
            if (generate == null || generate.getIdentifier() == null || generate.getIdentifier().isEmpty()) {
                setIdGenerate();
                generate = (modelIdUniqueGenerate) readObjectFromModel(enumRefKeyCommon.idUniqueGenerate, new TypeToken<modelIdUniqueGenerate>() {
                }.getType());
            }
            if (generate != null && generate.getIdentifier() != null && !generate.getIdentifier().isEmpty()) {
                return generate.getIdentifier();
            }

            // the disk refuses the writing: an identifier stable for the time of the session is better than a
            // different one at each connection
            if (idGenerateFallback == null) idGenerateFallback = fonctionIdUtil.generate(enumLength.idLong);
            return idGenerateFallback;
        } finally {
            fileLock.writeLock().unlock();
        }
    }
}
