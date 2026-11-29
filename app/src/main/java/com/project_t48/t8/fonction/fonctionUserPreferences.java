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
import com.project_t48.t8.session.GroupForgetting;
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
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import androidx.annotation.Nullable;

public class fonctionUserPreferences {

    private static final String TAG = "fonctionUserPreferences";

    /**
     * Le contexte de l'application, lu à l'usage : figé dans un champ statique, il restait nul pour
     * toujours si la classe était chargée avant {@code Application.onCreate}.
     */
    private static Context appContext() {
        return T8Context.getAppContext();
    }

    private static final Gson GSON = new Gson();

    /**
     * Un seul verrou pour tous les fichiers : les lectures se partagent, les écritures — et toute
     * séquence lire-modifier-écrire — passent une à une. Sans lui, deux fils qui modifiaient la même
     * liste de groupes s'écrasaient l'un l'autre, et un lecteur pouvait tomber sur un fichier tronqué.
     */
    private static final ReentrantReadWriteLock fileLock = new ReentrantReadWriteLock();

    /**
     * Les réglages et l'identifiant courant sont lus à chaque affichage : on garde leur dernière
     * lecture, que toute écriture du fichier invalide. Seuls des objets que personne ne modifie sont
     * gardés ici — {@code enregistrement} repart toujours d'une lecture fraîche.
     */
    private static volatile ModelSetting settingCache;
    private static volatile String idUserCache;

    /**
     * L'identifiant d'installation quand le disque refuse de le garder : stable pour la session.
     */
    private static volatile String idGenerateFallback;

    /**
     * Les fichiers qui portent des secrets : la clé privée du flux et les clés de chaque groupe.
     * Ils sont chiffrés par le Keystore ({@link fonctionSecretCipher}) avant d'être écrits.
     */
    private static final EnumSet<enumRefKeyCommon> SECRET_KEYS =
            EnumSet.copyOf(enumRefKeyCommon.keysOf(enumRefKeyCommon.Scope.SECRET));

    /**
     * Le dossier du stockage privé où d'anciennes versions copiaient les médias des groupes
     * ({@code T8/GroupId_<id>}).
     */
    public static final String GROUP_MEDIA_DIR = "T8";

    /**
     * Le dossier du stockage privé des photos et vidéos prises dans l'application pour être envoyées.
     */
    public static final String CAPTURE_DIR = "T8_capture";

    /**
     * Le dossier du cache des images réduites avant leur dépôt.
     */
    public static final String RESIZE_DIR = "T8_Resize";

    /**
     * Le JSON en clair des secrets, gardé en mémoire pour la durée du processus : le disque ne sert
     * qu'à les retrouver au lancement suivant, et rien n'est déchiffré à chaque lecture. C'est aussi
     * ce qui permet de travailler si le Keystore refuse d'écrire — le secret n'est alors jamais
     * posé en clair sur le disque, il disparaît avec le processus.
     */
    private static final ConcurrentHashMap<enumRefKeyCommon, String> secretMemory = new ConcurrentHashMap<>();

    /**
     * Remise à zéro : efface les jetons de session de T7, les secrets du flux, les données du compte
     * ({@link AccountData}) et la session de chat tenue en mémoire (profils, avatars, signalements du compte
     * quitté). Sert au {@code cleanAndReboot}, quand le serveur ne connaît plus l'utilisateur courant : ses
     * groupes, son profil et ses envois en attente ne servent plus à personne. Les réglages restent.
     */
    public static void removeAllPreferences(Context context) {
        // les jetons de T7 (session et appareil) et les clés du flux ne survivent pas à une remise à
        // zéro : sans eux, la sauvegarde d'un compte quitté ne servirait à personne
        sessionStorageAndroid.clear(context);
        purgeSecrets();
        T8Context.session().clear();
        AccountDataPurge.run(context, true);
    }

    /**
     * Efface les fichiers de données du compte courant ({@link AccountData#keysToErase()}) et oublie son
     * identifiant. Les réglages, les identifiants d'installation et les catalogues ne sont pas touchés.
     *
     * <p>Rapide (quelques petits fichiers) et sans attente : elle s'exécute avant que l'écran suivant ne
     * s'affiche, pour que le prochain compte ne trouve rien de l'ancien. Le reste du ménage — dossiers de
     * médias, caches — est de {@link AccountDataPurge}, hors du fil d'affichage.
     */
    public static void purgeAccountFiles() {
        fileLock.writeLock().lock();
        try {
            for (enumRefKeyCommon key : AccountData.keysToErase()) {
                secretMemory.remove(key);
                final File file = fileOf(key);
                file.delete();
                new File(file.getPath() + ".tmp").delete();
            }
            idUserCache = null;
        } finally {
            fileLock.writeLock().unlock();
        }
    }

    /**
     * Les identifiants des groupes que le compte courant connaît, d'après ses listes et ses demandes :
     * de quoi retrouver les dossiers de médias à nettoyer avant d'effacer ces listes.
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
     * Efface la clé privée du flux et les clés des groupes, sur le disque comme en mémoire.
     * Appelée à la déconnexion et à la remise à zéro.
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
     * Chiffre les secrets qu'une version précédente a écrits en clair. Appelée au lancement ; la
     * lecture accepte de toute façon un fichier encore en clair, la migration n'est qu'un rattrapage.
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
     * Écrit l'objet en JSON. Le fichier est remplacé d'un bloc : l'écriture se fait dans un fichier
     * voisin, renommé ensuite — un arrêt en cours d'écriture laisse l'ancien contenu, jamais un
     * fichier à moitié écrit.
     *
     * <p>Les fichiers de secrets sont chiffrés ; écrire {@code null} sur l'un d'eux le supprime.
     *
     * @param removeOldData conservé pour les appelants : l'ancien contenu est toujours remplacé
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
     * Écrit le texte dans le fichier temporaire et force son écriture sur le disque avant qu'on le
     * renomme. Sans {@code fsync}, après une coupure de courant le renommage pouvait être appliqué alors
     * que les données ne l'étaient pas : le fichier relu était vide, lu comme « absent », et les
     * réglages, les groupes ou la clé du flux repartaient de zéro sans un message.
     *
     * @return faux si l'écriture a échoué ; le fichier temporaire est alors supprimé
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
     * Pose le fichier temporaire à la place du fichier définitif, d'un bloc.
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
     * Écrit un secret chiffré. Si le Keystore refuse, l'ancien fichier est supprimé plutôt que
     * laissé à une valeur périmée, et rien n'est écrit en clair. À appeler sous le verrou.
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
     * Lit l'objet, ou {@code null} si le fichier est absent, illisible ou corrompu : un contenu
     * qu'on ne sait pas relire vaut une absence, l'application repart alors de la valeur par défaut.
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
     * Le JSON en clair d'un secret : la mémoire d'abord, puis le disque. Un fichier encore en clair
     * (version précédente) est lu tel quel ; un fichier chiffré illisible — clé perdue, fichier venu
     * d'un autre appareil — vaut une absence.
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
     * Les réglages lus une fois, relus après chaque écriture. Ne pas modifier l'objet rendu.
     */
    @androidx.annotation.Nullable
    private static ModelSetting readSettingCached() {
        ModelSetting setting = settingCache;
        if (setting != null) return setting;

        // chargé sous le verrou de lecture : une écriture ne peut pas passer entre la lecture du
        // fichier et la mise en cache, elle invalide forcément après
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
     * Applique une modification de profil reçue du flux : le nom, la signature et l'adresse de la
     * photo vivent dans le profil en mémoire, la lecture du 13e cercle dans les données conservées de
     * l'utilisateur.
     *
     * <p>Le profil en mémoire seulement : appelée depuis un rappel du flux, cette méthode ne doit
     * rien demander au serveur ni attendre.
     *
     * @param session la session de chat qui garde les profils et les avatars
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
                // L'avatar rangé en mémoire est celui de l'ancienne photo, ou l'image « introuvable » que
                // l'écran a posée faute de photo : oublié, il est retéléchargé à l'affichage suivant, depuis
                // la nouvelle adresse. Le cache disque de Glide est clé par adresse : rien à purger tant
                // que l'adresse change, comme au premier dépôt ; un futur changement de photo devra donc
                // déposer sous un autre nom de fichier, sans quoi Glide resservirait l'ancienne image.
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
    public static com.project_t48.t8.session.GroupKeys.Merge setCommonKey(
            @androidx.annotation.Nullable ArrayList<modelKeyGroupUser> keyGroupUsers) {
        if (keyGroupUsers == null) return null;

        fileLock.writeLock().lock();
        try {
            final com.project_t48.t8.session.GroupKeys.Merge merge = com.project_t48.t8.session.GroupKeys.merged(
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

    /** The move kept during a change of server, {@code null} for none (identity.MigrationFlow). */
    @androidx.annotation.Nullable
    public static com.project_t48.t8.identity.PendingMove getIdentityMove() {
        return (com.project_t48.t8.identity.PendingMove) readObjectFromModel(enumRefKeyCommon.identityMove,
                new TypeToken<com.project_t48.t8.identity.PendingMove>() {
                }.getType());
    }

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

    /** What the master gave of the identity at the last login by password; {@code null} without a file. */
    @androidx.annotation.Nullable
    public static com.project_t48.t8.identity.KeptIdentity getIdentityKept() {
        return (com.project_t48.t8.identity.KeptIdentity) readObjectFromModel(enumRefKeyCommon.identityKept,
                new TypeToken<com.project_t48.t8.identity.KeptIdentity>() {
                }.getType());
    }

    /** Keeps it, encrypted, or forgets it ({@code null}). */
    public static void setIdentityKept(@androidx.annotation.Nullable com.project_t48.t8.identity.KeptIdentity kept) {
        writeObjectFormatJSON(enumRefKeyCommon.identityKept, kept, true);
    }

    /** The seed of the identity's device key, base64url; {@code null} without one. */
    @androidx.annotation.Nullable
    public static String getIdentityDevice() {
        return (String) readObjectFromModel(enumRefKeyCommon.identityDevice, new TypeToken<String>() {
        }.getType());
    }

    public static void setIdentityDevice(@androidx.annotation.Nullable String seed) {
        writeObjectFormatJSON(enumRefKeyCommon.identityDevice, seed, true);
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

    /** Keeps the move, or forgets it ({@code null}: the file then reads as no move). */
    public static void setIdentityMove(@androidx.annotation.Nullable com.project_t48.t8.identity.PendingMove move) {
        writeObjectFormatJSON(enumRefKeyCommon.identityMove, move, true);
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

    /** The instances the account visited; {@code null} without a file. */
    @androidx.annotation.Nullable
    @SuppressWarnings("unchecked")
    public static ArrayList<com.project_t48.t8.identity.KnownInstance> getInstances() {
        return (ArrayList<com.project_t48.t8.identity.KnownInstance>) readObjectFromModel(enumRefKeyCommon.instances,
                new TypeToken<ArrayList<com.project_t48.t8.identity.KnownInstance>>() {
                }.getType());
    }

    /** Writes the instances visited; an empty list removes the file. */
    public static void setInstances(@NonNull java.util.List<com.project_t48.t8.identity.KnownInstance> instances) {
        writeObjectFormatJSON(enumRefKeyCommon.instances, instances.isEmpty() ? null : new ArrayList<>(instances), false);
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

    /** The Alerts section's file; {@code null} without one. */
    @androidx.annotation.Nullable
    public static com.project_t48.t8.alerts.AlertInbox.Content getAlertInbox() {
        return (com.project_t48.t8.alerts.AlertInbox.Content) readObjectFromModel(enumRefKeyCommon.alertInbox,
                com.project_t48.t8.alerts.AlertInbox.Content.class);
    }

    /** Writes the Alerts section, encrypted. */
    public static void setAlertInbox(@NonNull com.project_t48.t8.alerts.AlertInbox.Content content) {
        writeObjectFormatJSON(enumRefKeyCommon.alertInbox, content, true);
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
        // la version de l'APK, déclarée dans build.gradle : plus de seconde copie dans les ressources
        return com.project_t48.t8.BuildConfig.VERSION_NAME;
    }

    @NonNull
    public static Float getPoints() {
        Float points = (Float) readObjectFromModel(enumRefKeyCommon.pointsUserCurrent, new TypeToken<Float>() {
        }.getType());
        if (points == null) points = 0F;
        return points;
    }

    public static void setPoints(Float points) {
        writeObjectFormatJSON(enumRefKeyCommon.pointsUserCurrent, points, true);
    }

    /**
     * Les droits de cercle du compte, tels que HiF les a calculés ; {@code null} tant qu'il ne les a pas rendus.
     */
    @androidx.annotation.Nullable
    public static modelCircleRights getCircleRights() {
        return (modelCircleRights) readObjectFromModel(enumRefKeyCommon.circleRights, new TypeToken<modelCircleRights>() {
        }.getType());
    }

    public static void setCircleRights(@NonNull modelCircleRights rights) {
        writeObjectFormatJSON(enumRefKeyCommon.circleRights, rights, true);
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
     * Conserve la liste de groupes d'un type.
     *
     * <p>Pour la liste générale ({@code All}) la liste donnée s'ajoute à ce qui est conservé : un
     * groupe connu est remplacé, un groupe nouveau ajouté, aucun n'est retiré. Pour les autres
     * types elle remplace la liste conservée — l'ancienne version ignorait {@code groups} et
     * réécrivait l'ancien contenu, ce qui laissait vides les listes par type.
     *
     * <p>La liste de l'appelant n'est jamais modifiée.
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
     * Lit la liste d'un type, la fait modifier, et la réécrit — le tout sous le verrou d'écriture.
     *
     * <p>Chaque lecture et chaque écriture prenait le verrou séparément, pas leur enchaînement : si
     * l'écran et le flux modifiaient la même liste en même temps, l'une des deux écritures était perdue.
     * Le verrou est réentrant, {@code change} peut donc appeler les autres méthodes de cette classe.
     *
     * @param change reçoit la liste conservée (une copie, modifiable) et la rend modifiée ; {@code null}
     *               si rien n'est à écrire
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
     * Oublie un groupe que son créateur a supprimé : il sort des listes de groupes, ses demandes
     * d'adhésion et sa clé sont effacées. Ce que le serveur ne dit plus ne doit pas revenir à l'écran au
     * prochain démarrage, ni être réinscrit à la prochaine reconnexion.
     *
     * <p>Le tout se fait sous le verrou d'écriture, et seules les listes qui contenaient le groupe sont
     * réécrites. Les médias du dossier local sont à part ({@link #purgeGroup}) : ils se nettoient hors du
     * fil du flux.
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
    @NonNull
    public static ArrayList<modelCircle> getCircleAll() {
        ArrayList<modelCircle> modelCircles = (ArrayList<modelCircle>) readObjectFromModel(enumRefKeyCommon.Circle, new TypeToken<ArrayList<modelCircle>>() {
        }.getType());
        if (modelCircles == null) modelCircles = new ArrayList<>();
        return modelCircles;
    }

    public static void setCircleAll(ArrayList<modelCircle> circles) {
        writeObjectFormatJSON(enumRefKeyCommon.Circle, circles, true);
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
     * Remplace la demande du même groupe et du même utilisateur, ou l'ajoute s'il n'y en a pas : elle
     * n'était ajoutée que lorsque la liste entière était vide.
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
        // lire, modifier, écrire : sans le verrou, deux réglages changés ensemble s'effaçaient
        final boolean purge;
        fileLock.writeLock().lock();
        try {
            purge = enregistrementLocked(key, value);
        } finally {
            fileLock.writeLock().unlock();
        }
        // la purge touche au disque public : elle n'a pas à tenir le verrou des préférences
        if (purge) purgeGroupSuivi(context);
    }

    /**
     * @return vrai si le nouveau réglage impose de purger les médias conservés
     */
    private static boolean enregistrementLocked(@NonNull enumSetting key, @androidx.annotation.Nullable Object value) {
        // une lecture fraîche, jamais le cache : l'objet est modifié ici
        ModelSetting setting = readSetting();
        if (setting == null) {
            setting = new ModelSetting();
            // le fichier naît d'un autre réglage : sans ce choix, le booléen par défaut du modèle (sombre)
            // serait lu comme un choix explicite
            setting.setThemeChoice(ThemeChoice.SYSTEM);
        }
        final boolean purge = SettingChange.apply(setting, key, value);
        writeObjectFormatJSON(enumRefKeyCommon.setting, setting, true);
        return purge;
    }

    /**
     * Le dossier local des médias d'un groupe, que {@link #purgeGroup} vide. Les médias des messages
     * ne s'y lisent plus : le chat les affiche depuis le serveur de ressources (Glide, jeton de session),
     * sans copie sur le téléphone. Ce dossier ne sert donc qu'à nettoyer ce que des versions
     * précédentes y ont laissé.
     *
     * <p>Ce dossier est privé à l'application. Il était dans la galerie publique (DCIM) : les images de
     * conversations qui doivent disparaître après un délai y restaient visibles de toute application
     * autorisée à lire la galerie, et sauvegardées avec elle. Aucun code n'y écrit plus (le
     * téléchargement par FTP a disparu avec T7) ; {@link #purgeGroup} nettoie aussi l'ancien dossier.
     *
     * @return {@code null} si l'identifiant ne peut pas servir de nom de dossier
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
     * L'ancien dossier public des médias d'un groupe, que la purge supprime encore.
     */
    @SuppressWarnings("deprecation")
    @androidx.annotation.Nullable
    private static File legacyGroupMediaDirectory(@androidx.annotation.Nullable String idGroup) {
        if (!isFolderName(idGroup)) return null;
        return new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
                + "/T8/GroupId_" + idGroup);
    }

    /**
     * Le dossier des photos et des vidéos prises dans l'application pour être envoyées. Elles
     * s'écrivaient dans la galerie publique (DCIM/Camera, Movies) : elles y restaient après l'envoi,
     * visibles de toute application qui lit la galerie, avant même que l'utilisateur ait choisi de les
     * envoyer à un groupe privé — et l'écriture directe dans ces dossiers échoue sous le stockage
     * cloisonné, l'envoi partant alors avec le chemin d'un fichier absent.
     */
    @NonNull
    public static File getCaptureDirectory() {
        final File directory = new File(T8Context.getAppContext().getFilesDir(), CAPTURE_DIR);
        //noinspection ResultOfMethodCallIgnored
        directory.mkdirs();
        return directory;
    }

    /**
     * Supprime les prises de vue plus vieilles que le délai : une photo « préparée pour le prochain
     * envoi » et jamais envoyée ne reste pas indéfiniment.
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
     * Efface les médias et le fichier conservés pour chaque groupe suivi.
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
     * Efface les médias d'un groupe et le fichier interne qui porte son identifiant.
     */
    public static void purgeGroup(@NonNull Context context, @androidx.annotation.Nullable String idGroup) {
        final File directory = getGroupMediaDirectory(idGroup);
        if (directory == null) return;

        deleteDirectory(directory);
        // l'ancien dossier public : il peut encore contenir des images d'avant le déplacement
        final File legacy = legacyGroupMediaDirectory(idGroup);
        if (legacy != null) deleteDirectory(legacy);
        try {
            context.deleteFile(idGroup);
        } catch (IllegalArgumentException ignored) {
            // un identifiant qui contient un séparateur de chemin ne désigne aucun fichier interne
        }
    }

    /**
     * Supprime un dossier avec son contenu. Chaque fichier est supprimé, puis le dossier lui-même :
     * la version précédente descendait dans l'arborescence sans jamais rien supprimer.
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
     * Le thème choisi. Sans fichier de réglages, ou si l'utilisateur n'a rien choisi, l'application suit le
     * système ; un fichier d'avant le choix garde son ancien booléen comme choix explicite
     * ({@link ThemeChoice}).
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

    /** Recevoir les alertes faibles ; oui sans réglage lisible. */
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

    public static int getColorTheme() {
        ModelSetting setting = readSettingCached();
        if (setting != null && setting.getColorTheme() != 0) {
            return setting.getColorTheme();
        } else {
            return appContext().getResources().getIntArray(R.array.array_color_accent)[0];
        }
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
     * L'adresse HTTPS du serveur choisi dans les réglages. Le flux temps réel en dérive dans T7 :
     * les adresses {@code ws://} tenues ici à part n'étaient plus lues.
     */
    public static String getBaseUrl() {
        return ServerChoice.baseUrl(getServer(), getCustomServer(), enumUrlBase.byDefault());
    }

    /**
     * Le serveur choisi dans les réglages ; celui d'une installation qui n'a rien choisi si le fichier n'en porte pas.
     */
    @NonNull
    public static enumUrlBase getServer() {
        ModelSetting setting = readSettingCached();
        return setting != null && setting.getUrlBase() != null ? setting.getUrlBase() : enumUrlBase.byDefault();
    }

    /**
     * L'adresse du serveur personnalisé, ramenée à {@code https://hôte[:port]/} ; vide si aucune n'est saisie.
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

    public static boolean getReselect() {
        ModelSetting setting = readSettingCached();
        if (setting != null) {
            return setting.isReselect();
        } else {
            return false;
        }
    }

    @NonNull
    public static String getIdUserCurrent() {
        String idUser = idUserCache;
        if (idUser != null) return idUser;

        // chargé sous le verrou de lecture, comme les réglages : une écriture invalide après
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

    public static int getSizeImport() {

        ModelSetting setting = readSettingCached();

        if (setting == null || setting.getSizeImport() == 0) {
            return 45;
        } else {
            return setting.getSizeImport();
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
     * Teinte le fond de la vue de la couleur d'accent que l'utilisateur a choisie dans les réglages.
     *
     * <p>C'est la seule teinte que le thème ne peut pas porter : elle change d'un utilisateur à l'autre,
     * alors que {@code values/} et {@code values-night/} ne décrivent que le clair et le sombre. Les
     * teintes du thème sont dans les ressources ({@code @color/t8_surface}, {@code backgroundTint}).
     */
    public static void tintAccent(@NonNull View view) {
        view.setBackgroundTintList(ColorStateList.valueOf(getColorTheme()));
    }

    /**
     * Génère les identifiants d'installation qui manquent, ou dont le contenu est vide.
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
     * L'identifiant d'installation, généré à la première demande. Le test était inversé : un
     * identifiant valide était régénéré à chaque appel, et un identifiant vide jamais.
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

            // le disque refuse l'écriture : un identifiant stable le temps de la session vaut mieux
            // qu'un identifiant différent à chaque connexion
            if (idGenerateFallback == null) idGenerateFallback = fonctionIdUtil.generate(enumLength.idLong);
            return idGenerateFallback;
        } finally {
            fileLock.writeLock().unlock();
        }
    }
}
