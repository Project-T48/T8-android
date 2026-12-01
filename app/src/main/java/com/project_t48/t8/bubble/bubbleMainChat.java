package com.project_t48.t8.bubble;

import static com.project_t48.t8.fonction.fonctionProtectedUser.convertDpToPixel;
import static com.project_t48.t8.webSocket.webSocketHiF.interfaceMessageGroup;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Build;
import android.graphics.Point;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.WindowMetrics;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.adapterNotificationWs;
import com.project_t48.t8.adapter.adapterViewPagerGroupMessage;
import com.project_t48.t8.chat.ChatController;
import com.project_t48.t8.chat.ServerContext;
import com.project_t48.t8.client.MainOrigin;
import com.project_t48.t8.instances.AppInstances;
import com.project_t48.t8.instances.FavouriteChat;
import com.project_t48.t8.instances.InstanceIdentityView;
import com.project_t48.t8.instances.InstanceProfiles;
import com.project_t48.t8.instances.InstanceStreams;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceCircleAnimFinish;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.service.serviceGroup;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.IntUnaryOperator;
import com.projectt48.T7.chat.TempleKey;

public class bubbleMainChat {

    private static final String TAG = BubbleLaunch.TAG;
    /** How far below the top of the usable area a bubble never placed by the user starts, in pixels (as before). */
    private static final int START_Y = 100;

    /**
     * Where the closed bubble and the remove target may sit: the screen minus the real bars and cutout (C4 of HiF
     * BULLE-V2.md). Read again at each gesture and when the screen turns.
     */
    @NonNull
    private BubbleBounds bounds = new BubbleBounds(0, 0, 0, 0);
    /** The bars and cutout last read, in pixels: left, top, right, bottom (a measured frame offset stays within them). */
    private final int[] screenInsets = new int[4];
    /**
     * Where the windows' frame starts on the screen. Zero, since they are laid out in screen coordinates
     * ({@link #screenCoordinates}); measured at the start of a gesture in case a device shifts them all the same.
     */
    private int offsetX = 0, offsetY = 0;
    /** Where the user left the closed bubble (C5): it comes back there when posed again and after a rotation. */
    @NonNull
    private BubblePosition position;
    /** True from the finger down on the closed bubble to its release: nothing else moves the bubble meanwhile. */
    private boolean gestureActive = false;
    /** The bottom margin given to the opened bubble for the keyboard (C3), in pixels. */
    private int keyboardMargin = 0;
    private final View bubbleRoot;
    @NonNull
    private final WindowManager.LayoutParams params;
    private final ImageView minimalView;

    private final ImageView notificationView;
    private final RecyclerView recyclerview;
    private final ConstraintLayout includeNotification, layout_notification;
    private final TextView nbNotification;
    private final WindowManager mWindowManager;
    private final bubbleRemoveChat removeChat;
    private final Context context;
    @NonNull
    private final ChatController chat;
    @NonNull
    private final com.project_t48.t8.adapter.adapterViewPagerGroupMessage adapterViewPagerGroupMessage;
    @NonNull
    private final adapterNotificationWs notificationWs;
    private final View widget;
    /**
     * Vrai tant que le flux est coupé : la bulle ne s'ouvre pas. Écrit par le fil des événements, lu
     * par le fil d'affichage.
     */
    private volatile boolean clearAndBlock = true;
    /**
     * Vrai entre l'ajout de la fenêtre et son retrait. {@code isAttachedToWindow()} ne convient pas :
     * il reste faux jusqu'au premier dessin, alors que le gestionnaire de fenêtres connaît déjà la vue.
     */
    private boolean added = false;
    /**
     * L'animation de position en cours : une seule à la fois, pour que deux minuteurs ne se disputent
     * pas la position, et annulée avec la bulle.
     */
    @Nullable
    private ValueAnimator moveAnimator;
    private int x_init_cord = 0, y_init_cord = 0, x_init_margin = 0, y_init_margin = 0, remove_img_width = 0, remove_img_height = 0;

    // ------------------------------------------------------------------ one pane per server (HiF DISCUSSION.md phase 3)

    /** The key of the main server's pane; a favourite's is its canonical address. */
    private static final String MAIN_KEY = "";

    /**
     * What the opened bubble shows of one server (owner, 2026-11-17: « une seule bulle lorsque c'est fermé, puis lors
     * de l'ouverture une bulle par serveur »): its groups, its chat, its bubble in the column. Servers are never mixed:
     * a favourite's pane has its own session, its own server, its own views.
     */
    private static final class Pane {
        final String key;
        final View view;
        final ChatController chat;
        final adapterViewPagerGroupMessage tabs;
        final ImageView button;
        @Nullable
        final FavouriteChat feed;

        Pane(@NonNull String key, @NonNull View view, @NonNull ChatController chat, @NonNull adapterViewPagerGroupMessage tabs,
             @NonNull ImageView button, @Nullable FavouriteChat feed) {
            this.key = key;
            this.view = view;
            this.chat = chat;
            this.tabs = tabs;
            this.button = button;
            this.feed = feed;
        }
    }

    /** The panes, the main server's first, then the favourites in the order chosen. */
    private final LinkedHashMap<String, Pane> panes = new LinkedHashMap<>();
    /** The head of the closed bubble: the logo of the instance shown last (UI v2 part 5). */
    private BubbleHead head;
    /** « Fermer » of the opened bubble (BULLE-V2 C10). */
    private android.widget.Button closeButton;
    /** The pane the opened bubble shows (the closed bubble always holds the main server's, as before). */
    private String shownKey = MAIN_KEY;
    /** Vrai tant que le panneau est ouvert. */
    private boolean expanded = false;
    private final LayoutInflater inflater;
    private final View serverColumnScroll;
    private final LinearLayout serverColumn;
    private final ViewGroup serverPanes;

    public bubbleMainChat(@NonNull Context context,
                          @NonNull ChatSession session,
                          @NonNull LayoutInflater inflater,
                          WindowManager manager,
                          bubbleRemoveChat removeChat,
                          com.project_t48.t8.adapter.adapterViewPagerGroupMessage.clickListenerServiceMessageGroup serviceMessageGroup) {
        this.mWindowManager = manager;
        this.context = context;
        bubbleRoot = inflater.inflate(R.layout.custom_widget, null);
        this.removeChat = removeChat;
        this.inflater = inflater;
        serverColumnScroll = bubbleRoot.findViewById(R.id.serverColumnScroll);
        serverColumn = bubbleRoot.findViewById(R.id.serverColumn);
        serverPanes = bubbleRoot.findViewById(R.id.serverPanes);

        notificationWs = new adapterNotificationWs(context, session);

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        // LEFT et non START : x et y sont ici des coordonnées absolues, calculées à partir des
        // déplacements du doigt. START ferait basculer l'origine à droite en locale RTL, et la
        // bulle partirait du mauvais côté à chaque geste.
        params.gravity = Gravity.TOP | Gravity.LEFT;
        // the position is in screen coordinates, as the finger's: the bars are taken off by BubbleBounds (C4)
        screenCoordinates(params);
        position = BubblePosition.load(context);
        refreshBounds();
        params.x = bounds.leftX();
        params.y = bounds.top() + START_Y;
        Log.i(TAG, "bulle posée : " + (position.known()
                ? "position retenue, bord " + (position.right() ? "droit" : "gauche") + ", hauteur " + position.fraction()
                : "aucune position retenue, en haut à gauche"));
        minimalView = bubbleRoot.findViewById(R.id.image_view);
        widget = bubbleRoot.findViewById(R.id.widget);
        widget.setBackgroundColor(context.getColor(android.R.color.transparent));
        widget.setVisibility(View.GONE);
        minimalView.setVisibility(View.GONE);

        // les teintes du thème (panneaux blancs ou bleu-gris, compteur) sont dans custom_widget.xml ; seule la
        // couleur d'accent, choix de l'utilisateur, se pose ici
        layout_notification = bubbleRoot.findViewById(R.id.layout_notification);
        fonctionUserPreferences.tintAccent(layout_notification);

        includeNotification = bubbleRoot.findViewById(R.id.LinearViewNotification);
        includeNotification.setVisibility(View.GONE);

        notificationView = bubbleRoot.findViewById(R.id.imageNotification);
        notificationView.setVisibility(View.GONE);

        nbNotification = bubbleRoot.findViewById(R.id.nbNotification);
        nbNotification.setVisibility(View.GONE);

        notificationView.setOnClickListener(view -> setVisibilityNotificationView(includeNotification.getVisibility() != View.VISIBLE));

        RecyclerView recyclerViewNotificationList = bubbleRoot.findViewById(R.id.ListViewNotification);
        recyclerViewNotificationList.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));

        recyclerViewNotificationList.setAdapter(notificationWs);

        // the head of UI v2 part 5: the logo of the instance shown last, ringed by the ambiance
        head = new BubbleHead(minimalView);
        head.showInstance(MainOrigin.address(), true);
        // the opened bubble: its panel of glass, « Fermer » (BULLE-V2 C10)
        final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(context);
        bubbleRoot.findViewById(R.id.LinearViewService).setBackground(look.window());
        closeButton = bubbleRoot.findViewById(R.id.bubble_close);
        com.project_t48.t8.design.ActionButton.dress(closeButton, com.project_t48.t8.design.WaveWindow.Kind.NEUTRAL);
        closeButton.setOnClickListener(v -> {
            android.util.Log.i("T8Bubble", "bulle repliée par « Fermer »");
            reduceLayout();
        });

        recyclerview = bubbleRoot.findViewById(R.id.tabService);

        chat = ChatController.create(context, bubbleRoot.findViewById(R.id.include_activity_message), session);

        recyclerview.setVisibility(View.GONE);
        adapterViewPagerGroupMessage = new adapterViewPagerGroupMessage(context, session,
                serviceMessageGroup,
                minimalView);

        recyclerview.setAdapter(adapterViewPagerGroupMessage);
        chat.setOnGroupShown(group -> adapterViewPagerGroupMessage.showChosen(group.getIdGroup()));
        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false);
        recyclerview.setLayoutManager(linearLayoutManager);
        panes.put(MAIN_KEY, new Pane(MAIN_KEY, bubbleRoot.findViewById(R.id.mainPane), chat, adapterViewPagerGroupMessage,
                serverButton(MAIN_KEY), null));
        implementTouchListenerToFloatingWidgetView();
        // the closed bubble changes size when it shows, when it closes and when its counter grows: it is put back at
        // its edge each time, or it would overflow the right edge (C5)
        bubbleRoot.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) placeClosed("taille changée");
        });
        // the opened bubble keeps its input bar above the keyboard (C3): the window shrinks (adjustResize), and where a
        // device lets the keyboard cover it all the same, the bubble takes the covered height as a bottom margin
        ViewCompat.setOnApplyWindowInsetsListener(bubbleRoot, (v, insets) -> {
            applyKeyboardMargin(expanded ? insets.getInsets(WindowInsetsCompat.Type.ime()).bottom : 0);
            return insets;
        });
        // la fenêtre est posée en dernier : une exception plus haut ne laisse pas de bulle fantôme à l'écran
        mWindowManager.addView(bubbleRoot, params);
        added = true;
        try {
            reduceLayout();
        } catch (RuntimeException e) {
            remove();
            throw e;
        }
        // a screen opened from the bubble folds it first, or it opens underneath (G9)
        BubbleLaunch.attach(folding);
    }

    /** How a screen opened from the bubble folds it (G9 of the tests of 2026-11-25). */
    private final Runnable folding = this::reduceLayout;

    /**
     * Bloque ou débloque la bulle. Bloquée, elle se réduit : le flux est coupé, il n'y a rien à ouvrir.
     */
    public void setBlocked(boolean blocked) {
        clearAndBlock = blocked;
        if (blocked) reduceLayout();
    }

    public adapterNotificationWs getNotificationWs() {
        return notificationWs;
    }

    public TextView getNbNotification() {
        return nbNotification;
    }

    /** The avatar of an author passes on the head (a message, a typing that begins), then the logo comes back. */
    public void flashAuthor(@Nullable android.graphics.Bitmap avatar) {
        head.flash(avatar);
    }

    public ImageView getMinimalView() {
        return minimalView;
    }

    public View getWidget() {
        return widget;
    }

    public void setVisibilityNotificationView(boolean visibilityNotification) {
        if (includeNotification != null && recyclerview != null && notificationView != null) {
            notificationView.setVisibility(View.VISIBLE);
            nbNotification.setVisibility(View.VISIBLE);
            if (visibilityNotification) {
                ExpanseView();
                new fonctionModificationInterface(T8Context.getAppContext(), null).playCircleAnimation(includeNotification, includeNotification.getBackground(), R.color.color_Red_Light, false, true, new interfaceCircleAnimFinish() {
                    @Override
                    public void animateFinish() {
                        fonctionCallHandlerSecure.runOnUiThread(() -> {
                            // le compteur est remis à zéro : il reprend la couleur du thème
                            nbNotification.setActivated(false);
                            nbNotification.setText("0");
                        });

                    }
                });
            } else {
                includeNotification.setVisibility(View.GONE);

            }
        }
    }

    public com.project_t48.t8.adapter.adapterViewPagerGroupMessage getAdapterViewPagerGroupMessage() {
        return adapterViewPagerGroupMessage;
    }

    public ChatController getChat() {
        return chat;
    }

    /**
     * The main server's pane comes in front (a group of the main server is being opened: from the list of groups or a
     * notification of the panel).
     */
    public void showMain() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (expanded) show(MAIN_KEY);
            else shownKey = MAIN_KEY;
        });
    }

    /**
     * Opens the bubble on the pane of the favourite {@code server} (a notification of its messages was touched), the
     * group {@code idGroup} shown as soon as that server's stream connected it.
     */
    public void showServer(@NonNull String server, @Nullable String idGroup) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final String key = TempleKey.server(server);
            shownKey = key;
            if (!expanded) {
                ExpanseView();
            } else {
                syncPanes();
                show(shownKey);
            }
            final Pane pane = panes.get(key);
            if (pane != null && pane.feed != null) pane.feed.open(idGroup);
        });
    }

    /** The bubble of a server in the column: its logo (the T8 logo for a server without one), a tap opens its pane. */
    @NonNull
    private ImageView serverButton(@NonNull String key) {
        final ImageView button = new ImageView(inflater.getContext());
        button.setScaleType(ImageView.ScaleType.FIT_CENTER);
        // a round micro-card; the server shown is the chosen one (show)
        button.setBackground(com.project_t48.t8.design.Look.of(context).micro(true));
        com.project_t48.t8.design.Look.round(button);
        final int padding = (int) convertDpToPixel(5, context);
        button.setPadding(padding, padding, padding, padding);
        button.setOnClickListener(v -> show(key));
        return button;
    }

    /** Its name and its logo, as its card gave them last (they may have changed since the bubble opened). */
    private void dress(@NonNull Pane pane) {
        final boolean main = MAIN_KEY.equals(pane.key);
        final String address = main ? MainOrigin.address() : pane.key;
        final String title = InstanceIdentityView.title(address);
        pane.button.setContentDescription(main ? context.getString(R.string.instance_view_main, title) : title);
        final String logo = InstanceProfiles.of(address).logoUrl();
        if (logo.isEmpty()) {
            pane.button.setVisibility(View.VISIBLE);
            pane.button.setImageResource(main ? R.drawable.t8 : R.drawable.question_answer);
        } else {
            InstanceIdentityView.showLogo(pane.button, logo);
        }
    }

    /**
     * The panes follow the favourites that have their stream now (within what the account's circle allows), in their
     * order: a new one gets its pane, a dropped one loses it. Then the column is laid out again.
     */
    private void syncPanes() {
        final List<String> wanted = new ArrayList<>();
        for (String favourite : AppInstances.favourites()) {
            final String key = TempleKey.server(favourite);
            if (!key.isEmpty() && InstanceStreams.live(key) && !wanted.contains(key)) wanted.add(key);
        }
        for (String key : new ArrayList<>(panes.keySet())) {
            if (MAIN_KEY.equals(key) || wanted.contains(key)) continue;
            final Pane gone = panes.remove(key);
            if (gone != null) release(gone);
        }
        for (String key : wanted) {
            if (panes.containsKey(key)) continue;
            try {
                panes.put(key, favouritePane(key));
            } catch (RuntimeException e) {
                android.util.Log.w("bubbleMainChat", "pane of " + key + " not built: " + e);
            }
        }
        serverColumn.removeAllViews();
        final List<String> order = new ArrayList<>();
        order.add(MAIN_KEY);
        order.addAll(wanted);
        final int side = (int) convertDpToPixel(46, context);
        final int gap = (int) convertDpToPixel(6, context);
        for (String key : order) {
            final Pane pane = panes.get(key);
            if (pane == null) continue;
            dress(pane);
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(side, side);
            params.setMargins(0, gap, 0, gap);
            serverColumn.addView(pane.button, params);
        }
        if (!panes.containsKey(shownKey)) shownKey = MAIN_KEY;
        serverColumnScroll.setVisibility(expanded && panes.size() > 1 ? View.VISIBLE : View.GONE);
    }

    /** A favourite's pane: its own session and server, its views built in a context that reads its files there. */
    @NonNull
    private Pane favouritePane(@NonNull String key) {
        final FavouriteChat feed = new FavouriteChat(key);
        final ServerContext paneContext = new ServerContext(inflater.getContext(), feed.chatServer(), feed.session());
        final View view = LayoutInflater.from(paneContext).inflate(R.layout.bubble_server_pane, serverPanes, false);
        view.setVisibility(View.GONE);
        serverPanes.addView(view);
        final ChatController paneChat;
        try {
            paneChat = ChatController.create(paneContext, view.findViewById(R.id.paneChat), feed.session(),
                    feed.chatServer());
        } catch (RuntimeException e) {
            serverPanes.removeView(view);
            throw e;
        }
        final adapterViewPagerGroupMessage paneTabs = new adapterViewPagerGroupMessage(paneContext, feed.session(),
                feed::display, minimalView, feed.chatServer()::idUser);
        final RecyclerView tabsView = view.findViewById(R.id.paneTabs);
        tabsView.setLayoutManager(new LinearLayoutManager(paneContext, LinearLayoutManager.HORIZONTAL, false));
        tabsView.setAdapter(paneTabs);
        feed.attach(paneChat, paneTabs);
        paneChat.setOnGroupShown(group -> paneTabs.showChosen(group.getIdGroup()));
        return new Pane(key, view, paneChat, paneTabs, serverButton(key), feed);
    }

    /** A pane leaves: its chat closes, its stream is no longer followed, its views go. */
    private void release(@NonNull Pane pane) {
        if (pane.feed != null) pane.feed.detach();
        pane.chat.release();
        if (pane.view.getParent() == serverPanes) serverPanes.removeView(pane.view);
        if (pane.button.getParent() == serverColumn) serverColumn.removeView(pane.button);
    }

    /** The opened bubble shows the pane of {@code key}: the others are hidden, its bubble in the column is lit. */
    private void show(@NonNull String key) {
        final Pane target = panes.get(key);
        if (target == null) return;
        shownKey = key;
        // the head shows the logo of the instance shown last (owner, 2026-12-01: « Logo de l'instance »)
        final boolean main = MAIN_KEY.equals(key);
        head.showInstance(main ? MainOrigin.address() : key, main);
        for (Pane pane : panes.values()) {
            final boolean shown = pane == target;
            pane.view.setVisibility(shown ? View.VISIBLE : View.GONE);
            final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(context);
            pane.button.setBackground(shown ? look.chosenPill() : look.micro(true));
            pane.button.setSelected(shown);
            if (pane.feed != null) pane.feed.visible(expanded && shown);
        }
    }

    /** The closed bubble holds the main server's pane, as before the panes existed; the opened one comes back. */
    private void showClosed() {
        for (Pane pane : panes.values()) {
            pane.view.setVisibility(MAIN_KEY.equals(pane.key) ? View.VISIBLE : View.GONE);
            if (pane.feed != null) pane.feed.visible(false);
        }
    }

    private void ExpanseView() {
        if (recyclerview != null) {
            if (!expanded && !clearAndBlock) {
                expanded = true;
                cancelMoveAnimation();
                // params garde la position de la bulle : reduceLayout() la lui rend à la fermeture
                final WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        0,
                        PixelFormat.TRANSLUCENT);
                // the input bar stays above the keyboard (C3): nothing was asked before, and Android chose
                @SuppressWarnings("deprecation") final int resize = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
                layoutParams.softInputMode = resize;
                recyclerview.setVisibility(View.VISIBLE);
                // behind the opened bubble, the veil of the ambiance with its grain, on every device: T8 cannot
                // capture the screen of another application (owner, BULLE-V2.md Q3); « Fermer » shows
                widget.setBackground(com.project_t48.t8.design.Look.of(context).veil());
                closeButton.setVisibility(View.VISIBLE);
                // one bubble per server in the column, the pane opened last in front
                syncPanes();
                show(shownKey);
                minimalView.getLayoutParams().height = (int) convertDpToPixel(50, context);
                minimalView.getLayoutParams().width = (int) convertDpToPixel(50, context);

                minimalView.requestLayout();
                if (added) mWindowManager.updateViewLayout(bubbleRoot, layoutParams);
                ViewCompat.requestApplyInsets(bubbleRoot);
            }
        }
    }

    /**
     * Retire la bulle de l'écran.
     *
     * <p>{@code removeView} lève une {@code IllegalArgumentException} sur une vue déjà retirée :
     * le service pouvant s'arrêter deux fois, la vérification n'est pas de trop. L'animation en cours
     * est arrêtée avec elle : son prochain pas mettrait à jour une fenêtre qui n'existe plus.
     *
     * <p>Le chat est fermé avec la bulle (sans effet s'il l'est déjà) : il retenait sinon le contexte et
     * les écouteurs de ses vues, et répondait encore aux événements du flux qui arrivent après le retrait.
     */
    public void remove() {
        BubbleLaunch.detach(folding);
        cancelMoveAnimation();
        if (head != null) head.release();
        // every pane closes with the bubble: the main server's chat, and each favourite's with its stream followed
        for (Pane pane : new ArrayList<>(panes.values())) {
            if (pane.feed != null) pane.feed.detach();
            pane.chat.release();
        }
        chat.release();
        if (!added) return;
        added = false;
        try {
            mWindowManager.removeView(bubbleRoot);
        } catch (IllegalArgumentException ignored) {
            // déjà retirée par le système
        }
    }

    /**
     * Applique la position à la fenêtre, si elle existe encore : un rappel d'animation ou un
     * événement du flux peut arriver après le retrait de la bulle.
     */
    private void updateBubble(@NonNull WindowManager.LayoutParams layoutParams) {
        if (added) mWindowManager.updateViewLayout(bubbleRoot, layoutParams);
    }

    private void cancelMoveAnimation() {
        final ValueAnimator animator = moveAnimator;
        moveAnimator = null;
        if (animator != null) animator.cancel();
    }

    /**
     * Lays a window of the bubble out in screen coordinates, the finger's (C4 of HiF BULLE-V2.md): its x and y count from
     * the top left of the screen, and {@link BubbleBounds} takes the real bars and cutout off. Before, the frame started
     * wherever Android put it (below the status bar or not, depending on the version) and a status bar of 25 dp was
     * assumed. Used by the closed bubble and the remove target, never by the opened bubble, which fits the bars itself.
     */
    static void screenCoordinates(@NonNull WindowManager.LayoutParams layoutParams) {
        layoutParams.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            layoutParams.setFitInsetsTypes(0);
            layoutParams.setFitInsetsSides(0);
            layoutParams.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        } else {
            layoutParams.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
    }

    /**
     * Reads the screen and its bars again (C4): the whole screen, minus the status bar, the navigation bar and the
     * cutout, wherever they are. Before, a status bar of 25 dp was assumed and, from Android 11, the navigation bar
     * counted as usable: the bubble and the remove target could slide under it.
     */
    private void refreshBounds() {
        final int width, height;
        final int insetLeft, insetTop, insetRight, insetBottom;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            final WindowMetrics metrics = mWindowManager.getCurrentWindowMetrics();
            final Rect screen = metrics.getBounds();
            final android.graphics.Insets bars = metrics.getWindowInsets().getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            width = screen.width();
            height = screen.height();
            insetLeft = bars.left;
            insetTop = bars.top;
            insetRight = bars.right;
            insetBottom = bars.bottom;
        } else {
            // Android 10: the application size leaves the navigation bar out, the real size keeps it
            final Display display = mWindowManager.getDefaultDisplay();
            final Point real = new Point();
            final Point app = new Point();
            display.getRealSize(real);
            display.getSize(app);
            width = real.x;
            height = real.y;
            insetLeft = 0;
            insetTop = statusBarHeightBeforeR();
            insetRight = Math.max(0, real.x - app.x);
            insetBottom = Math.max(0, real.y - app.y);
        }
        screenInsets[0] = insetLeft;
        screenInsets[1] = insetTop;
        screenInsets[2] = insetRight;
        screenInsets[3] = insetBottom;
        final BubbleBounds read = BubbleBounds.of(width, height, insetLeft, insetTop, insetRight, insetBottom,
                offsetX, offsetY);
        if (!read.equals(bounds)) {
            Log.i(TAG, "écran " + width + "×" + height + " px, barres et encoche : gauche " + insetLeft + ", haut "
                    + insetTop + ", droite " + insetRight + ", bas " + insetBottom + " ; écart du cadre " + offsetX + ","
                    + offsetY + " ; zone de la bulle " + read);
        }
        bounds = read;
    }

    /**
     * The status bar height on Android 10, where the window metrics do not exist: the system's own dimension, else 24 dp
     * (its usual value).
     */
    @SuppressLint({"DiscouragedApi", "InternalInsetResource"})
    private int statusBarHeightBeforeR() {
        final int id = context.getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (id > 0) return context.getResources().getDimensionPixelSize(id);
        return (int) Math.ceil(24 * context.getResources().getDisplayMetrics().density);
    }

    /**
     * Measures where the window frame starts on the screen, at the start of a gesture: it should be the top left of the
     * screen ({@link #screenCoordinates}), but a device may shift it. Taken only when the bubble is still (no animation
     * whose last step Android has not laid out yet) and when the offset stays within the bars, where a frame can start.
     */
    private void measureFrameOffset() {
        if (!added || expanded || moveAnimator != null || !bubbleRoot.isLaidOut()) return;
        final WindowManager.LayoutParams layoutParams = (WindowManager.LayoutParams) bubbleRoot.getLayoutParams();
        final int[] onScreen = new int[2];
        bubbleRoot.getLocationOnScreen(onScreen);
        final int x = onScreen[0] - layoutParams.x;
        final int y = onScreen[1] - layoutParams.y;
        if (x == offsetX && y == offsetY) return;
        if (x < 0 || y < 0 || x > Math.max(screenInsets[0], screenInsets[2]) || y > screenInsets[1]) {
            Log.w(TAG, "écart du cadre mesuré " + x + "," + y + " hors des barres : ignoré");
            return;
        }
        Log.i(TAG, "écart du cadre de la bulle : " + x + "," + y + " (il était " + offsetX + "," + offsetY + ")");
        offsetX = x;
        offsetY = y;
    }

    /**
     * The screen turned, or changed size (C5): its bars are read again, and the closed bubble goes back to its edge, at
     * the same share of the height. The opened bubble fills the screen by itself. Called by the service, on the main
     * thread.
     */
    public void onScreenChanged() {
        if (!added) return;
        // the offset measured belongs to the former orientation: it is measured again at the next gesture
        offsetX = 0;
        offsetY = 0;
        refreshBounds();
        placeClosed("écran tourné");
    }

    /**
     * Puts the closed bubble back at the edge and height where the user left it ({@link #position}); never placed, it
     * stays where it is, kept inside the screen. Nothing happens while the bubble is open, held or animated.
     */
    private void placeClosed(@NonNull String why) {
        if (!added || expanded || gestureActive || moveAnimator != null) return;
        final int width = bubbleRoot.getWidth();
        final int height = bubbleRoot.getHeight();
        if (width == 0 || height == 0) return;
        final int x = position.known() && position.right() ? bounds.rightX(width) : bounds.leftX();
        final int y = position.known() ? bounds.yAt(position.fraction(), height) : bounds.clampY(params.y, height);
        if (x == params.x && y == params.y) return;
        Log.i(TAG, "bulle replacée (" + why + ") : " + x + "," + y + " pour " + width + "×" + height + " px");
        params.x = x;
        params.y = y;
        updateBubble(params);
    }

    /** The bottom margin of the opened bubble for the keyboard (C3), logged when it changes. */
    private void applyKeyboardMargin(int margin) {
        if (margin == keyboardMargin) return;
        keyboardMargin = margin;
        bubbleRoot.setPadding(bubbleRoot.getPaddingLeft(), bubbleRoot.getPaddingTop(), bubbleRoot.getPaddingRight(), margin);
        Log.i(TAG, margin > 0 ? "clavier : la bulle ouverte se relève de " + margin + " px"
                : "clavier : plus de marge sous la bulle");
    }

    public void reduceLayout() {

        if (minimalView != null &&
                recyclerview != null &&
                mWindowManager != null
        ) {
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                minimalView.getLayoutParams().height = (int) convertDpToPixel(65, context);
                minimalView.getLayoutParams().width = (int) convertDpToPixel(65, context);
                minimalView.requestLayout();
                expanded = false;
                widget.setBackgroundColor(context.getColor(android.R.color.transparent));
                closeButton.setVisibility(View.GONE);
                recyclerview.setVisibility(View.GONE);
                serverColumnScroll.setVisibility(View.GONE);
                showClosed();
                setVisibilityNotificationView(false);
                cancelMoveAnimation();
                applyKeyboardMargin(0);
                updateBubble(params);
            });
        }

    }

    private void longClick() {

        placeTarget(removeChat.getRemoveRoot().getWidth(), removeChat.getRemoveRoot().getHeight());
    }

    /** The remove target, {@code width} × {@code height}, centred against the bottom of the usable area (C4). */
    private void placeTarget(int width, int height) {
        final WindowManager.LayoutParams param_remove = (WindowManager.LayoutParams) removeChat.getRemoveRoot().getLayoutParams();
        param_remove.x = bounds.targetX(width);
        param_remove.y = bounds.targetY(height);
        removeChat.update(param_remove);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void implementTouchListenerToFloatingWidgetView() {
        minimalView.setOnTouchListener(new View.OnTouchListener() {

            // Handler() sans Looper est déprécié depuis Android 11, et ambigu : il prend celui du
            // thread courant, qui n'est pas garanti d'en avoir un
            final Handler handler_longClick = new Handler(Looper.getMainLooper());
            // la tolérance du système : 5 pixels, ce n'est que 2 dp sur un écran dense, et un doigt qui
            // bouge à peine faisait d'un appui un déplacement
            final int touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
            long time_start = 0, time_end = 0;
            boolean isLongclick = false, inBounded = false;
            /**
             * Vrai quand le geste a commencé sur la bulle réduite. Ouverte, la fenêtre occupe tout l'écran : la
             * déplacer avec le doigt décalait tout le panneau du chat hors de l'écran, et le rebond le collait à
             * un bord. Le geste n'y est alors qu'un toucher, qui referme le panneau.
             */
            boolean draggable = true;
            final Runnable runnable_longClick = new Runnable() {
                @Override
                public void run() {

                    isLongclick = true;
                    removeChat.getRemoveRoot().setVisibility(View.VISIBLE);
                    longClick();
                }
            };

            @Override
            public boolean onTouch(View v, @NonNull MotionEvent event) {
                WindowManager.LayoutParams layoutParams = (WindowManager.LayoutParams) bubbleRoot.getLayoutParams();

                int x_cord = (int) event.getRawX();
                int y_cord = (int) event.getRawY();
                int x_cord_Destination, y_cord_Destination;

                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN -> {
                        // une bulle immobile dit où son cadre commence ; l'écran a pu tourner depuis le geste précédent
                        measureFrameOffset();
                        refreshBounds();
                        // reprendre la bulle arrête le rebond en cours
                        cancelMoveAnimation();
                        time_start = System.currentTimeMillis();
                        draggable = !expanded;
                        gestureActive = draggable;
                        if (draggable) handler_longClick.postDelayed(runnable_longClick, 600);
                        remove_img_width = removeChat.getRemoveImg().getLayoutParams().width;
                        remove_img_height = removeChat.getRemoveImg().getLayoutParams().height;
                        x_init_cord = x_cord;
                        y_init_cord = y_cord;
                        x_init_margin = layoutParams.x;
                        y_init_margin = layoutParams.y;
                    }
                    case MotionEvent.ACTION_MOVE -> {
                        if (!draggable) break;
                        int x_diff_move = x_cord - x_init_cord;
                        int y_diff_move = y_cord - y_init_cord;
                        x_cord_Destination = x_init_margin + x_diff_move;
                        y_cord_Destination = y_init_margin + y_diff_move;
                        if (isLongclick) {
                            // the zone is read in the windows' coordinates, the bars taken off (C4)
                            if (bounds.inRemoveZone(x_cord - offsetX, y_cord - offsetY, remove_img_width, remove_img_height)) {
                                inBounded = true;

                                // largeur et hauteur étaient interverties : l'abscisse se calcule
                                // sur la largeur, l'ordonnée sur la hauteur
                                final int grownWidth = (int) (remove_img_width * BubbleBounds.REMOVE_REACH);
                                final int grownHeight = (int) (remove_img_height * BubbleBounds.REMOVE_REACH);
                                int x_cord_remove = bounds.targetX(grownWidth);
                                int y_cord_remove = bounds.targetY(grownHeight);

                                if (removeChat.getRemoveImg().getLayoutParams().height == remove_img_height) {
                                    removeChat.getRemoveImg().getLayoutParams().height = grownHeight;
                                    removeChat.getRemoveImg().getLayoutParams().width = grownWidth;
                                    placeTarget(grownWidth, grownHeight);
                                }

                                layoutParams.x = x_cord_remove + (Math.abs(removeChat.getRemoveRoot().getWidth() - minimalView.getWidth())) / 2;
                                layoutParams.y = y_cord_remove + (Math.abs(removeChat.getRemoveRoot().getHeight() - minimalView.getHeight())) / 2;

                                updateBubble(layoutParams);
                                break;
                            } else {
                                inBounded = false;
                                removeChat.getRemoveImg().getLayoutParams().height = remove_img_height;
                                removeChat.getRemoveImg().getLayoutParams().width = remove_img_width;
                                placeTarget(removeChat.getRemoveRoot().getWidth(), removeChat.getRemoveRoot().getHeight());
                            }
                            layout_notification.setVisibility(View.GONE);
                        }
                        layoutParams.x = x_cord_Destination;
                        layoutParams.y = y_cord_Destination;
                        updateBubble(layoutParams);
                    }
                    case MotionEvent.ACTION_UP -> {
                        gestureActive = false;
                        isLongclick = false;
                        layout_notification.setVisibility(View.VISIBLE);
                        removeChat.getRemoveRoot().setVisibility(View.GONE);
                        removeChat.getRemoveImg().getLayoutParams().height = remove_img_height;
                        removeChat.getRemoveImg().getLayoutParams().width = remove_img_width;
                        handler_longClick.removeCallbacks(runnable_longClick);
                        if (inBounded) {
                            inBounded = false;

                            if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, T8Context.getAppContext())) {
                                if (interfaceMessageGroup != null) {
                                    interfaceMessageGroup.disconnectFromAllGroup();
                                }
                                T8Context.getAppContext().stopService(new Intent(T8Context.getAppContext(), serviceGroup.class));
                            }
                            break;
                        }
                        int x_diff = x_cord - x_init_cord;
                        int y_diff = y_cord - y_init_cord;
                        if (Math.abs(x_diff) < touchSlop && Math.abs(y_diff) < touchSlop) {
                            time_end = System.currentTimeMillis();
                            if ((time_end - time_start) < 300) {
                                // un appui court est un clic : le déclarer permet aux services
                                // d'accessibilité de le provoquer eux-mêmes
                                v.performClick();
                                if (clearAndBlock) {
                                    reduceLayout();
                                    shake();
                                } else {
                                    if (!expanded) ExpanseView();
                                    else reduceLayout();
                                }
                            }
                        }
                        // le panneau ouvert ne bouge pas : seul le toucher compte
                        if (!draggable) break;
                        // kept between the real bars, not under a status bar assumed 25 dp high (C4)
                        layoutParams.y = bounds.clampY(y_init_margin + y_diff, bubbleRoot.getHeight());
                        inBounded = false;
                        // a bubble moved by the finger is remembered where it lands (C5); a touch leaves it as it is
                        if (Math.abs(x_diff) >= touchSlop || Math.abs(y_diff) >= touchSlop) {
                            savePosition(x_cord - offsetX, layoutParams.y);
                        }
                        resetPosition(x_cord - offsetX);
                    }
                    // le système interrompt le geste (volet tiré, geste de navigation) : plus d'ACTION_UP à
                    // attendre, la croix de suppression et l'appui long en attente se défont ici
                    case MotionEvent.ACTION_CANCEL -> {
                        gestureActive = false;
                        handler_longClick.removeCallbacks(runnable_longClick);
                        isLongclick = false;
                        inBounded = false;
                        layout_notification.setVisibility(View.VISIBLE);
                        removeChat.getRemoveRoot().setVisibility(View.GONE);
                        removeChat.getRemoveImg().getLayoutParams().height = remove_img_height;
                        removeChat.getRemoveImg().getLayoutParams().width = remove_img_width;
                    }
                    default -> {
                    }
                }
                return true;
            }
        });
    }

    /**
     * Secoue la bulle : elle est bloquée, le toucher ne l'ouvre pas.
     */
    private void shake() {
        if (!added) return;
        final int position = bubbleRoot.getWidth() + fonctionModificationInterface.convertDpToPx(context, 8);
        final int startX = ((WindowManager.LayoutParams) bubbleRoot.getLayoutParams()).x;
        final long step = 50;
        // treize pas sur une seconde, un côté puis l'autre, puis retour à la position de départ
        animateX(tick -> startX + (int) bounceValue(step, tick % 2 == 0 ? position : -position), startX, 1000, 13);
    }

    /**
     * Reset position.
     *
     * @param x_cord_now the x cord now
     */
    private void resetPosition(int x_cord_now) {
        if (!bounds.rightSide(x_cord_now)) {
            moveToLeft(x_cord_now);
        } else {
            moveToRight(x_cord_now);

        }

    }

    /** Remembers where the finger left the closed bubble: its edge and its share of the usable height (C5). */
    private void savePosition(int x, int y) {
        position = new BubblePosition(bounds.rightSide(x), bounds.fractionOf(y, bubbleRoot.getHeight()));
        position.save(context);
        Log.i(TAG, "position retenue : bord " + (position.right() ? "droit" : "gauche") + ", hauteur "
                + position.fraction());
    }

    /**
     * Move to left.
     *
     * @param x_cord_now the x cord now
     */
    private void moveToLeft(final int x_cord_now) {
        // the same rebound as before, against the left edge of the usable area (0 when no bar is on the left)
        final int edge = bounds.leftX();
        final int x = bounds.right() - x_cord_now;
        animateX(step -> edge - (int) bounceValue(step, x), edge, 500, 100);
    }

    /**
     * Move to right.
     *
     * @param x_cord_now the x cord now
     */
    private void moveToRight(final int x_cord_now) {
        // the same rebound as before, against the right edge of the usable area (the screen's when no bar is there)
        final int edge = bounds.right();
        final int x = x_cord_now - bounds.leftX();
        animateX(step -> edge + (int) bounceValue(step, x) - bubbleRoot.getWidth(),
                bounds.rightX(bubbleRoot.getWidth()), 500, 100);
    }

    /**
     * Anime l'abscisse de la bulle, une animation à la fois.
     *
     * <p>Chaque pas met la fenêtre à jour au rythme de l'affichage (et non cent fois en une demi-seconde)
     * et seulement si elle existe encore : le service peut s'arrêter pendant un rebond. Une nouvelle
     * animation, ou le retrait de la bulle, annule la précédente.
     *
     * @param xAtStep l'abscisse pour un pas de 0 à {@code steps}
     * @param xEnd    l'abscisse posée à la fin, sauf si l'animation a été annulée
     */
    private void animateX(@NonNull IntUnaryOperator xAtStep, int xEnd, long durationMs, int steps) {
        cancelMoveAnimation();
        if (!added) return;

        final WindowManager.LayoutParams mParams = (WindowManager.LayoutParams) bubbleRoot.getLayoutParams();
        final ValueAnimator animator = ValueAnimator.ofInt(0, steps);
        animator.setDuration(durationMs);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            mParams.x = xAtStep.applyAsInt((Integer) a.getAnimatedValue());
            updateBubble(mParams);
        });
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled = false;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (moveAnimator == animator) moveAnimator = null;
                if (cancelled) return;
                mParams.x = xEnd;
                updateBubble(mParams);
            }
        });
        moveAnimator = animator;
        animator.start();
    }

    private double bounceValue(long step, long scale) {
        return scale * Math.exp(-0.055 * step) * Math.cos(0.08 * step);
    }
}
