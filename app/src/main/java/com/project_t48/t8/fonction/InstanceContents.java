package com.project_t48.t8.fonction;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumGroupContent;

import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The contents the HiF switched off for everyone (HiF beta-32, owner 2026-11-14; T7 {@code server().disabledContents()}),
 * read at each start and kept for the next one. The contents of a group already come switched off in its
 * {@code forbiddenContent}; this is for what lives outside a group: the map ({@code location}) and what leads to it.
 * Nothing known yet means everything offered, as on a HiF older than beta-32; HiF refuses anyway what it switched off.
 *
 * <p>Read at the start only, the switch could go stale: an administrator who switches the map off while T8 runs, or a
 * start whose read failed (T7 keeps the last known value). Every map route of HiF then answers {@code disabled}
 * ({@link #REASON_DISABLED}); {@link #mapRefused} takes that answer as the new state, so T8 stops offering the map at
 * once instead of offering it again and again (owner, 2026-12-01: « Le système ne devrait pas proposer la localisation
 * si HiF ne le permet pas »). A favourite instance's switch is not read at the start: its groups carry it in their
 * {@code forbiddenContent}, and its {@code disabled} answers are kept for this run ({@link #mapOffered(Context, String)}).
 *
 * <p>Logcat: {@code T8Location}.
 */
public final class InstanceContents {

    /** HiF's refusal of a map route while the map is switched off. */
    public static final String REASON_DISABLED = "disabled";

    /** The Logcat tag of the localisation chain (HiF BUGS-2026-12-01.md §2). */
    public static final String TAG = "T8Location";

    private static final String FILE = "hif_instance";
    private static final String KEY = "disabledContent";
    private static final String KEY_MESH = "meshState";
    /** The state of the main server's ephemeral groups as its card says it (HiF beta-106): « on » when unknown. */
    private static volatile String meshState;
    private static final String KEY_CONVERSATIONS = "conversationState";
    /** The state of the main server's conversations between two accounts (HiF beta-110): « disabled » when unknown. */
    private static volatile String conversationState;

    private static final String KEY_VOICE = "voiceNoteSeconds";
    /** The longest voice note the main (master) server sets (HiF beta-131); 0 until read. */
    private static volatile int voiceNoteSeconds;

    private static volatile EnumSet<enumGroupContent> disabled;
    /** The favourite instances whose map answered {@code disabled} during this run (their address). */
    private static final Set<String> MAP_OFF_ELSEWHERE = ConcurrentHashMap.newKeySet();

    private InstanceContents() {
    }

    /** Keeps what the HiF switched off, for this run and the next starts. */
    public static void remember(@NonNull Context context, @NonNull Set<enumGroupContent> off) {
        final EnumSet<enumGroupContent> kept = EnumSet.noneOf(enumGroupContent.class);
        kept.addAll(off);
        disabled = kept;
        prefs(context).edit().putString(KEY, enumGroupContent.join(kept)).apply();
        Log.i(TAG, "contenus coupés par le serveur principal (lus au démarrage) : " + describe(kept)
                + (kept.contains(enumGroupContent.location) ? " — la carte et la localisation ne sont pas proposées" : ""));
    }

    /**
     * Keeps the state of the main server's ephemeral groups (HiF beta-106, owner 2026-12-07): {@code on}, or why a new
     * group or member is refused now — {@code disabled} (switched off by its administration: the entry is hidden),
     * {@code port} (its relay port is not open or not available), {@code relay} (the relay cannot be reached).
     */
    public static void rememberMesh(@NonNull Context context, @NonNull String state) {
        meshState = state;
        prefs(context).edit().putString(KEY_MESH, state).apply();
        Log.i(TAG, "groupes éphémères du serveur principal (lus au démarrage) : " + state
                + ("disabled".equals(state) ? " — coupés par l'administration, l'entrée est cachée" : ""));
    }

    /** The state of the main server's ephemeral groups, as last read: {@code on} when never read. */
    @NonNull
    public static String meshState(@NonNull Context context) {
        String known = meshState;
        if (known == null) {
            known = prefs(context).getString(KEY_MESH, "on");
            meshState = known;
        }
        return known;
    }

    /** Does the main server offer the ephemeral groups at all (not switched off by its administration)? */
    public static boolean meshOffered(@NonNull Context context) {
        return !"disabled".equals(meshState(context));
    }

    /**
     * Keeps the state of the main server's conversations between two accounts (HiF beta-110, CONVERSATIONS.md):
     * {@code on}, or {@code disabled} (switched off by its administration, or a HiF that does not know them).
     */
    public static void rememberConversations(@NonNull Context context, @NonNull String state) {
        conversationState = state;
        prefs(context).edit().putString(KEY_CONVERSATIONS, state).apply();
        Log.i(TAG, "conversations à deux du serveur principal (lues au démarrage) : " + state
                + ("on".equals(state) ? "" : " — « Écrire » est caché"));
    }

    /**
     * Keeps the longest voice note the main (master) server sets for its accounts (HiF beta-131, FORMATS.md step 3,
     * owner 2026-12-14: « fixée par le HiF master »).
     */
    public static void rememberVoiceNote(@NonNull Context context, int seconds) {
        voiceNoteSeconds = seconds;
        prefs(context).edit().putInt(KEY_VOICE, seconds).apply();
        Log.i(TAG, "note vocale la plus longue fixée par le serveur principal (lue au démarrage) : " + seconds + " s");
    }

    /** The longest voice note of the master, as last read: five minutes when never read. */
    public static int voiceNoteSeconds(@NonNull Context context) {
        int known = voiceNoteSeconds;
        if (known <= 0) {
            known = prefs(context).getInt(KEY_VOICE, com.projectt48.T7.records.instanceContents.VOICE_NOTE_SECONDS);
            voiceNoteSeconds = known;
        }
        return known;
    }

    private static final String KEY_LOOP = "shortLoopSeconds";
    private static final String KEY_SLIDE = "slideSeconds";
    private static volatile int shortLoopSeconds;
    private static volatile int slideSeconds;

    /**
     * Keeps the longest short loop and the longest a slideshow photo stays, as the main (master) server sets them
     * (HiF beta-133, owner's rule of 2026-12-14: 3 to 6 s and 4 to 8 s).
     */
    public static void rememberMediaFormatSeconds(@NonNull Context context, int loopSeconds, int slide) {
        shortLoopSeconds = loopSeconds;
        slideSeconds = slide;
        prefs(context).edit().putInt(KEY_LOOP, loopSeconds).putInt(KEY_SLIDE, slide).apply();
        Log.i(TAG, "boucle courte la plus longue : " + loopSeconds + " s, photo de diaporama : " + slide
                + " s (serveur principal, lu au démarrage)");
    }

    /** The longest short loop of the master, as last read: six seconds when never read. */
    public static int shortLoopSeconds(@NonNull Context context) {
        int known = shortLoopSeconds;
        if (known <= 0) {
            known = prefs(context).getInt(KEY_LOOP, com.projectt48.T7.records.instanceContents.SHORT_LOOP_SECONDS);
            shortLoopSeconds = known;
        }
        return known;
    }

    /** The longest a slideshow photo stays for the master, as last read: eight seconds when never read. */
    public static int slideSeconds(@NonNull Context context) {
        int known = slideSeconds;
        if (known <= 0) {
            known = prefs(context).getInt(KEY_SLIDE, com.projectt48.T7.records.instanceContents.SLIDE_SECONDS);
            slideSeconds = known;
        }
        return known;
    }

    /** Does the main server offer the conversations between two accounts? No when never read. */
    public static boolean conversationsOffered(@NonNull Context context) {
        String known = conversationState;
        if (known == null) {
            known = prefs(context).getString(KEY_CONVERSATIONS, "disabled");
            conversationState = known;
        }
        return "on".equals(known);
    }

    /** Does the HiF offer this kind of content? */
    public static boolean offers(@NonNull Context context, @NonNull enumGroupContent kind) {
        return !load(context).contains(kind);
    }

    /** Does the HiF offer the map: the places of the groups, « autour de moi », the map itself? */
    public static boolean mapOffered(@NonNull Context context) {
        return offers(context, enumGroupContent.location);
    }

    /**
     * Does the server of this address offer the map? The main server ({@code ""}) as read at the start, corrected by
     * its {@code disabled} answers; a favourite instance unless it answered {@code disabled} during this run.
     */
    public static boolean mapOffered(@NonNull Context context, @Nullable String server) {
        return server == null || server.isEmpty() ? mapOffered(context) : !MAP_OFF_ELSEWHERE.contains(server);
    }

    /**
     * A map route of the server of this address answered {@link #REASON_DISABLED}: its map is switched off now. For the
     * main server the state is kept as if read at the start (the map gone, the locations and the events go with it, as
     * HiF's {@code InstanceContent.disabled}); the next start reads it again from HiF.
     *
     * @param route the call that heard it, for the log
     */
    public static void mapRefused(@NonNull Context context, @Nullable String server, @NonNull String route) {
        if (server == null || server.isEmpty()) {
            final EnumSet<enumGroupContent> known = load(context);
            if (known.contains(enumGroupContent.location)) return;
            final EnumSet<enumGroupContent> now = withMapOff(known);
            disabled = now;
            prefs(context).edit().putString(KEY, enumGroupContent.join(now)).apply();
            Log.w(TAG, "« " + route + " » : le serveur principal répond « disabled » alors que sa carte était crue "
                    + "proposée (coupée depuis le démarrage, ou jamais lue) : la carte, la localisation et les événements "
                    + "ne sont plus proposés ; contenus coupés : " + describe(now));
            return;
        }
        if (MAP_OFF_ELSEWHERE.add(server)) {
            Log.w(TAG, "« " + route + " » : l'instance " + server + " répond « disabled » : sa carte n'est plus "
                    + "proposée jusqu'au prochain démarrage");
        }
    }

    /** What a HiF switches off with its map (HiF {@code InstanceContent.disabled}): the locations and the events. */
    @NonNull
    static EnumSet<enumGroupContent> withMapOff(@NonNull Set<enumGroupContent> off) {
        final EnumSet<enumGroupContent> now = EnumSet.noneOf(enumGroupContent.class);
        now.addAll(off);
        now.add(enumGroupContent.location);
        now.add(enumGroupContent.event);
        return now;
    }

    /** Tests: forgets the favourites' answers. */
    static void forgetInstances() {
        MAP_OFF_ELSEWHERE.clear();
    }

    @NonNull
    private static EnumSet<enumGroupContent> load(@NonNull Context context) {
        EnumSet<enumGroupContent> known = disabled;
        if (known == null) {
            final SharedPreferences prefs = prefs(context);
            known = parse(prefs.getString(KEY, ""));
            disabled = known;
            if (!prefs.contains(KEY)) {
                Log.w(TAG, "contenus coupés du serveur principal jamais lus (premier démarrage, lecture échouée ou HiF "
                        + "antérieur à beta-32) : tout est proposé, HiF refusera ce qu'il a coupé");
            } else {
                Log.i(TAG, "contenus coupés gardés du dernier démarrage : " + describe(known));
            }
        }
        return known;
    }

    /** The kinds for the log: their names, or « aucun ». */
    @NonNull
    static String describe(@NonNull Set<enumGroupContent> off) {
        return off.isEmpty() ? "aucun" : enumGroupContent.join(off);
    }

    /** The kinds of a comma-separated list; a name this version does not know is skipped. */
    @NonNull
    static EnumSet<enumGroupContent> parse(@Nullable String names) {
        final EnumSet<enumGroupContent> kinds = EnumSet.noneOf(enumGroupContent.class);
        if (names == null) return kinds;
        for (String name : names.split(",")) {
            final enumGroupContent kind = enumGroupContent.of(name);
            if (kind != null) kinds.add(kind);
        }
        return kinds;
    }

    @NonNull
    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
