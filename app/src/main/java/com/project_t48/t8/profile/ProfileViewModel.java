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
 * The state shown by the profile's tabs (« Compte », « Cercle », « Achats »), shared between them and kept through a
 * rotation.
 *
 * <h2>Why</h2>
 * The three tabs were a single class with eight <em>static</em> views (AD-130, S13): the confirmed change reached the
 * « Compte » tab by going through the fragments, and the purchase callback the « Cercle » tab through a view it did
 * not have (AD-134). Here, the profile's source is read when the screen is created, the events (a confirmed change of
 * the account, a circle change) update the state, and each tab observes the part that concerns it, on its view's life
 * cycle: there is no view left to retain or to reach.
 *
 * <p>The state is set on the profile screen ({@code fragmentUser}), which the tabs reach through their parent
 * fragment. The data is read on the display thread, as before.
 */
public class ProfileViewModel extends ViewModel {

    @NonNull
    private final ProfileSource source;
    private final MutableLiveData<ProfileAccount> account = new MutableLiveData<>();
    private final MutableLiveData<ProfileCircle> circle = new MutableLiveData<>();

    /**
     * The constructor of the {@code ViewModelProvider}: the profile is read from the preferences.
     */
    public ProfileViewModel() {
        this(new PreferencesProfileSource(T8Context.getAppContext(), T8Context.session()));
    }

    ProfileViewModel(@NonNull ProfileSource source) {
        this.source = source;
    }

    /**
     * The shared state of the profile screen, seen from one of its tabs: it is set on the parent fragment, hence the
     * same for the three tabs.
     */
    @NonNull
    public static ProfileViewModel of(@NonNull Fragment tab) {
        return new ViewModelProvider(tab.requireParentFragment()).get(ProfileViewModel.class);
    }

    /**
     * The account displayed by the « Compte » tab. Empty as long as {@link #reload} has not taken place.
     */
    @NonNull
    public LiveData<ProfileAccount> account() {
        return account;
    }

    /**
     * The circle and the points displayed by the « Cercle » tab. Empty as long as {@link #reload} has not taken
     * place.
     */
    @NonNull
    public LiveData<ProfileCircle> circle() {
        return circle;
    }

    /**
     * Reads the account and the circle again. The profile screen calls it each time its view is created: if it was
     * left then found again, the events received in the meantime did not reach this state, whereas reading the
     * preferences is up to date.
     */
    public void reload() {
        account.setValue(source.readAccount());
        circle.setValue(ProfileCircle.keepKnown(circle.getValue(), source.readCircle()));
    }

    /**
     * Applies a profile change announced by the stream. Without effect if it does not concern the displayed account
     * (another member's, the photo) or if the state has not been read yet.
     */
    public void onUserUpdate(@NonNull modelUserUpdate update) {
        final ProfileAccount current = account.getValue();
        if (current == null) return;
        final ProfileAccount updated = current.apply(update);
        if (updated != null) account.setValue(updated);
    }

    /**
     * The user's circle has changed: the rules and the points are read again, the « Cercle » tab rewrites them.
     *
     * <p>Called by the profile screen when {@link CircleChangeWatcher} finds that the user's circles have really
     * changed (AD-143). It may come from any thread (the reading is done on the caller's, the result is posted to the
     * screen).
     */
    public void circleChanged() {
        final ProfileCircle read = source.readCircle();
        // posted: the value shown is read on the display thread, where it is set
        com.project_t48.t8.fonction.fonctionCallHandlerSecure.runOnUiThread(
                () -> circle.setValue(ProfileCircle.keepKnown(circle.getValue(), read)));
    }
}
