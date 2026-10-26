package com.project_t48.t8.activity;

import static com.project_t48.t8.model.modelCommonWs.getReportModelIdUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;
import static com.project_t48.t8.model.modelCommonWs.isReady;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.adapterInfoT8;
import com.project_t48.t8.adapter.adapterMenu;
import com.project_t48.t8.client.sessionLogout;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T6.model.modelVersionModule;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionSecureDataForSQL;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.fragmentGroup;
import com.project_t48.t8.fragment.fragmentNewGroup;
import com.project_t48.t8.fragment.fragmentSetting;
import com.project_t48.t8.fragment.fragmentTimeline;
import com.project_t48.t8.fragment.fragmentUser;
import com.project_t48.t8.interfaces.interfaceUpdateActivity;
import com.project_t48.t8.model.modelInfoT8;
import com.project_t48.t8.model.modelMenu;
import com.projectt48.T6.model.modelUserUpdate;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.shell.BackPressRule;
import com.project_t48.t8.shell.ServiceUiState;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.util.ArrayList;
import java.util.Timer;
import java.util.TimerTask;

/**
 * The type Activity second.
 */
public class activitySecond extends AppCompatActivity implements
        interfaceUpdateActivity, fonctionSecureDataForSQL.displayError {
    /**
     * Le tiroir de gauche. Ce champ et le suivant étaient statiques : une vue retient son activité,
     * donc la classe retenait la dernière activité détruite. Rien ne les lit hors de cette classe.
     */
    private ListView mDrawerList;
    /**
     * The Button check service global.
     */
    private Button buttonCheckServiceGlobal;
    /**
     * Le dialogue que cet écran affiche (sortie, nouvelle version, déconnexion), pour le fermer quand
     * l'écran passe en pause ou est détruit : un dialogue qui survit à son activité la retient. Il se
     * pose par {@link #showDialog}, de l'extérieur comme de l'intérieur.
     */
    @Nullable
    private AlertDialog alert;
    /**
     * The Toolbar.
     */
    Toolbar toolbar;
    /**
     * The M drawer toggle.
     */
    ActionBarDrawerToggle mDrawerToggle;
    /**
     * The Name.
     */
    private TextView name;
    /**
     * The M drawer layout.
     */
    private DrawerLayout mDrawerLayout;
    /**
     * The Button info t 8.
     */
    private ImageButton buttonInfoT8;
    /**
     * The Adapter info t 8.
     */
    private com.project_t48.t8.adapter.adapterInfoT8 adapterInfoT8;
    /**
     * The Temps.
     */
    private int temps;
    /**
     * The Timer.
     */
    private Timer timer;
    /**
     * The Tache.
     */
    private TimerTask tache;
    /**
     * The Drawer item.
     */
    private modelMenu[] drawerItem;
    /**
     * The Adapter.
     */
    private adapterMenu adapter;

    /**
     * The Notification.
     */
    private fonctionT8Dialog notification;
    /**
     * The Triangle recycler view info t 8.
     */
    private ImageView triangleRecyclerViewInfoT8;
    /**
     * The Recycler view info t 8.
     */
    private RecyclerView recyclerViewInfoT8;
    /**
     * L'instant (horloge monotone) du dernier appui sur retour annoncé par le message « appuyez encore ».
     */
    private long lastBackPress = BackPressRule.NEVER;
    /**
     * The Point.
     */
    private TextView point;
    /**
     * Vrai si le dernier sondage a échoué : l'erreur n'est ajoutée qu'au passage de « ça répond » à
     * « ça ne répond plus », pas à chaque tentative.
     */
    private boolean lastPollFailed;
    /**
     * La version du serveur pour laquelle la fenêtre « nouvelle version » a déjà été montrée.
     */
    private int updateDialogShownForVersion = -1;

    /**
     * Met à jour le bouton d'état du service global. Appelé par le flux à l'ouverture et à chaque fin
     * annoncée ({@code error} dit laquelle), et par l'écran quand il se construit ({@code null}).
     *
     * @param error le motif de fin annoncé par le flux, ou {@code null}
     */
    public void checkServiceGlobal(@Nullable enumWs error) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (buttonCheckServiceGlobal == null) return;
            final boolean ready = isReady();
            // fermer le flux est la suite d'une fin annoncée, pas un effet de l'affichage du bouton
            if (ServiceUiState.mustCloseStream(ready, error)) webSocketHiF.disconnect();
            bindServiceButton(ServiceUiState.of(ready, error));
        });
    }

    /**
     * Écrit le texte du bouton et ce qu'un appui y fait.
     *
     * <p>Les états « arrêté » et « échec » proposaient trois écouteurs : deux démarraient le service
     * sans regarder s'il tournait, le troisième seulement s'il ne tournait pas. Les fins annoncées ont
     * déjà arrêté le service (voir {@code webSocketHiF.disconnect}) : la garde ne bloque rien après
     * elles, et évite un second démarrage quand l'écran vient de se construire pendant que le
     * service démarre.
     */
    private void bindServiceButton(@NonNull ServiceUiState state) {
        switch (state) {
            case CONNECTED:
                buttonCheckServiceGlobal.setText(R.string.service_state_connected);
                buttonCheckServiceGlobal.setOnClickListener(v -> webSocketHiF.disconnect());
                break;
            case FAILED:
                buttonCheckServiceGlobal.setText(R.string.service_state_failed);
                buttonCheckServiceGlobal.setOnClickListener(v -> startWebSocketService());
                break;
            default:
                buttonCheckServiceGlobal.setText(R.string.service_state_stopped);
                buttonCheckServiceGlobal.setOnClickListener(v -> startWebSocketService());
                break;
        }
    }

    private void startWebSocketService() {
        if (fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class, T8Context.getAppContext())) return;
        T8Context.getAppContext().startService(new Intent(T8Context.getAppContext(), serviceStartWebSocket.class));
    }

    /**
     * Update user in app.
     *
     * @param userUpdate the user update
     */
    public void updateUserInApp(@NonNull modelUserUpdate userUpdate) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (userUpdate.getRefUpdate() == enumRefUserUpdate.name && name != null) {
                final var user = getUserService(userUpdate.getIdUser());
                if (user != null) name.setText(user.getName());
            }
            FragmentManager fragmentManager = this.getSupportFragmentManager();

            Fragment f = fragmentManager.findFragmentById(R.id.content_frame);
            if (f instanceof fragmentUser) {
                ((fragmentUser) f).notifyUserChange(userUpdate);
            }
        });
    }

    /**
     * Add info t 8.
     *
     * @param imageFond    the image fond
     * @param titre        the titre
     * @param info         the info
     * @param listener     the listener
     * @param infoListener the info listener
     */
    public void addInfoT8(int imageFond, String titre, String info,
                          View.OnClickListener listener, String infoListener) {

        if (adapterInfoT8 != null) {
            if (buttonInfoT8 != null) {
                if (!fonctionUserPreferences.isDarkTheme())
                    fonctionUserPreferences.ApplyThemeForView(buttonInfoT8, R.color.background_menu_clearTheme);
                else
                    fonctionUserPreferences.ApplyThemeForView(buttonInfoT8, R.color.background_menu_DarkTheme);
            }
            modelInfoT8 modelInfoT8 = new modelInfoT8();
            modelInfoT8.setImageFond(imageFond);
            modelInfoT8.setInfo(info);
            modelInfoT8.setTitre(titre);
            modelInfoT8.setListener(listener);
            modelInfoT8.setInfoListener(infoListener);
            adapterInfoT8.add(modelInfoT8);
        }
    }

    /**
     * Montre un dialogue de cet écran, à la place de celui qui était affiché.
     */
    public void showDialog(@NonNull AlertDialog dialog) {
        if (alert != null && alert.isShowing()) alert.dismiss();
        alert = dialog;
        dialog.show();
    }

    /**
     * On pause.
     */
    @Override
    protected void onPause() {
        super.onPause();
        // le sondage n'a de sens que pour un écran visible ; onResume le relance
        stopTimer();
        if (alert != null) {
            alert.dismiss();
        }
    }

    /**
     * On destroy.
     */
    @Override
    protected void onDestroy() {
        // seulement si l'écouteur est encore le nôtre : une activité recréée s'attache avant que
        // l'ancienne soit détruite
        webSocketHiF.detachListenerForActivity(this);
        stopTimer();
        super.onDestroy();
        if (alert != null) {
            alert.dismiss();
        }
    }

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        // l'attache vivait dans le constructeur, que le système peut appeler sans jamais créer l'écran
        webSocketHiF.attachListenerForActivity(this);
        setTheme(fonctionUserPreferences.getThemes());
        setContentView(R.layout.activity_second_panel);
        mDrawerLayout = findViewById(R.id.layoutSecondPanel);
        mDrawerList = this.findViewById(R.id.left_drawer);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackPressed();
            }
        });

        // la liste des groupes n'est posée qu'à la première création : après une rotation ou un passage en
        // mode sombre, le système restaure l'écran affiché (réglages, profil...), qu'elle ne doit pas remplacer
        if (savedInstanceState == null) {
            // si le service enregistre un report de l'user l'appli redemarre en mode 13eme cercle .
            new fonctionModificationInterface(this, this).replaceFragmentWithAnimation(null, null, new fragmentGroup(), "fragmentSelectGroupDefault", R.anim.slide_start, R.anim.slide_end);
        }

        fonctionUser.checkReportUserActual(this, getReportModelIdUser(fonctionUserPreferences.getIdUserCurrent()), true);

        // l'écran se construit tout de suite : l'animation d'ouverture n'est qu'un effet, et si elle ne se
        // terminait pas (activité mise en pause) le tiroir n'existait jamais
        Lancement();
        new fonctionModificationInterface(this, this).playCircleAnimation(mDrawerLayout, mDrawerLayout.getBackground(), null, true,
                true, () -> {
                });
        // les notifications se proposent une fois l'application ouverte, et un refus ne bloque rien
        if (savedInstanceState == null) activityPermission.askNotificationsOnce(this);
    }

    /**
     * 1
     * Lancement.
     */
    void Lancement() {

        toolbar = new fonctionModificationInterface(this, this).setupToolbar(0, 0,
                ContextCompat.getColor(this, R.color.color_Red_Light),
                getString(R.string.app_name), null, false, false, null);

        if (!fonctionUserPreferences.isDarkTheme())
            fonctionUserPreferences.ApplyThemeForView(mDrawerList, R.color.background_menu_clearTheme);
        else
            fonctionUserPreferences.ApplyThemeForView(mDrawerList, R.color.background_menu_DarkTheme);

        LayoutInflater inflater = getLayoutInflater();
        ViewGroup header = (ViewGroup) inflater.inflate(R.layout.header_menu, mDrawerList, false);
        buttonCheckServiceGlobal = header.findViewById(R.id.nav_header_check_global_service);

        name = header.findViewById(R.id.nav_header_name_user);
        name.setTextColor(Color.WHITE);
        final var currentUser = getUserService(fonctionUserPreferences.getIdUserCurrent());
        if (currentUser != null) name.setText(currentUser.getName());

        mDrawerList.addHeaderView(header, null, false);
        drawerItem = new modelMenu[6];
        drawerItem[0] = new modelMenu(ContextCompat.getDrawable(this, R.drawable.question_answer), this.getResources().getString(R.string.item_menu_select_group), false);
        drawerItem[1] = new modelMenu(ContextCompat.getDrawable(this, R.drawable.build), this.getResources().getString(R.string.item_menu_newGroup), false);
        drawerItem[2] = new modelMenu(ContextCompat.getDrawable(this, R.drawable.news), this.getResources().getString(R.string.item_menu_new), false);
        drawerItem[3] = new modelMenu(ContextCompat.getDrawable(this, R.drawable.build), this.getResources().getString(R.string.item_menu_setting), false);
        drawerItem[4] = new modelMenu(ContextCompat.getDrawable(this, R.drawable.account_box), this.getResources().getString(R.string.item_menu_compte), false);
        drawerItem[5] = new modelMenu(ContextCompat.getDrawable(this, R.drawable.exit_app), this.getResources().getString(R.string.item_menu_logout), false);
        adapter = new adapterMenu(this, R.layout.menu, drawerItem);
        mDrawerList.setAdapter(adapter);

        triangleRecyclerViewInfoT8 = findViewById(R.id.triangle_info_T8);
        fonctionUserPreferences.ApplyThemeForView(triangleRecyclerViewInfoT8, R.color.color_Blue_Grey_var_2);

        recyclerViewInfoT8 = findViewById(R.id.ListtViewInfoT8);
        fonctionUserPreferences.ApplyThemeForView(recyclerViewInfoT8, R.color.color_Blue_Grey_var_2);
        adapterInfoT8 = new adapterInfoT8(this, new ArrayList<modelInfoT8>());
        LinearLayoutManager llm = new LinearLayoutManager(this);
        llm.setOrientation(LinearLayoutManager.VERTICAL);
        recyclerViewInfoT8.setLayoutManager(llm);
        recyclerViewInfoT8.setAdapter(adapterInfoT8);

        triangleRecyclerViewInfoT8.setVisibility(View.GONE);
        recyclerViewInfoT8.setVisibility(View.GONE);
        checkServiceGlobal(null);
        point = header.findViewById(R.id.nav_header_point_user);
        point.setText(PointsText.format(getResources(), fonctionUserPreferences.getPoints()));
        point.setTextColor(Color.WHITE);

        buttonInfoT8 = findViewById(R.id.button_recyclerViewStateT8);
        fonctionUserPreferences.ApplyThemeForView(buttonInfoT8, R.color.color_White);
        buttonInfoT8.setOnClickListener((view) -> {
            if (recyclerViewInfoT8.getVisibility() == View.VISIBLE) {
                fonctionUserPreferences.ApplyThemeForView(buttonInfoT8, R.color.color_White);
                triangleRecyclerViewInfoT8.setVisibility(View.GONE);
                recyclerViewInfoT8.setVisibility(View.GONE);
            } else {
                triangleRecyclerViewInfoT8.setVisibility(View.VISIBLE);
                recyclerViewInfoT8.setVisibility(View.VISIBLE);
            }
        });
        mDrawerList.setOnItemClickListener(new DrawerItemClickListener());
        // le basculeur est construit avant d'être attaché : attaché à null, l'icône ne suivait jamais le tiroir
        setupDrawerToggle();
        mDrawerLayout.addDrawerListener(mDrawerToggle);
        mDrawerToggle.syncState();
    }

    /**
     * Update user points.
     */
    public void updateUserPoints() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
                    if (point != null) {
                        point.setText(PointsText.format(getResources(), fonctionUserPreferences.getPoints()));
                    }
                }
        );

    }

    /**
     * On resume.
     */
    @Override
    protected void onResume() {
        super.onResume();
        initTimer(); // on recupere a interval regulier les info
    }

    /**
     * Init timer.
     */
    private void initTimer() {
        // onResume revient à chaque retour sur l'écran : sans cette ligne chaque retour empilait un
        // minuteur de plus, qu'aucun appel n'arrêtait
        stopTimer();
        temps = 0;
        if (fonctionUserPreferences.getTimeRefresh() == 0) {
            temps = 30 * 1000;
        } else {
            temps = fonctionUserPreferences.getTimeRefresh() * 1000;
        }
        timer = new Timer("t8Refresh", true);             // création du timer, en fil démon
        tache = new TimerTask() {     // création et spécification de la tache à effectuer
            @Override
            public void run() {
                updateUserPoints();
                TestInternet();
            }
        };
        timer.scheduleAtFixedRate(tache, temps, temps);

    }

    /**
     * Arrête le sondage régulier.
     */
    private void stopTimer() {
        if (tache != null) {
            tache.cancel();
            tache = null;
        }
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    /**
     * Demande confirmation, puis déconnecte : la session et les clés de cet appareil sont effacées, les
     * services de discussion arrêtés, et l'écran de connexion reprend la main.
     */
    private void confirmLogout() {
        fonctionModificationInterface.DisplayDialog(this,
                new fonctionT8Dialog(this).Popup_QuitteAction(this, R.string.logout_title,
                        R.string.logout_message, R.string.logout_yes, R.string.logout_no, this::logout));
    }

    private void logout() {
        sessionLogout.run(this);
        stopService(new Intent(this, serviceGroup.class));
        stopService(new Intent(this, serviceStartWebSocket.class));
        startActivity(new Intent(this, activityFirst.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    /**
     * Select item.
     *
     * @param position the position
     */
    private void selectItem(int position) {
        switch (position) {
            case 1:
                new fonctionModificationInterface(this, this).replaceFragmentWithAnimation(mDrawerLayout, mDrawerList, new fragmentGroup(), "fragmentSelectGroup", R.anim.slide_start, R.anim.slide_end);
                break;
            case 2:
                new fonctionModificationInterface(this, this).replaceFragmentWithAnimation(mDrawerLayout, mDrawerList, fragmentNewGroup.CustomInstance(), "NewChatGroupActivity", R.anim.slide_start, R.anim.slide_end);
                break;
            case 3:
                new fonctionModificationInterface(this, this).replaceFragmentWithAnimation(mDrawerLayout, mDrawerList, new fragmentTimeline(), "Timeline_news", R.anim.slide_start, R.anim.slide_end);
                break;
            case 4:
                new fonctionModificationInterface(this, this).replaceFragmentWithAnimation(mDrawerLayout, mDrawerList, new fragmentSetting(), "fragmentSetting", R.anim.slide_start, R.anim.slide_end);
                break;
            case 5:
                new fonctionModificationInterface(this, this).replaceFragmentWithAnimation(mDrawerLayout, mDrawerList, fragmentUser.CustomInstance(), "FragmentResumeUser", R.anim.slide_start, R.anim.slide_end);
                break;

            case 6:
                confirmLogout();
                break;

            default:
                break;
        }
        mDrawerList.setItemChecked(position, true);
        mDrawerList.setSelection(position);
        mDrawerLayout.closeDrawer(mDrawerList);

    }

    /**
     * On options item selected boolean.
     *
     * @param item the item
     * @return the boolean
     */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {

        if (mDrawerToggle != null && mDrawerToggle.onOptionsItemSelected(item)) {
            return true;

        }

        return super.onOptionsItemSelected(item);
    }

    /**
     * Sets drawer toggle.
     */
    protected void setupDrawerToggle() {
        mDrawerToggle = new ActionBarDrawerToggle(this, mDrawerLayout, toolbar, R.string.drawer_open, R.string.drawer_close);
        mDrawerToggle.syncState();
    }

    /**
     * Le retour arrière : deux appuis pour quitter.
     *
     * <p>Ceci vivait dans {@code onBackPressed}, qui n'est plus appelé quand l'appareil est en
     * navigation par gestes — la méthode ne servait donc plus sur la plupart des téléphones
     * récents. Elle appelait par ailleurs {@code super.onBackPressed()} en première ligne :
     * l'activité se terminait avant que le double appui ait la moindre chance d'être détecté.
     */
    private void handleBackPressed() {
        final long now = SystemClock.elapsedRealtime();
        if (BackPressRule.isSecondPress(lastBackPress, now)) {
            fonctionModificationInterface.DisplayDialog(this,
                    new fonctionT8Dialog(this).Popup_QuitteAction(this, R.string.BackTitleExit,
                            R.string.BackInfoExit, null));
        } else {
            fonctionSnackBarService.make(this, this.getResources().getString(R.string.BackTimeExit), Snackbar.LENGTH_LONG).show();
            lastBackPress = now;
        }
    }

    /**
     * Test internet.
     */
    private void TestInternet() {

        // demander ses versions au serveur suffit à savoir qu'il répond : le sondage HEAD de
        // chaque URL que faisait verificationInternet n'apprenait rien de plus
        t8Call.run(() -> t8Client.get(this).server().versions(),
                new t8Call.onResult<modelVersionModule>() {

                    @Override
                    public void onSuccess(modelVersionModule versions) {
                        lastPollFailed = false;
                        fonctionUserPreferences.setNewVersionModule(versions);
                        // la réponse peut arriver après la fermeture de l'écran : pas de dialogue sur une fenêtre morte
                        if (isFinishing() || isDestroyed()) return;

                        if (notification == null) {
                            notification = new fonctionT8Dialog(activitySecond.this);
                        }
                        // la fenêtre n'est montrée qu'une fois par version du serveur, pas à chaque sondage
                        if (fonctionUserPreferences.getActualVersionModule().getVersionT8()
                                < versions.getVersionT8()
                                && updateDialogShownForVersion != versions.getVersionT8()) {
                            updateDialogShownForVersion = versions.getVersionT8();
                            notification = new fonctionT8Dialog(activitySecond.this);
                            try {
                                fonctionModificationInterface.DisplayDialog(activitySecond.this,
                                        notification.popupInfo(R.string.old_version, R.string.app_new_version, true));
                            } catch (Exception ignored) {
                            }
                        }
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        // hors ligne, chaque tentative empilait la même carte d'erreur
                        if (lastPollFailed) return;
                        lastPollFailed = true;
                        DisplayError(getString(R.string.error_text_inconnue));
                    }
                });
    }

    /**
     * Display error.
     *
     * @param message the message
     */
    @Override
    public void DisplayError(String message) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (adapterInfoT8 != null && recyclerViewInfoT8 != null) {
                addInfoT8(R.drawable.bug_t8_black_192x192, getString(R.string.info_error_title), message, null, null);
            }
        });

    }

    /**
     * The type Drawer item click listener.
     */
    protected class DrawerItemClickListener implements ListView.OnItemClickListener {

        /**
         * On item click.
         *
         * @param parent   the parent
         * @param view     the view
         * @param position the position
         * @param id       the id
         */
        @Override
        public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
            selectItem(position);
        }
    }
}
