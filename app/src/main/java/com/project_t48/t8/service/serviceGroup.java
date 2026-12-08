package com.project_t48.t8.service;

import static com.projectt48.T6.enums.enumRefActionGroupSuivi.suivi;
import static com.project_t48.t8.webSocket.webSocketHiF.interfaceMessageGroup;

import android.annotation.SuppressLint;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.MessageListAdapter;
import com.project_t48.t8.adapter.adapterViewPagerGroupMessage;
import com.project_t48.t8.camera.CameraFault;
import com.project_t48.t8.camera.CameraForeground;
import com.project_t48.t8.fragment.fragmentGroup;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionLoadMessages;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.project_t48.t8.bubble.BubbleTheme;
import com.project_t48.t8.bubble.GroupRefusals;
import com.project_t48.t8.bubble.GroupTouch;
import com.project_t48.t8.chat.DatedMerge;
import com.project_t48.t8.bubble.bubbleMainChat;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.bubble.bubbleRemoveChat;
import com.project_t48.t8.chat.ChatController;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelReportedUser;
import com.project_t48.t8.fonction.NightMode;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionSecureDataForSQL;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceNotificationWsGroup;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelExtraGroupMessage;
import com.projectt48.T6.model.modelExtraGroupUser;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;
import com.project_t48.t8.webSocket.webSocketHiF;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicReference;

import com.projectt48.T7.chat.MurmurFrames;
import com.project_t48.t8.chat.ChatState;

/**
 * The type Service group.
 */
public class serviceGroup extends Service implements fonctionSecureDataForSQL.CancelForProtected, adapterViewPagerGroupMessage.clickListenerServiceMessageGroup, interfaceNotificationWsGroup {

    public static final String ACTION_Display = "ACTION_Display";
    /**
     * The favourite whose pane the bubble opens on (a notification of its messages, HiF DISCUSSION.md phase 3), with
     * {@link fragmentGroup#EXTRA_ID_GROUP} naming a group of that server.
     */
    public static final String EXTRA_SERVER = "EXTRA_SERVER";
    private static final String TAG = "serviceGroup";

    /**
     * La session de chat du processus : les groupes connectés et leurs messages, les profils, les
     * avatars. Le service survit à l'activité et la lit sans écran.
     */
    private final ChatSession session = T8Context.session();

    /**
     * Les événements du flux, traités un par un dans l'ordre d'arrivée.
     */
    private final ExecutorService wsEvents = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8GroupEvents");
        thread.setDaemon(true);
        return thread;
    });
    private volatile boolean destroyed = false;

    /**
     * Le groupe qui était affiché quand le flux est revenu après une perte : rendu à l'écran, et relu, quand
     * la réponse à l'inscription des groupes arrive. Vide hors reprise.
     */
    private final AtomicReference<String> resumeIdGroup = new AtomicReference<>();

    /**
     * True once the bubble showed the connection of the current stream (notices, sound, first group). A later
     * registration answer on that stream is a group joined, shown quietly (defect D10). Cleared at each loss.
     */
    private volatile boolean connectionShown = false;

    @Nullable
    private volatile bubbleMainChat bubbleMainChat;
    private LayoutInflater inflater;
    @Nullable
    private bubbleRemoveChat bubbleRemoveChat;
    /**
     * True once this service holds the single permanent notification (part 10).
     */
    private volatile boolean foreground;

    public serviceGroup() {
    }

    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext())) {
            T8Context.getAppContext().stopService(new Intent(T8Context.getAppContext(), serviceGroup.class));
            return START_NOT_STICKY;
        }
        if (intent != null && intent.getBooleanExtra(com.project_t48.t8.notify.PresenceNotice.EXTRA_FROM_NOTICE, false)) {
            android.util.Log.i(com.project_t48.t8.notify.Channels.TAG, "bulle rouverte par « Ouvrir la bulle »");
        }
        // un clic dans la liste des groupes arrive ici avec l'identifiant à ouvrir dans la bulle
        final String idGroup = intent != null ? intent.getStringExtra(fragmentGroup.EXTRA_ID_GROUP) : null;
        if (idGroup != null) {
            Log.i(com.project_t48.t8.bubble.BubbleLaunch.TAG, "groupe " + idGroup + " demandé au service"
                    + (bubbleMainChat == null ? " (pas de bulle)" : ""));
        }
        // a group of a favourite: the bubble opens on that server's pane, never on a main group of the same id
        final String server = intent != null ? intent.getStringExtra(EXTRA_SERVER) : null;
        if (server != null) {
            final bubbleMainChat bubble = bubbleMainChat;
            if (!destroyed && bubble != null) bubble.showServer(server, idGroup);
            return START_NOT_STICKY;
        }
        if (idGroup != null && !destroyed && bubbleMainChat != null) displayServiceGroup(idGroup);
        return START_NOT_STICKY;
    }

    /**
     * The group touched in a list that the bubble could not open yet (its groups not joined, the group not in the
     * session, its key not there): opened by the next answer to the registration (bug of 2026-12-01). Empty otherwise.
     */
    private final AtomicReference<String> touchedIdGroup = new AtomicReference<>();

    /**
     * A group of the main server was touched (a list, the search, an instance, a notification): the bubble opens on it.
     *
     * <p>Bug of 2026-12-01 (« la bubble ne s'affiche pas en cliquant sur un groupe »): the group was only shown in the
     * chat behind the closed head, so nothing could be seen; a group not joined yet, or a bubble still blocked, did
     * nothing, and the answer to the registration then showed the first group instead. Each way is written in Logcat
     * ({@link com.project_t48.t8.bubble.BubbleLaunch#TAG}).
     */
    public void displayServiceGroup(String idGroup) {
        final String tag = com.project_t48.t8.bubble.BubbleLaunch.TAG;
        // si inflater est null cela signifie que le service n'est pas fonctionnel  alors on redemare le service
        final bubbleMainChat bubble = inflater == null ? null : bubbleMainChat;
        final modelGroup group = session.groups().get(idGroup);
        final boolean keyed = fonctionUserPreferences.getCommonKey(idGroup) != null;
        final GroupTouch.Step step = GroupTouch.of(bubble != null, group != null, keyed,
                bubble != null && bubble.isBlocked(), bubble != null && isDisplayedGroup(bubble, idGroup));
        switch (step) {
            case RESTART_SERVICE -> {
                Log.w(tag, "groupe " + idGroup + " touché sans bulle : le service repart, avec le groupe");
                Intent display = new Intent(T8Context.getAppContext(), serviceGroup.class);
                T8Context.getAppContext().stopService(display);
                display.putExtra(fragmentGroup.EXTRA_ID_GROUP, idGroup);
                try {
                    // le service prend le premier plan dans onCreate : startService lève une exception
                    // dès que l'application n'est plus au premier plan
                    ContextCompat.startForegroundService(T8Context.getAppContext(), display);
                } catch (RuntimeException e) {
                    Log.w(TAG, "redémarrage du service de groupe refusé : " + e);
                }
            }
            case WAIT_FOR_ANSWER -> {
                // the registration of a bubble just posed, or the one of the stream's return, brings it
                touchedIdGroup.set(idGroup);
                bubble.showMain();
                Log.i(tag, "groupe " + idGroup + " touché : bulle bloquée (inscription en cours ou flux coupé), il "
                        + "s'ouvrira quand les groupes seront rejoints");
            }
            case REGISTER_THEN_WAIT -> {
                touchedIdGroup.set(idGroup);
                bubble.showMain();
                Log.i(tag, "groupe " + idGroup + " touché : " + (group != null ? "sa clé n'est pas encore là"
                        : "pas encore rejoint") + ", inscrit, il s'ouvrira à la réponse");
                newGroup();
            }
            case SHOW_AND_OPEN, RELOAD_AND_OPEN -> {
                // a group of the main server: its pane comes in front (HiF DISCUSSION.md phase 3)
                bubble.showMain();
                if (step == GroupTouch.Step.SHOW_AND_OPEN) bubble.getChat().displayGroup(group);
                else InsertNewGroupSuivi(group);
                bubble.open("groupe " + idGroup + " touché");
            }
        }
    }

    /**
     * The group touched while the bubble could not open, if this answer to the registration connected it: it is taken,
     * to be shown and opened. A first answer forgets a group it did not connect (HiF refused it: its state is told).
     */
    @Nullable
    private modelGroup takeTouched(@Nullable ArrayList<modelGroup> registeredGroups, boolean firstAnswer) {
        final String touched = touchedIdGroup.get();
        if (touched == null) return null;
        final modelGroup group = session.groups().get(touched);
        boolean answered = false;
        if (registeredGroups != null) {
            for (modelGroup registered : registeredGroups) {
                if (registered != null && touched.equals(registered.getIdGroup())) answered = true;
            }
        }
        switch (GroupTouch.answer(group != null, answered, firstAnswer)) {
            case OPEN -> {
                touchedIdGroup.compareAndSet(touched, null);
                return group;
            }
            case FORGET -> {
                touchedIdGroup.compareAndSet(touched, null);
                Log.i(com.project_t48.t8.bubble.BubbleLaunch.TAG, "groupe touché " + touched
                        + " non connecté par HiF : la bulle ne s'ouvre pas sur lui");
            }
            case KEEP ->
                    Log.i(com.project_t48.t8.bubble.BubbleLaunch.TAG, "groupe touché " + touched
                            + " toujours attendu : cette réponse est celle d'une autre inscription");
        }
        return null;
    }

    public void InsertNewGroupSuivi(@NonNull final modelGroup groupSuivi) {

        if (groupSuivi.getIdGroup() != null && !groupSuivi.getIdGroup().isEmpty()) {
            final bubbleMainChat bubble = bubbleMainChat;
            if (bubble != null) bubble.getAdapterViewPagerGroupMessage().refresh();
        }
        getFirstSelectMessage(groupSuivi.getIdGroup());
    }

    private void getFirstSelectMessage(String id_group) {

        ArrayList<String> idGroups = new ArrayList<>();
        idGroups.add(id_group);
        // the latest page, « Taille d'importation »: the older ones come when the list is scrolled to its top
        new fonctionLoadMessages(T8Context.getAppContext(), idGroups, fonctionUserPreferences.getSizeImport(), hashMapForMessage -> {
            ArrayList<String> idUserArrayList = new ArrayList<>();

            for (Entry<String, ArrayList<modelMessageGroup>> entry : hashMapForMessage.entrySet()) {
                for (modelMessageGroup messageGroup : entry.getValue()) {
                    if (!idUserArrayList.contains(messageGroup.getIdUser())) {
                        idUserArrayList.add(messageGroup.getIdUser());
                    }
                }
                if (entry.getKey() != null) {
                    try {
                        new fonctionLoadUsers(T8Context.getAppContext(), session, new fonctionLoadUsers.listener() {
                            @Override
                            public void FinishedUserForGroup(String idGroup, enumRefKeyCommon keyCommon, ArrayList<modelGroup> groups) {

                            }

                            @Override
                            public void FinishedUserForRequestGroup(ArrayList<modelRequestGroup> requestGroupUsers) {

                            }
                        }, idUserArrayList, entry.getKey()).send();
                    } catch (RuntimeException e) {
                        Log.w(TAG, "chargement des profils : " + e);
                    }
                    PopulatedArrayList(entry.getValue(), entry.getKey());

                }

            }
        }, (raison) -> {
            // les messages d'un groupe n'ont pas pu être lus (réseau, serveur) : cela se dit, mais la bulle et les
            // autres groupes restent. Le groupe se relira à sa prochaine ouverture ; la bulle entière se fermait,
            // désinscrite de tous les groupes, pour un seul chargement manqué.
            Log.w(TAG, "messages du groupe " + id_group + " non chargés : " + raison);
            fonctionSnackBarService.make(T8Context.getAppContext(), T8Context.getAppContext().getResources().getString(R.string.error_text_url_server), Snackbar.LENGTH_LONG).show();
        }).send();
    }

    private void PopulatedArrayList(@Nullable ArrayList<modelMessageGroup> modelMessageGroups, @Nullable String id_group) {
        if (id_group != null && !id_group.isEmpty() && session.groups().messages(id_group) != null) {

            ArrayList<modelMessageGroup> finalList = new ArrayList<>(session.groups().messages(id_group));
            // sur l'exécuteur des événements : le travail touche aux mêmes listes qu'eux
            try {
                wsEvents.execute(() -> {
                    try {
                        mergeMessages(modelMessageGroups, finalList, id_group);
                    } catch (Exception e) {
                        Log.e(TAG, "fusion des messages : " + e, e);
                    }
                });
            } catch (RejectedExecutionException ignored) {
                // le service est arrêté
            }
        }
    }

    private void mergeMessages(@Nullable ArrayList<modelMessageGroup> modelMessageGroups,
                               @NonNull ArrayList<modelMessageGroup> finalList, @NonNull String id_group) {
        if (modelMessageGroups != null && !modelMessageGroups.isEmpty()) {
            // on verifie que l'id n'est pas contenue dans finalList
            final Set<String> knownIds = new HashSet<>();
            for (modelMessageGroup known : finalList) {
                if (known != null && known.getIdMessage() != null)
                    knownIds.add(known.getIdMessage());
            }
            modelMessageGroups.removeIf(received -> knownIds.contains(received.getIdMessage()));
            // seuls les messages nouveaux s'ajoutent : finalList est une copie de la liste déjà en
            // place, la lui rajouter dupliquait tous les messages à chaque rechargement
            if (modelMessageGroups.isEmpty() || session.groups().get(id_group) == null) return;
            // bug of 2026-12-01 (the order of the messages): they were put at the end of the list, unsorted, and the
            // list on screen was not told; each now goes at the place of its date, told when the group is shown
            final bubbleMainChat bubble = bubbleMainChat;
            final ChatController view = bubble != null ? bubble.getChat() : null;
            final MessageListAdapter adapter = view != null && isDisplayedGroup(bubble, id_group)
                    ? view.getAdapter(null) : null;
            if (adapter != null) {
                adapter.addAll(modelMessageGroups, false);
                return;
            }
            final ArrayList<modelMessageGroup> list = session.groups().messages(id_group);
            if (list == null) return;
            final DatedMerge.Result merged = DatedMerge.merge(list, modelMessageGroups);
            Log.i(DatedMerge.TAG, "messages chargés du groupe " + id_group + " (pas à l'écran) : "
                    + merged.placed().describe());
        }
    }

    /**
     * Cancel.
     */
    @Override
    public void cancelProtect() {
    }

    void registerForegroundService() {
        // the single permanent notification of T8, shared with the stream's service (part 10)
        foreground = true;
        // the type is said: the manifest declares « camera » and « microphone » too (the bubble's camera), and without
        // a type Android 14 and later would start the service with all of them, refused while the camera is not granted
        startForeground(com.project_t48.t8.notify.PresenceNotice.ID,
                com.project_t48.t8.notify.PresenceNotice.bubbleUp(this),
                CameraForeground.types(Build.VERSION.SDK_INT, false, false));
    }

    /**
     * The camera of the bubble holds the foreground type « camera » while it runs (HiF BUGS-2026-12-01.md §2): since
     * Android 11 the camera only goes to what is on screen or to a foreground service of that type, and T8 is behind
     * the application the bubble floats over. Asked and given back on the main thread by {@code CameraCapture}.
     */
    private final CameraForeground.Holder cameraHold = new CameraForeground.Holder() {
        @Override
        public boolean hold(boolean microphone) {
            return foregroundTypes(true, microphone);
        }

        @Override
        public void letGo() {
            foregroundTypes(false, false);
        }
    };

    /**
     * Restarts the foreground with the types of the bubble's camera, or without them; false when Android refused.
     */
    private boolean foregroundTypes(boolean camera, boolean microphone) {
        if (destroyed || !foreground) return false;
        final int types = CameraForeground.types(Build.VERSION.SDK_INT, camera, microphone);
        try {
            startForeground(com.project_t48.t8.notify.PresenceNotice.ID,
                    com.project_t48.t8.notify.PresenceNotice.bubbleUp(this), types);
            Log.i(CameraFault.TAG, "service de la bulle au premier plan : " + CameraForeground.describe(types));
            return true;
        } catch (RuntimeException e) {
            // SecurityException (permission missing, T8 not eligible for a « while in use » type),
            // ForegroundServiceStartNotAllowedException, InvalidForegroundServiceTypeException
            Log.w(CameraFault.TAG, "Android refuse les types " + CameraForeground.describe(types)
                    + " au service de la bulle : " + e, e);
            return false;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        // le premier plan se prend avant toute chose : le service peut être lancé par
        // startForegroundService, qui exige startForeground() même si la suite renonce
        registerForegroundService();
        if (!Settings.canDrawOverlays(this)) {
            // sans la permission de superposition, addView lève BadTokenException et fait tomber le processus
            Log.w(TAG, "permission de superposition absente : pas de bulle");
            stopSelf();
            return;
        }
        fonctionCallHandlerSecure.runOnUiThread(() -> displayNotification(getString(R.string.notification_group_connected)));
        try {
            buildBubble(getResources().getConfiguration().uiMode, "pose");
        } catch (RuntimeException e) {
            // onDestroy n'est pas appelé après une exception d'onCreate : la première fenêtre posée
            // resterait à l'écran jusqu'à la mort du processus
            Log.e(TAG, "bulle impossible : " + e, e);
            if (bubbleRemoveChat != null) {
                bubbleRemoveChat.remove();
                bubbleRemoveChat = null;
            }
            stopSelf();
            return;
        }
        // l'écouteur ne s'attache qu'une fois la bulle posée : un événement reçu avant elle était perdu,
        // et c'est « groupes inscrits », celui qui affiche la bulle, qui arrive dans cet intervalle
        webSocketHiF.attachListenerWsGroup(this);
        // the bubble's camera may now ask this service for the foreground type « camera »
        CameraForeground.register(cameraHold);
        // the theme or the ambiance changed in the settings: the bubble reads its look again (bug of 2026-12-01)
        BubbleTheme.listen(() -> fonctionCallHandlerSecure.runOnUiThread(
                () -> checkTheme(getResources().getConfiguration().uiMode, "réglage")));

        start();
        newGroup();

    }

    /**
     * What the bubble posed now was drawn with: its mode and its ambiance (bug of 2026-12-01).
     */
    @Nullable
    private BubbleTheme.Signature drawnTheme;
    /**
     * Why the bubble must be built again at its next folding (its look changed while it was open), or {@code null}.
     */
    @Nullable
    private String themePending;

    /**
     * Poses the bubble and its remove target, both drawn from one context whose day/night mode is frozen now (bug of
     * 2026-12-01, HiF BUGS-2026-12-01.md §2: the bubble was drawn half in the application context, whose mode is the
     * system's, half in the user's choice). On the main thread.
     *
     * @param systemUiMode the {@code uiMode} of the system's configuration
     */
    private void buildBubble(int systemUiMode, @NonNull String why) {
        final WindowManager mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        final Context themed = NightMode.frozen(this, systemUiMode);
        final BubbleTheme.Signature signature = signatureOf(themed);
        //Init LayoutInflater : au thème choisi par l'utilisateur, pas à celui du système (un service
        // n'a pas l'AppCompat d'une activité) ; the same context for every view and every glass of the bubble
        inflater = LayoutInflater.from(themed);
        bubbleRemoveChat = new bubbleRemoveChat(inflater, mWindowManager);
        final bubbleMainChat bubble = new bubbleMainChat(themed, session, inflater, mWindowManager, bubbleRemoveChat,
                serviceGroup.this);
        bubble.setOnFolded(this::themeAfterFolding);
        bubbleMainChat = bubble;
        drawnTheme = signature;
        Log.i(BubbleTheme.TAG, "bulle dessinée (" + why + ") : " + signature.describe() + " ; réglage "
                + fonctionUserPreferences.getThemeChoice() + ", système "
                + ((systemUiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES ? "sombre" : "clair"));
    }

    @NonNull
    private static BubbleTheme.Signature signatureOf(@NonNull Context themed) {
        final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(themed);
        return new BubbleTheme.Signature(look.dark(), look.ambiance().accent());
    }

    /**
     * The look wanted now (the system's mode, the user's choice, the ambiance) against the one the bubble was drawn
     * with: a different one builds the bubble again, at once when it is folded, at its next folding when it is open (the
     * text being written is not lost under the finger). On the main thread.
     */
    private void checkTheme(int systemUiMode, @NonNull String why) {
        final bubbleMainChat bubble = bubbleMainChat;
        if (destroyed || bubble == null) return;
        final BubbleTheme.Signature wanted = signatureOf(NightMode.frozen(this, systemUiMode));
        if (!BubbleTheme.stale(drawnTheme, wanted)) return;
        final String drawn = drawnTheme == null ? "?" : drawnTheme.describe();
        if (bubble.isExpanded()) {
            themePending = why;
            Log.i(BubbleTheme.TAG, "thème changé (" + why + ") : " + drawn + " → " + wanted.describe()
                    + " ; la bulle ouverte sera redessinée à sa fermeture");
            return;
        }
        Log.i(BubbleTheme.TAG, "thème changé (" + why + ") : " + drawn + " → " + wanted.describe()
                + " ; la bulle est redessinée");
        rebuildBubble(systemUiMode, why);
    }

    /**
     * The bubble folded: a look changed while it was open is applied now.
     */
    private void themeAfterFolding() {
        final String why = themePending;
        if (why == null) return;
        themePending = null;
        checkTheme(getResources().getConfiguration().uiMode, why + ", à la fermeture");
    }

    /**
     * Builds the bubble again in the look of now. What it showed comes back: the head if it was shown, the blocked state,
     * the group shown, the counters of the messages not read. Its position is kept in its file (C5). On the main thread.
     */
    private void rebuildBubble(int systemUiMode, @NonNull String why) {
        final bubbleMainChat old = bubbleMainChat;
        if (old == null) return;
        final boolean blocked = old.isBlocked();
        final boolean headShown = old.isHeadShown();
        final modelGroup shown = old.getChat().getCurrentGroup();
        final java.util.Map<String, Integer> unread = old.getAdapterViewPagerGroupMessage().unreadCounts();
        old.remove();
        if (bubbleRemoveChat != null) bubbleRemoveChat.remove();
        bubbleMainChat = null;
        bubbleRemoveChat = null;
        try {
            buildBubble(systemUiMode, "nouveau thème : " + why);
        } catch (RuntimeException e) {
            Log.e(BubbleTheme.TAG, "bulle non redessinée : " + e, e);
            stopSelf();
            return;
        }
        final bubbleMainChat bubble = bubbleMainChat;
        if (bubble == null) return;
        bubble.getAdapterViewPagerGroupMessage().restoreUnread(unread);
        if (!blocked) bubble.setBlocked(false);
        if (headShown) {
            bubble.getMinimalView().setVisibility(View.VISIBLE);
            bubble.getWidget().setVisibility(View.VISIBLE);
        }
        if (shown != null && session.groups().get(shown.getIdGroup()) != null)
            bubble.getChat().displayGroup(shown);
        Log.i(BubbleTheme.TAG, "bulle redessinée : " + (blocked ? "bloquée" : "débloquée") + ", tête "
                + (headShown ? "visible" : "cachée") + ", groupe " + (shown == null ? "aucun" : shown.getIdGroup()));
    }

    /**
     * The screen turned or changed size (C5 of HiF BULLE-V2.md): the closed bubble goes back to its edge. It was only
     * read again at the next gesture before, and could stay off the screen meanwhile. The system's mode may have
     * changed too: the bubble is drawn again in it when the user follows the system (bug of 2026-12-01).
     */
    @Override
    public void onConfigurationChanged(@NonNull android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        final bubbleMainChat bubble = bubbleMainChat;
        if (bubble != null) bubble.onScreenChanged();
        checkTheme(newConfig.uiMode, "configuration du système");
    }

    /**
     * On destroy.
     */
    @Override
    public void onDestroy() {
        super.onDestroy();
        destroyed = true;
        CameraForeground.unregister(cameraHold);
        BubbleTheme.listen(null);
        webSocketHiF.detachListenerWsGroup(this);
        wsEvents.shutdownNow();
        if (bubbleMainChat != null) {
            bubbleMainChat.remove();
            bubbleMainChat = null;
        }
        if (bubbleRemoveChat != null) {
            bubbleRemoveChat.remove();
            bubbleRemoveChat = null;
        }
        // bug of 2026-12-01: the groups left by the target are no longer joined, the session says so now
        forgetLeftGroups();
        // the stream keeps the single permanent notification, without the bubble's line and button (part 10)
        com.project_t48.t8.notify.PresenceNotice.bubbleDown(this);
    }

    /**
     * Start.
     */
    protected void start() {
        t8Call.run(() -> t8Client.get(T8Context.getAppContext()).reports().all(),
                new t8Call.onResult<List<modelReportedUser>>() {

                    @Override
                    public void onSuccess(List<modelReportedUser> userReported) {
                        session.reports().replaceAll(userReported);
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        fonctionSnackBarService.make(T8Context.getAppContext(),
                                T8Context.getAppContext().getString(R.string.error_chat_other),
                                Snackbar.LENGTH_SHORT).show();
                    }
                });

    }

    @SuppressLint({"RestrictedApi", "UnspecifiedImmutableFlag", "MissingPermission"})
    private synchronized void displayNotification(String message) {
        // called from the display thread and the events' one; a line told after onDestroy would bring back a
        // notification nobody removes. The line goes under the state of the single permanent notification (part 10)
        if (destroyed || !foreground) return;
        com.project_t48.t8.notify.PresenceNotice.bubbleLine(this, message);
    }

    /**
     * New group.
     */
    public void newGroup() {
        ArrayList<modelGroup> groupSuivis = fonctionUserPreferences.getListModelGroupByRequest(suivi);
        ArrayList<modelGroup> groupSuivisToSend = new ArrayList<>();
        // the chain of the band (bug of 2026-12-01, « n'affiche qu'un seul groupe »): what the device follows, what is
        // asked of HiF, what the session already holds
        final ArrayList<String> held = new ArrayList<>();
        if (!groupSuivis.isEmpty()) {
            for (com.projectt48.T6.model.modelGroup modelGroupSuivi : groupSuivis) {
                if (!session.groups().isConnected(modelGroupSuivi.getIdGroup())) {
                    groupSuivisToSend.add(modelGroupSuivi);
                } else {
                    held.add(modelGroupSuivi.getIdGroup());
                }
            }
            Log.i(GroupRefusals.TAG, "inscription : " + groupSuivis.size() + " groupe(s) suivi(s) sur l'appareil, "
                    + groupSuivisToSend.size() + " demandé(s) à HiF " + idsOf(groupSuivisToSend) + ", " + held.size()
                    + " déjà dans la session " + held);
            if (GroupTouch.onlyHeld(groupSuivisToSend.size(), held.size())) {
                showHeldGroups(held.size());
            } else {
                webSocketHiF.sendMsgRegisteredGroup(groupSuivisToSend);
            }
        } else {
            Log.i(GroupRefusals.TAG, "inscription : aucun groupe suivi sur l'appareil");
            // bug of 2026-12-07: nothing is asked, so no answer would ever unblock the bubble
            showHeldGroups(0);
        }
        // a followed row whose group is not kept on the device is not registered (bug of 2026-12-06: the tabs of the
        // bubble stayed empty); said, so that the gap shows in Logcat
        final java.util.Set<String> kept = new java.util.HashSet<>(idsOf(groupSuivis));
        final ArrayList<String> unkept = new ArrayList<>();
        for (com.projectt48.T6.model.modelRequestGroup row : fonctionUserPreferences.getRequestGroup(suivi)) {
            if (row != null && row.getIdGroup() != null && !kept.contains(row.getIdGroup()))
                unkept.add(row.getIdGroup());
        }
        if (!unkept.isEmpty()) {
            Log.w(GroupRefusals.TAG, "inscription : " + unkept.size() + " groupe(s) suivi(s) sans fiche sur l'appareil, "
                    + "non inscrit(s) avant le prochain démarrage de T8 " + unkept);
        }

    }

    /**
     * Nothing to ask of HiF: every followed group is in the session already (registered while no bubble lived, a group
     * followed from the list for instance). T7 sends no empty registration and HiF would answer none, so the bubble
     * waited for an answer that never came: blocked, its head hidden, a touch on a group opened nothing (bug of
     * 2026-12-01). It now takes what the session holds, as from an answer.
     */
    private void showHeldGroups(int held) {
        final bubbleMainChat bubble = bubbleMainChat;
        final String current = fonctionUserPreferences.getIdUserCurrent();
        if (destroyed || bubble == null || current.isEmpty()) return;
        if (!session.isStreamOpen()) {
            // bug of 2026-12-07: T7 may announce no restoration for this cut; the bubble says itself that it waits
            waitsForStream = true;
            Log.i(GroupRefusals.TAG, "rien à demander à HiF, mais le flux n'est pas ouvert : la bulle attend sa reprise");
            return;
        }
        Log.i(GroupRefusals.TAG, held == 0
                ? "aucun groupe suivi : la bulle se débloque sans attendre de réponse de HiF"
                : "rien à demander à HiF : les " + held
                + " groupe(s) suivi(s) sont déjà sur ce flux, la bulle les montre sans attendre de réponse");
        try {
            wsEvents.execute(() -> {
                try {
                    final bubbleMainChat shown = bubbleMainChat;
                    if (!destroyed && shown != null)
                        onGroupsRegistered(shown, current, current, new ArrayList<>());
                } catch (Exception e) {
                    Log.e(TAG, "groupes déjà inscrits : " + e, e);
                }
            });
        } catch (RejectedExecutionException ignored) {
            // le service est arrêté
        }
    }

    @NonNull
    private static List<String> idsOf(@Nullable List<modelGroup> groups) {
        final List<String> ids = new ArrayList<>();
        if (groups != null)
            for (modelGroup group : groups) if (group != null) ids.add(group.getIdGroup());
        return ids;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /**
     * Listener display group.
     *
     * @param group the group
     */
    @Override
    public void listenerDisplayGroup(@NonNull modelGroup group) {
        final bubbleMainChat bubble = bubbleMainChat;
        if (bubble == null) return;

        if (!isDisplayedGroup(bubble, group.getIdGroup())) {
            bubble.getChat().refreshMessages();
            bubble.getChat().displayGroup(group);
        }

    }

    /**
     * Reçoit un événement du flux.
     *
     * <p>Il est traité sur un fil unique, dans l'ordre d'arrivée : chaque événement partait avant sur
     * son propre fil, si bien qu'une mise à jour pouvait passer devant le message qu'elle modifie, et
     * que les listes et les tables partagées étaient parcourues par plusieurs fils à la fois. Une
     * exception levée par le traitement est journalisée au lieu de tuer le processus.
     */
    @Override
    public void notificationWsGroup(@NotNull enumWs wsEnum,
                                    @Nullable String idUser,
                                    @Nullable String idGroup,
                                    @Nullable modelExtraGroupMessage extraGroupMessage,
                                    @Nullable modelExtraGroupUser extraGroupUser,
                                    @Nullable modelMessageGroup message,
                                    @Nullable modelUserUpdate userUpdate,
                                    @Nullable modelReportedWsResponse report,
                                    @Nullable ArrayList<modelGroup> registeredGroups) {
        try {
            wsEvents.execute(() -> {
                try {
                    handleWsEvent(wsEnum, idUser, idGroup, extraGroupUser, message, userUpdate, report,
                            registeredGroups);
                } catch (Exception e) {
                    Log.e(TAG, "événement " + wsEnum + " : " + e, e);
                }
            });
        } catch (RejectedExecutionException e) {
            // le service est arrêté : plus personne n'attend cet événement
        }
    }

    private void handleWsEvent(@NonNull enumWs wsEnum,
                               @Nullable String idUser,
                               @Nullable String idGroup,
                               @Nullable modelExtraGroupUser extraGroupUser,
                               @Nullable modelMessageGroup message,
                               @Nullable modelUserUpdate userUpdate,
                               @Nullable modelReportedWsResponse report,
                               @Nullable ArrayList<modelGroup> registeredGroups) {
        // un groupe supprimé sort de la session même si l'écran n'est plus là : il ne doit pas être
        // réinscrit à la prochaine reconnexion. Son nom est gardé pour le dire.
        final modelGroup deletedGroup = wsEnum == enumWs.notificationDeleteGroupWs && idGroup != null
                ? session.groups().get(idGroup) : null;
        if (wsEnum == enumWs.notificationDeleteGroupWs) session.groups().remove(idGroup);

        // la bulle d'un événement en attente peut avoir disparu avec le service
        final bubbleMainChat bubble = bubbleMainChat;
        if (destroyed || bubble == null) return;

        final String current = fonctionUserPreferences.getIdUserCurrent();
        // plus de compte (déconnexion en cours) : les événements restants ne concernent plus personne
        if (current == null || current.isEmpty()) return;

        if (wsEnum == enumWs.notificationUpdateUser) {
            if (userUpdate != null && userUpdate.getRefUpdate() != null)
                onUserUpdated(bubble, current, userUpdate);

        } else if (wsEnum == enumWs.registeredGroupsAndKeysWs) {
            if (idUser != null) onGroupsRegistered(bubble, current, idUser, registeredGroups);

        } else if (wsEnum == enumWs.notificationPointMessageAddWs || wsEnum == enumWs.notificationUpdateMessageWs) {
            if (message != null && message.getIdUser() != null)
                onMessageChanged(bubble, current, wsEnum, idGroup, message);

        } else if (wsEnum == enumWs.presCallMessageWs || wsEnum == enumWs.removePresCallMessageWs) {
            if (message != null && message.getIdUser() != null)
                onPresCall(bubble, current, wsEnum, message);

        } else if (wsEnum == enumWs.notificationMessageWs) {
            onNewMessage(bubble, current, idGroup, message);

        } else if (wsEnum == enumWs.failureExitWs || wsEnum == enumWs.normalExitWs) {
            onExit(bubble, idUser);

        } else if (wsEnum == enumWs.notificationDisconnectToGroups) {
            // a member who leaves the group types there no more (D15)
            if (idUser != null && idGroup != null)
                ChatState.murmurs().ended(ChatServers.main().address(), idGroup, idUser);
            if (idUser != null && idGroup != null && extraGroupUser != null && !idUser.equals(current)) {
                final modelGroup connected = session.groups().get(idGroup);
                // the list of notifications of the bubble is gone (BULLE-V2 C7): a departure becomes a line of the
                // feed of its group
                final ChatController view = bubble.getChat();
                if (connected != null && view != null) {
                    Log.i(TAG, "départ de " + idUser + " du groupe " + idGroup + " : ligne du fil");
                    view.memberLeft(idGroup, idUser);
                }
            }

        } else if (wsEnum == enumWs.notificationReportWs) {
            final ChatController view = bubble.getChat();
            if (report != null && view != null) view.displayMessageReport(report);

        } else if (wsEnum == enumWs.notificationDeleteMessageWs) {
            final ChatController view = bubble.getChat();
            if (idGroup != null && message != null && message.getIdMessage() != null && view != null) {
                view.removeMessage(idGroup, message.getIdMessage());
            }

        } else if (wsEnum == enumWs.notificationDeleteGroupWs) {
            if (idGroup != null) onGroupDeleted(bubble, current, idUser, idGroup, deletedGroup);
        }
    }

    /**
     * Un groupe a été supprimé par son créateur : il quitte la liste de la bulle, son brouillon est oublié,
     * et s'il était affiché un autre groupe suivi prend sa place, s'il en reste. Les autres membres en
     * sont avertis ; le créateur, qui vient de le faire, ne l'est pas.
     */
    private void onGroupDeleted(@NonNull bubbleMainChat bubble, @NonNull String current, @Nullable String idUser,
                                @NonNull String idGroup, @Nullable modelGroup removed) {
        final boolean displayed = isDisplayedGroup(bubble, idGroup);
        final ChatController view = bubble.getChat();
        if (view != null) view.groupDeleted(idGroup);
        bubble.getAdapterViewPagerGroupMessage().refresh();

        if (displayed && view != null) {
            // la session ne contient déjà plus le groupe supprimé
            for (modelGroup next : session.groups().snapshot()) {
                if (next != null && next.getIdGroup() != null && !next.getIdGroup().isEmpty()) {
                    view.displayGroup(next);
                    break;
                }
            }
        }

        // a short message of the bubble (BULLE-V2 C7): the feed of the group is gone with it
        if (removed != null && removed.getName() != null && idUser != null && !idUser.equals(current)) {
            Log.i(TAG, "groupe " + idGroup + " supprimé par " + idUser + " : message court");
            fonctionSnackBarService.make(T8Context.getAppContext(),
                    getString(R.string.group_event_group_deleted, nameOf(idUser), removed.getName()),
                    Snackbar.LENGTH_LONG).show();
        }
    }

    private void onUserUpdated(@NonNull bubbleMainChat bubble, @NonNull String current,
                               @NonNull modelUserUpdate update) {
        final String who = update.getIdUser();
        switch (update.getRefUpdate()) {
            // a name or a signature changes in place, without a notice (BULLE-V2 C7)
            case name, signature ->
                    Log.i(TAG, "profil de " + who + " changé : " + update.getRefUpdate());
            case read13Circle -> {
                // a short message of the bubble (BULLE-V2 C7)
                if (current.equals(who)) {
                    fonctionSnackBarService.make(T8Context.getAppContext(),
                            getString(R.string.group_event_read13_applied), Snackbar.LENGTH_SHORT).show();
                }
                fonctionCallHandlerSecure.runOnUiThread(() -> {
                    final ChatController view = bubble.getChat();
                    final var adapter = view != null ? view.getAdapter(null) : null;
                    // la préférence change la façon de montrer les lignes, pas leur nombre : elles se lient de
                    // nouveau en place
                    if (adapter != null) adapter.refreshRows();
                });
            }
        }
    }

    private void onGroupsRegistered(@NonNull bubbleMainChat bubble, @NonNull String current,
                                    @NonNull String idUser, @Nullable ArrayList<modelGroup> registeredGroups) {
        // another member connected: no notice any more (BULLE-V2 C7)
        if (!idUser.equals(current)) return;

        final Resources resources = T8Context.getAppContext().getResources();
        if (connectionShown) {
            // defect D10 (tests of 2026-11-24): a group joined on a stream the bubble already showed connected (an
            // accepted request, a group followed from the list) replayed the whole connection: welcome and connected
            // notices, the sound, the list redone and the first group shown again with the circle animation. Only the
            // group joins now.
            tellStatuses(resources, idUser, registeredGroups);
            // a group touched before it was joined opens now (bug of 2026-12-01)
            final modelGroup touched = takeTouched(registeredGroups, false);
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                if (registeredGroups != null) bubble.getAdapterViewPagerGroupMessage().refresh();
                final ChatController view = bubble.getChat();
                if (touched != null && view != null) {
                    Log.i(com.project_t48.t8.bubble.BubbleLaunch.TAG, "groupe touché " + touched.getIdGroup()
                            + " rejoint : la bulle s'ouvre sur lui");
                    bubble.showMain();
                    view.displayGroup(touched);
                    bubble.open("groupe touché, rejoint");
                    return;
                }
                final modelGroup first = bubble.getAdapterViewPagerGroupMessage().getItemFirst();
                // a bubble that showed no group yet shows the first one
                if (view != null && view.getCurrentGroup() == null && first != null)
                    view.displayGroup(first);
            });
            return;
        }
        connectionShown = true;
        waitsForStream = false;

        // the text of the permanent notification goes with the single notification (BULLE-V2 C8, part 10); the
        // notices « Bienvenue » and « Connecté » are gone: the head says the connection (BULLE-V2 §4)
        displayNotification(resources.getString(R.string.notification_group_waiting));
        tellStatuses(resources, idUser, registeredGroups);

        fonctionCallHandlerSecure.runOnUiThread(() -> {
            // no sound here (C9 of HiF BULLE-V2.md): the stream already played « connecté » when its session opened
            // (serviceStartWebSocket, keys received), and the bubble played it a second time a moment later

            if (registeredGroups != null) bubble.getAdapterViewPagerGroupMessage().refresh();
            bubble.setBlocked(false);
            if (!bubble.getMinimalView().isShown()) {
                bubble.getMinimalView().setVisibility(View.VISIBLE);
                bubble.getWidget().setVisibility(View.VISIBLE);
            }
        });

        // a group touched while the bubble could not open comes first, then opens (bug of 2026-12-01); après une perte,
        // l'écran revient au groupe que l'utilisateur regardait, s'il est toujours suivi
        final modelGroup touched = takeTouched(registeredGroups, true);
        final String resumed = resumeIdGroup.getAndSet(null);
        final modelGroup back = touched == null && resumed != null ? session.groups().get(resumed) : null;
        final modelGroup first = touched != null ? touched
                : back != null ? back : bubble.getAdapterViewPagerGroupMessage().getItemFirst();
        final ChatController view = bubble.getChat();
        if (first != null && view != null) view.displayGroup(first);
        if (back != null) reloadDisplayedGroup(resumed);
        if (touched != null) {
            Log.i(com.project_t48.t8.bubble.BubbleLaunch.TAG, "groupe touché " + touched.getIdGroup()
                    + " rejoint : la bulle s'ouvre sur lui");
            bubble.open("groupe touché, rejoint");
        }
    }

    /**
     * The refusals of HiF already told by a short message, so that each is told once (bug of 2026-12-01).
     */
    private final GroupRefusals refusals = new GroupRefusals();

    /**
     * What HiF said of each group registered, when it is not « suivi »: banned, deleted, unknown, level, full, request;
     * a followed group is kept.
     *
     * <p>Bug of 2026-12-01 (« n'affiche qu'un seul groupe »): a refused group never enters the band, and its state only
     * rewrote the text of the permanent notification, where the last one alone can be read (BULLE-V2 C8). Each group of
     * the answer is now written in Logcat ({@link GroupRefusals#TAG}), and the refusals not told yet are said in one
     * short message.
     */
    private void tellStatuses(@NonNull Resources resources, @NonNull String idUser,
                              @Nullable ArrayList<modelGroup> registeredGroups) {
        if (registeredGroups == null) {
            Log.w(GroupRefusals.TAG, "réponse d'inscription sans liste de groupes");
            return;
        }
        final java.util.LinkedHashMap<String, enumRefActionGroupSuivi> statuses = new java.util.LinkedHashMap<>();
        final java.util.HashMap<String, String> texts = new java.util.HashMap<>();
        for (modelGroup group : registeredGroups) {
            if (group == null || group.getIdGroup() == null) continue;
            if (group.getInfoUser() == null) {
                Log.w(GroupRefusals.TAG, "groupe " + group.getIdGroup() + " : HiF n'a rendu aucun membre, état inconnu");
                continue;
            }

            final enumRefActionGroupSuivi status = group.getInfoUser().getUserStatus(idUser);
            if (status == null) {
                Log.w(GroupRefusals.TAG, "groupe " + group.getIdGroup() + " : HiF ne dit pas l'état du compte");
                continue;
            }
            statuses.put(group.getIdGroup(), status);
            final String name = com.project_t48.t8.conversation.ConversationLook.is(group)
                    ? com.project_t48.t8.conversation.Conversations.titleOf(this, group)
                    : group.getName() != null && !group.getName().isEmpty() ? group.getName() : group.getIdGroup();

            final String text = switch (status) {
                // chaque état a le texte qui le dit : le serveur répond lawnLevel quand les niveaux de droit
                // diffèrent et tooManyUser quand le groupe est plein
                case banned -> resources.getString(R.string.group_register_banned, name);
                case delete -> resources.getString(R.string.group_register_deleted, name);
                case never -> resources.getString(R.string.group_register_unknown, name);
                case lawnLevel -> resources.getString(R.string.group_register_law_level, name);
                case tooManyUser -> resources.getString(R.string.group_register_too_many, name);
                case request -> resources.getString(R.string.group_register_request, name);
                case suivi -> {
                    fonctionUserPreferences.updateGroupByType(group);
                    yield null;
                }
                default -> null;
            };
            if (status == enumRefActionGroupSuivi.suivi) {
                Log.i(GroupRefusals.TAG, "groupe " + group.getIdGroup() + " connecté par HiF");
            } else {
                Log.w(GroupRefusals.TAG, "groupe " + group.getIdGroup() + " suivi sur l'appareil mais refusé par HiF : "
                        + status + " (pas de case dans le bandeau)");
            }
            if (text != null) {
                displayNotification(text);
                texts.put(group.getIdGroup(), text);
            }
        }
        // every refusal not told yet, in one short message: the notification keeps only the last one
        final StringBuilder told = new StringBuilder();
        for (String idGroup : refusals.fresh(statuses)) {
            final String text = texts.get(idGroup);
            if (text == null) continue;
            if (told.length() > 0) told.append('\n');
            told.append(text);
        }
        if (told.length() > 0) {
            Log.i(GroupRefusals.TAG, "refus dits : " + told.toString().replace('\n', ' '));
            fonctionSnackBarService.make(T8Context.getAppContext(), told.toString(), Snackbar.LENGTH_LONG).show();
        }
    }

    private void onMessageChanged(@NonNull bubbleMainChat bubble, @NonNull String current,
                                  @NonNull enumWs wsEnum, @Nullable String idGroup,
                                  @NonNull modelMessageGroup message) {
        final modelGroup connected = idGroup != null ? session.groups().get(idGroup) : null;
        if (connected == null || connected.getInfoMessage() == null) return;

        final ArrayList<modelMessageGroup> messages = connected.getInfoMessage().getMessageGroups();
        if (messages == null) return;

        if (wsEnum == enumWs.notificationPointMessageAddWs) {
            synchronized (messages) {
                for (modelMessageGroup item : messages) {
                    if (item != null && message.getIdMessage() != null
                            && message.getIdMessage().equals(item.getIdMessage())) {
                        // le serveur publie les points entiers du message, que chaque vote fait valoir selon
                        // le cercle de son votant : ajouter 1 ici montrait un point là où un vote en vaut
                        // 0,2. Un vote ne retire jamais de point : la valeur ne descend pas.
                        item.setPoints(Math.max(item.getPoints(), message.getPoints()));
                        break;
                    }
                }
            }
            // le vote d'un autre se voit tout de suite sur la ligne affichée, sans attendre qu'elle se relie
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                final ChatController view = bubble.getChat();
                final var adapter = view != null && isDisplayedGroup(bubble, idGroup) ? view.getAdapter(null) : null;
                if (adapter != null) adapter.pointsChanged(message.getIdMessage());
            });
            return;
        }

        if (idGroup.isEmpty()) return;

        // a card whose content changed (HiF CONTENUS-CHAT.md: one message updated as it goes): read again in place,
        // never counted as unread
        if (com.project_t48.t8.chat.cards.ChatCard.of(message) != null) {
            com.project_t48.t8.chat.cards.ChatCards.refresh(message.getIdMessage());
            return;
        }

        // the change of someone else's message counts on the pill of its group (BULLE-V2 C7); the text changes in place
        if (!current.equals(message.getIdUser())) bubble.countUnread(idGroup);

        // on update le message pour inclure la derniere update
        synchronized (messages) {
            for (modelMessageGroup messageGroup : messages) {
                if (messageGroup != null && message.getIdMessage() != null
                        && message.getIdMessage().equals(messageGroup.getIdMessage())) {
                    messageGroup.setUpdates(message.getUpdates());
                    break;
                }
            }
        }
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ChatController view = bubble.getChat();
            final var adapter = view != null ? view.getAdapter(null) : null;
            // seul le texte change : la ligne ne se relie pas en entier (une vidéo du message continuerait sinon
            // de s'arrêter à chaque modification) ; un message absent de la liste affichée n'a rien à rafraîchir
            if (adapter != null) adapter.textChanged(message.getIdMessage());
        });
    }

    /**
     * An announcement or an end of typing (defect D15 of the tests of 2026-11-25, HiF IL-ECRIT.md §6): the board of the
     * typists and the draft of the account's other devices take it ({@link MurmurFrames}); the notification « X écrit
     * dans G » and the avatar come once per typing that begins, never for the account itself.
     */
    private void onPresCall(@NonNull bubbleMainChat bubble, @NonNull String current,
                            @NonNull enumWs wsEnum, @NonNull modelMessageGroup message) {
        // the pill of the group shows a typing dot from the board itself (BULLE-V2 C7); the avatar passes on the head
        // once per typing that begins, then the logo of the instance comes back (UI v2 part 5)
        if (ChatState.frames().received(ChatServers.main().address(), current, wsEnum, message)) {
            session.users().await(message.getIdUser());
            final Bitmap image = session.avatars().get(message.getIdUser());
            if (image != null)
                fonctionCallHandlerSecure.runOnUiThread(() -> bubble.flashAuthor(image));
        }
        final ChatController view = bubble.getChat();
        if (view != null) view.includeMessageGroup(message);
    }

    private void onNewMessage(@NonNull bubbleMainChat bubble, @NonNull String current,
                              @Nullable String idGroup, @Nullable modelMessageGroup message) {
        if (message == null) return;
        // the message ends its author's typing there; the account's message from another device clears the draft (D15)
        ChatState.frames().message(ChatServers.main().address(), current, message);

        final Context context = T8Context.getAppContext();
        if (idGroup != null && !idGroup.isEmpty()) {
            final boolean mine = current.equals(message.getIdUser());

            // the only place sounds play, muted with the channel « Messages » (part 10)
            com.project_t48.t8.notify.Sounds.play(context, mine ? com.project_t48.t8.notify.Sounds.Sound.SENT
                    : com.project_t48.t8.notify.Sounds.Sound.RECEIVED);

            // someone else's message counts on the pill of its group, unless it is read right now (BULLE-V2 C7); the
            // account's own (written on another device) does not count: the congratulation for the number of messages
            // is removed (HiF BULLE-V2.md §4)
            if (!mine) bubble.countUnread(idGroup);
        }

        final ChatController view = bubble.getChat();
        if (view != null) view.includeMessageGroup(message);

        final modelUserWs user = session.users().await(message.getIdUser());
        if (user != null && user.getIdUser() != null) {
            final Bitmap image = session.avatars().get(user.getIdUser());
            if (image != null) {
                // the avatar passes on the head, then the logo of the instance comes back (UI v2 part 5)
                fonctionCallHandlerSecure.runOnUiThread(() -> bubble.flashAuthor(image));
            }
        }
    }

    /**
     * The bubble waits for its groups since an end of the stream, or since a registration it could not ask while the
     * stream was cut (bug of 2026-12-07): the next established stream asks them again, announced by T7 or not.
     */
    private volatile boolean waitsForStream;

    @Override
    public boolean waitsForStream() {
        return waitsForStream && !destroyed;
    }

    private void onExit(@NonNull bubbleMainChat bubble, @Nullable String idUser) {
        connectionShown = false;
        waitsForStream = true;
        Log.i(TAG, "fin du flux : bulle bloquée, ses groupes seront redemandés au retour du flux");
        bubble.setBlocked(true);
        // the stream is gone: the groups are not left on purpose, the bubble keeps them for the stream's return
        leaveAllGroups(false);

        // the stream is closed: whoever was typing is not known any more (D15)
        ChatState.murmurs().clearServer(ChatServers.main().address());
    }

    /**
     * Le nom d'un utilisateur pour une notification, ou « un inconnu » si son profil n'est pas connu.
     */
    @NonNull
    private String nameOf(@Nullable String idUser) {
        final modelUserWs user = session.users().await(idUser);
        return user != null && user.getName() != null ? user.getName()
                : T8Context.getAppContext().getString(R.string.user_unknown);
    }

    /**
     * Ce groupe est-il celui que la bulle affiche en ce moment ?
     */
    private static boolean isDisplayedGroup(@NonNull bubbleMainChat bubble, @Nullable String idGroup) {
        final ChatController view = bubble.getChat();
        final modelGroup displayed = view != null ? view.getCurrentGroup() : null;
        return displayed != null && displayed.getIdGroup() != null && displayed.getIdGroup().equals(idGroup);
    }

    /**
     * The groups the bubble left on purpose (the remove target, or the stop of the stream), forgotten by the session
     * when the service ends. Bug of 2026-12-01: HiF forgot them, the session kept them, with their lists as they were.
     */
    private final java.util.List<String> leftGroups = new java.util.concurrent.CopyOnWriteArrayList<>();

    /**
     * Leaves every group of the bubble (the remove target, the stop of the stream): HiF is told, and the session forgets
     * them when the service ends.
     *
     * <p>Bug of 2026-12-01 (« bulle fermée puis réouverture… seulement quand les deux conditions sont présentes : bulle
     * fermée et enregistrement d'un nouveau groupe »): the session kept the groups left by the target. The next bubble
     * did not register them again (they seemed joined): with nothing else to register it waited for nothing (the touch
     * on a group, fixed with that bug); with a new group registered meanwhile, the answer of that one unblocked it and
     * the old groups came back as they were left: their lists without the messages written since, nothing more coming
     * live (HiF no longer counted this device in them), and the history then put those newer messages above the old
     * ones.
     */
    @Override
    public synchronized void disconnectFromAllGroup() {
        leaveAllGroups(true);
    }

    private synchronized void leaveAllGroups(boolean forget) {
        // la bulle n'existe pas encore, ou n'existe plus : il n'y a aucun groupe à quitter
        final bubbleMainChat bubble = bubbleMainChat;
        if (bubble == null || bubble.getAdapterViewPagerGroupMessage() == null) return;

        ArrayList<String> idList = new ArrayList<String>();
        ArrayList<modelGroup> modelGroupSuivis = bubble.getAdapterViewPagerGroupMessage().getItems();
        if (modelGroupSuivis != null && !modelGroupSuivis.isEmpty()) {
            for (int i = 0; i < modelGroupSuivis.size(); i++) {
                if (!idList.contains(modelGroupSuivis.get(i).getIdGroup()))
                    idList.add(modelGroupSuivis.get(i).getIdGroup());
            }
            if (bubble.getChat() != null) bubble.getChat().refreshMessages();
            webSocketHiF.sendMsgDisconnectGroup(idList);
            if (forget) {
                leftGroups.addAll(idList);
                Log.i(DatedMerge.TAG, "groupes quittés " + idList + " : la session les oubliera à la fin de la bulle");
            }
        }
    }

    /**
     * The service ends: the groups the bubble left on purpose go from the session (after the bubble, whose list read
     * them), so that the next bubble registers them again and HiF gives them back with their messages of now.
     */
    private void forgetLeftGroups() {
        if (leftGroups.isEmpty()) return;
        final List<String> left = new ArrayList<>(leftGroups);
        leftGroups.clear();
        for (String idGroup : left) session.groups().remove(idGroup);
        Log.i(DatedMerge.TAG, "groupes quittés oubliés par la session : " + left);
    }

    @Override
    public void onStreamRestored() {
        if (destroyed) return;
        // les groupes ont été oubliés avec l'ancien flux : le groupe affiché se retient ici, avant que
        // l'inscription ne le rende (la réponse remet l'écran sur le premier groupe sans cela)
        final bubbleMainChat bubble = bubbleMainChat;
        final ChatController view = bubble != null ? bubble.getChat() : null;
        final modelGroup shown = view != null ? view.getCurrentGroup() : null;
        resumeIdGroup.set(shown != null ? shown.getIdGroup() : null);
        connectionShown = false;
        // asked now; set again if the stream is cut before the answer (onExit) or not open yet (showHeldGroups)
        waitsForStream = false;
        start();
        newGroup();
    }

    /**
     * Relit le groupe affiché après une reprise du flux : pendant la coupure le client n'a reçu ni message
     * ni vote ni modification, et le serveur ne rejoue rien. La relecture est celle de tout chargement de
     * messages ; sa fusion ajoute ce qui manque et reprend les points et les modifications
     * ({@link com.projectt48.T7.chat.MessageList#resume}). Un échec ne coupe rien : la connexion vient de revenir, et
     * l'écran garde ce que l'inscription lui a rendu.
     */
    private void reloadDisplayedGroup(@NonNull String idGroup) {
        final ArrayList<String> idGroups = new ArrayList<>();
        idGroups.add(idGroup);
        // as many messages as the list holds, for their points and changes: at least one page, at most HiF's
        final ArrayList<modelMessageGroup> held = session.groups().messages(idGroup);
        final int size = com.project_t48.t8.chat.HistoryPages.resumeSize(held == null ? 0 : held.size(),
                fonctionUserPreferences.getSizeImport());
        new fonctionLoadMessages(T8Context.getAppContext(), idGroups, size, received -> {
            final ArrayList<modelMessageGroup> messages = received.get(idGroup);
            if (messages == null) return;
            // sur l'exécuteur des événements : la fusion touche aux mêmes listes qu'eux
            try {
                wsEvents.execute(() -> {
                    try {
                        final bubbleMainChat bubble = bubbleMainChat;
                        final ChatController view = bubble != null ? bubble.getChat() : null;
                        final MessageListAdapter adapter = view != null && isDisplayedGroup(bubble, idGroup)
                                ? view.getAdapter(null) : null;
                        if (adapter != null) {
                            adapter.resume(messages);
                        } else if (session.groups().messages(idGroup) != null) {
                            // le groupe n'est plus à l'écran : la liste se met à jour, l'écran la lira à l'ouverture
                            mergeMessages(messages, new ArrayList<>(session.groups().messages(idGroup)), idGroup);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "reprise du groupe " + idGroup + " : " + e, e);
                    }
                });
            } catch (RejectedExecutionException ignored) {
                // le service est arrêté
            }
        }, reason -> Log.w(TAG, "reprise : messages du groupe " + idGroup + " non rechargés : " + reason)).send();
    }

    /**
     * « Afficher la bulle » of the permanent notification: a hidden head is laid again; a head on screen opens (owner,
     * 2026-12-07: the button did nothing while the head was shown). A blocked bubble says why in Logcat.
     */
    @Override
    public void displayBubble() {
        final bubbleMainChat bubble = bubbleMainChat;
        if (bubble == null || bubble.getMinimalView() == null) {
            Log.w(TAG, "« Afficher la bulle » : pas de bulle construite");
            return;
        }
        if (!bubble.getMinimalView().isShown()) {
            start();
            newGroup();
            return;
        }
        bubble.open("notification « Afficher la bulle »");
    }
}

