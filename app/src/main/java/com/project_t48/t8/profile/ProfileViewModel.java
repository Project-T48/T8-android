package com.project_t48.t8.profile;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.project_t48.t8.T8Context;
import com.projectt48.T6.model.modelUserUpdate;

/**
 * L'état que montrent les onglets du profil (Compte, Cercle, Achats), partagé entre eux et gardé à
 * travers une rotation.
 *
 * <h2>Pourquoi</h2>
 * Les trois onglets étaient une seule classe aux huit vues <em>statiques</em> (AD-130, S13) : la
 * modification confirmée atteignait l'onglet Compte en parcourant les fragments, et le rappel d'achat
 * l'onglet Cercle par une vue qu'il n'avait pas (AD-134). Ici, la source du profil est lue à la création
 * de l'écran, les événements (une modification confirmée du compte, un changement de cercle) mettent
 * l'état à jour, et chaque onglet observe la partie qui le concerne, sur le cycle de vie de sa vue : il
 * n'y a plus de vue à retenir ni à atteindre.
 *
 * <p>L'état se pose sur l'écran du profil ({@code fragmentUser}), que les onglets atteignent par leur
 * fragment parent. Les données sont lues sur le fil d'affichage, comme avant.
 */
public class ProfileViewModel extends ViewModel {

    @NonNull
    private final ProfileSource source;
    private final MutableLiveData<ProfileAccount> account = new MutableLiveData<>();
    private final MutableLiveData<ProfileCircle> circle = new MutableLiveData<>();

    /**
     * Le constructeur du {@code ViewModelProvider} : le profil est lu dans les préférences.
     */
    public ProfileViewModel() {
        this(new PreferencesProfileSource(T8Context.getAppContext(), T8Context.session()));
    }

    ProfileViewModel(@NonNull ProfileSource source) {
        this.source = source;
    }

    /**
     * L'état partagé de l'écran du profil, vu d'un de ses onglets : il est posé sur le fragment parent,
     * donc le même pour les trois onglets.
     */
    @NonNull
    public static ProfileViewModel of(@NonNull Fragment tab) {
        return new ViewModelProvider(tab.requireParentFragment()).get(ProfileViewModel.class);
    }

    /**
     * Le compte affiché par l'onglet Compte. Vide tant que {@link #reload} n'a pas eu lieu.
     */
    @NonNull
    public LiveData<ProfileAccount> account() {
        return account;
    }

    /**
     * Le cercle et les points affichés par l'onglet Cercle. Vide tant que {@link #reload} n'a pas eu lieu.
     */
    @NonNull
    public LiveData<ProfileCircle> circle() {
        return circle;
    }

    /**
     * Relit le compte et le cercle. L'écran du profil l'appelle à chaque création de sa vue : s'il a été
     * quitté puis retrouvé, les événements reçus entre-temps n'ont pas atteint cet état, et la lecture
     * des préférences, elle, est à jour.
     */
    public void reload() {
        account.setValue(source.readAccount());
        circle.setValue(ProfileCircle.keepKnown(circle.getValue(), source.readCircle()));
    }

    /**
     * Applique une modification de profil annoncée par le flux. Sans effet si elle ne concerne pas le
     * compte affiché (celle d'un autre membre, la photo) ou si l'état n'est pas encore lu.
     */
    public void onUserUpdate(@NonNull modelUserUpdate update) {
        final ProfileAccount current = account.getValue();
        if (current == null) return;
        final ProfileAccount updated = current.apply(update);
        if (updated != null) account.setValue(updated);
    }

    /**
     * Le cercle de l'utilisateur a changé : les règles et les points sont relus, l'onglet Cercle les
     * réécrit.
     *
     * <p>Appelé par l'écran du profil quand {@link CircleChangeWatcher} constate que les cercles de
     * l'utilisateur ont vraiment changé (AD-143). Il peut venir de n'importe quel fil (la lecture se fait
     * sur celui de l'appelant, le résultat est posté à l'écran).
     */
    public void circleChanged() {
        final ProfileCircle read = source.readCircle();
        // posted: the value shown is read on the display thread, where it is set
        com.project_t48.t8.fonction.fonctionCallHandlerSecure.runOnUiThread(
                () -> circle.setValue(ProfileCircle.keepKnown(circle.getValue(), read)));
    }
}
