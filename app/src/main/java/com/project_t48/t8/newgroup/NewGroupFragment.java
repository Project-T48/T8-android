package com.project_t48.t8.newgroup;

import com.project_t48.t8.client.AppAccount;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.databinding.FragmentNewGroupBinding;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.CheckChip;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.ChosenImage;
import com.project_t48.t8.fonction.fonctionButtonTextAnimator;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionCreateGroup;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionProgressButton;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.Motion;
import com.project_t48.t8.fragment.fragmentUploadImage;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.chat.GroupContentRules;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T7.api.resources;

import java.time.Clock;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * L'écran de création d'un groupe : le formulaire, l'aperçu de la ligne que le groupe aura dans la liste,
 * et le choix d'un fond par la galerie ou la caméra.
 *
 * <p>Tout se lie dans {@link #onViewCreated}, une fois par vue : liée depuis {@code onResume}, la saisie
 * ajoutait à chaque retour sur l'écran un écouteur de plus sur les mêmes champs.
 */
public class NewGroupFragment extends Fragment {

    /**
     * The server the group is created on (owner, 2026-11-22): the screen's ({@code ChatServers.EXTRA_SERVER}, set by
     * the « Serveurs » screen), the main server from the drawer.
     */
    @NonNull
    private com.project_t48.t8.chat.ChatServer server() {
        return com.project_t48.t8.chat.ChatServers.of(requireContext());
    }

    /** The chat session of that server: the creator's circle rules are read there. */
    @NonNull
    private ChatSession session() {
        return com.project_t48.t8.chat.ChatServers.session(server());
    }

    private boolean onMain() {
        return server().address().isEmpty();
    }

    /**
     * La taille visée, en kilo-octets, du fond déposé.
     */
    private static final int BACKGROUND_MAX_KB = 500;
    private static final String STATE_BACKGROUND = "background";

    /**
     * Les vues de l'écran, de {@link #onCreateView} à {@link #onDestroyView}.
     */
    @Nullable
    private FragmentNewGroupBinding views;
    /**
     * Le fond choisi dans la galerie ou à la caméra, partagé avec la photo de profil de l'inscription.
     */
    private final ChosenImage background = new ChosenImage(this, this::showBackground);
    /**
     * L'icône de la galerie telle que le layout la donne : elle revient quand plus aucun fond n'est choisi.
     */
    @Nullable
    private Drawable galleryIcon;
    @NonNull
    private enumTypeGroup value_spinner = enumTypeGroup.Public;

    @NonNull
    public static NewGroupFragment newInstance() {
        return new NewGroupFragment();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // le fond choisi survit à une rotation : l'aperçu en est redonné à la création de la vue
        if (savedInstanceState != null) background.restore(savedInstanceState.getString(STATE_BACKGROUND));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_BACKGROUND, background.path());
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        views = FragmentNewGroupBinding.inflate(inflater, container, false);
        return views.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // the preview shows the account as the main server knows it (its avatar)
        final NewGroupPreview preview = new NewGroupPreview(views.demoNewGroup, requireContext(), T8Context.session());
        if (!onMain()) {
            // the server the group goes to, said above the form
            views.editNameGroupe.setHint(getString(R.string.servers_new_group_on,
                    com.project_t48.t8.instances.InstanceIdentityView.title(server().address())));
        }
        dress(views);
        bindFields(preview);
        bindMedia();
        bindValidation();
        background.showPreview();
    }

    /**
     * v2 (HiF INTERFACE-V2-PARTIES.md, part 4; owner, 2026-11-30: « Cartes + pastilles »): the form in glass cards, the
     * T9 fields, the contents allowed and the city as chips to tick, the gallery and the camera on micro-cards,
     * « Créer le groupe » as the main action.
     */
    private static void dress(@NonNull FragmentNewGroupBinding screen) {
        final Look look = Look.of(screen.getRoot().getContext());
        screen.newGroupCardIdentity.setBackground(look.card(false));
        screen.newGroupCardBackground.setBackground(look.card(false));
        screen.newGroupCardContent.setBackground(look.card(false));
        EdgeField.dress(screen.editNameGroupe);
        EdgeField.dress(screen.editDescriptif);
        EdgeField.dress(screen.editTag);
        for (android.widget.CompoundButton box : new android.widget.CompoundButton[]{screen.contentText,
                screen.contentImage, screen.contentVideo, screen.contentSound, screen.contentLocation,
                screen.contentEvent, screen.contentSurvey, screen.contentLink, screen.shareCity}) {
            CheckChip.dress(box);
        }
        for (ImageView pick : new ImageView[]{screen.includeMedia.addMediaContentByGallery,
                screen.includeMedia.addMediaContentByCamera}) {
            pick.setBackground(look.pressable(look.micro(false)));
            androidx.core.widget.ImageViewCompat.setImageTintList(pick,
                    android.content.res.ColorStateList.valueOf(look.color(R.color.v2_text)));
        }
        ActionButton.dress(screen.buttonValidation, WaveWindow.Kind.MAIN);
        screen.buttonValidation.setText(R.string.new_group_create);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        views = null;
    }

    /**
     * Signale un champ obligatoire resté vide : message sur le champ et vibration, comme l'écran de
     * connexion.
     */
    private void markMissing(@NonNull EditText field) {
        // the T9 field turns red until the next keystroke; the reason is written beside it, never by the colour alone
        EdgeField.invalid(field, true);
        field.setError(getString(R.string.error_field_required));
        field.startAnimation(Motion.load(requireContext(), R.anim.vibration_text));
    }

    /**
     * Le cercle du créateur autorise-t-il les images ? Sans cette règle, ni la galerie ni la caméra ne servent.
     */
    private boolean imageAllowed() {
        if (!onMain()) {
            // another instance: its rule is read when the account's profile there is known; otherwise that instance
            // decides itself when the file arrives
            final String me = server().idUser();
            if (me == null || session().users().peek(me) == null) return true;
            final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(session(), me);
            return rule.infoCircleWs(R.integer.IMAGE, false) && rule.getSizeRule() > 0;
        }
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(session(), fonctionUserPreferences.getIdUserCurrent());
        return rule.infoCircleWs(R.integer.IMAGE, false) && rule.getSizeRule() > 0;
    }

    private void showImageNotAllowed() {
        fonctionSnackBarService.make(requireContext(), getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
    }

    /**
     * Les champs du formulaire : le type, et le nom et les étiquettes dont l'aperçu suit la saisie.
     */
    private void bindFields(@NonNull NewGroupPreview preview) {
        GroupTypePills.install(views.groupTypeTabs, type -> value_spinner = type);
        // the city of the creation: offered to whoever holds « contenus complexes » where the HiF offers the map
        // only on the main server: T8 knows whether its map is offered; another instance's is not read here
        final com.projectt48.T6.model.modelCircleRights rights = AppAccount.state().rights();
        final boolean cityOffered = onMain() && rights != null && rights.complexContent()
                && com.project_t48.t8.fonction.InstanceContents.mapOffered(requireContext());
        views.shareCity.setVisibility(cityOffered ? View.VISIBLE : View.GONE);
        views.shareCityHelp.setVisibility(cityOffered ? View.VISIBLE : View.GONE);

        views.editNameGroupe.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                preview.showName(s.toString());
            }
        });
        views.editTag.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                preview.showTags(s.toString());
            }
        });
    }

    /**
     * Les deux façons de choisir un fond : la galerie et la caméra, chacune soumise à la règle du cercle.
     */
    private void bindMedia() {
        galleryIcon = views.includeMedia.addMediaContentByGallery.getDrawable();
        views.includeMedia.addMediaContentByGallery.setOnClickListener(v -> {
            if (imageAllowed()) {
                // la galerie ne s'ouvre qu'avec l'accès aux photos, demandé à ce moment-là
                activityPermission.ensure(requireContext(), activityPermission.Kind.MEDIA, () -> {
                    // l'écran a pu être recréé pendant la demande : la prochaine pression rouvrira la galerie
                    final android.app.Activity host = getActivity();
                    final FragmentNewGroupBinding current = views;
                    if (host == null || !isAdded() || current == null) return;
                    // le sélecteur est celui du layout de l'écran : le chercher dans l'activité pouvait donner
                    // celui d'un autre fragment, encore affiché pendant la transition
                    new fonctionModificationInterface(host, host).ListenerPickerMedia(current.includeMediaPicker.getRoot(), null, false, false, background, R.color.color_Cyan_Light, true);
                });
            } else {
                showImageNotAllowed();
            }
        });

        if (imageAllowed()) {
            new fonctionModificationInterface(requireContext(), requireActivity()).camera(views.includeCamera.getRoot(),
                    activityPermission.gate(views.includeMedia.addMediaContentByCamera, activityPermission.Kind.CAMERA), null, true, background);
        } else {
            // l'avertissement se donne au toucher : il s'affichait à chaque retour sur l'écran
            views.includeMedia.addMediaContentByCamera.setOnClickListener(v -> showImageNotAllowed());
        }
    }

    /**
     * Le bouton de validation : lit le formulaire, signale les champs manquants, puis envoie le groupe.
     */
    private void bindValidation() {
        final FragmentNewGroupBinding screen = views;
        fonctionProgressButton.bindProgressButton(screen.buttonValidation);
        fonctionButtonTextAnimator.attachTextChangeAnimator(screen.buttonValidation);
        final fonctionDisposeProgressButton disposeProgressButton =
                new fonctionDisposeProgressButton(requireContext(), screen.buttonValidation,
                        ContextCompat.getColor(requireContext(), R.color.v2_text), 10, 8, true);

        screen.buttonValidation.setOnClickListener(v -> {
            // les champs obligatoires doivent être remplis : chacun de ceux qui manquent est signalé
            final NewGroupForm form = NewGroupForm.read(screen.editNameGroupe.getText(), screen.editDescriptif.getText(),
                    screen.editTag.getText(), value_spinner);
            final Set<NewGroupForm.Field> missing = form.validate();
            if (missing.contains(NewGroupForm.Field.NAME)) markMissing(screen.editNameGroupe);
            if (missing.contains(NewGroupForm.Field.DESCRIPTION)) markMissing(screen.editDescriptif);
            if (missing.contains(NewGroupForm.Field.TAGS)) markMissing(screen.editTag);
            if (!missing.isEmpty()) return;
            // the content restriction, fixed now for the life of the group (HiF APRES-TESTS.md §3)
            final EnumSet<enumGroupContent> forbidden = GroupContentRules.forbiddenFrom(contentChoices(screen));
            if (GroupContentRules.forbidsEverything(forbidden)) {
                fonctionSnackBarService.make(requireContext(), getString(R.string.new_group_content_none),
                        Snackbar.LENGTH_LONG).show();
                return;
            }

            disposeProgressButton.left();
            final String userId = fonctionUserPreferences.getIdUserCurrent();
            String id_group = fonctionIdUtil.generate(enumLength.idMedium);
            // le groupe est daté à la validation, non à l'affichage de l'écran
            modelGroup group = form.toGroup(id_group, userId, Clock.systemDefaultZone());
            group.setForbiddenContent(forbidden);

            if (!onMain()) {
                // another instance: its own creator id, its resource server, its stream or HTTP view
                createElsewhere(screen, group, disposeProgressButton);
                return;
            }

            // le fond est déposé sur le serveur de ressources : le groupe porte son adresse, pas le chemin
            // local, que les autres appareils ne peuvent pas lire
            final String localBackground = background.path();
            if (localBackground != null) {
                // The folder is under RessourceUser/<idUser>/, the user of the session; the address is known
                // before the upload ends and is the path the server will answer.
                final String dir = resources.groupBackgroundDir(id_group);
                final String remote = fragmentUploadImage.remotePath(userId, dir, resources.GROUP_BACKGROUND_NAME);
                if (remote != null) {
                    group.setBackground(remote);
                    fragmentUploadImage.enqueue(requireContext(), dir, resources.GROUP_BACKGROUND_NAME,
                            localBackground, BACKGROUND_MAX_KB);
                }
            }

            new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(screen.includeMediaPicker.getRoot(), null, false, false, background, R.color.color_Indigo_Light, false);
            new fonctionCreateGroup(getContext(), group, disposeProgressButton,
                    message -> fonctionSnackBarService.make(getContext(), message, Snackbar.LENGTH_LONG).show(),
                    screen.shareCity.getVisibility() == View.VISIBLE && screen.shareCity.isChecked())
                    // the form closes once the group exists: the « Serveurs » screen that opened it, or back to the
                    // groups screen of the main screen (defect D11 of the tests of 2026-11-24: it stayed open)
                    .whenCreated(() -> {
                        final android.app.Activity host = getActivity();
                        if (host instanceof com.project_t48.t8.identity.activityServerAction) host.finish();
                        else if (host instanceof com.project_t48.t8.activity.activitySecond second) second.showGroups();
                    })
                    .send();
        });
    }

    /**
     * Creates the group on another instance ({@link com.project_t48.t8.instances.InstanceGroupCreation}); a favourite
     * shows it in « Suivi » at once, any other instance in its HTTP view.
     */
    private void createElsewhere(@NonNull FragmentNewGroupBinding screen, @NonNull modelGroup group,
                                 @NonNull fonctionDisposeProgressButton progress) {
        final String address = server().address();
        final String localBackground = background.path();
        new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(screen.includeMediaPicker.getRoot(), null, false, false, background, R.color.color_Indigo_Light, false);
        com.project_t48.t8.instances.InstanceGroupCreation.create(requireContext(), address, group, localBackground,
                BACKGROUND_MAX_KB, created -> {
                    progress.Dispose();
                    if (!isAdded()) return;
                    if (!created.successful() || created.value() == null) {
                        final int text = com.project_t48.t8.instances.InstanceGroupCreation.NAME_TAKEN.equals(created.reason())
                                ? R.string.error_group_exist
                                : com.project_t48.t8.instances.InstanceGroupCreation.BACKGROUND_FAILED.equals(created.reason())
                                ? R.string.servers_new_group_background_failed : R.string.error_text_url_server;
                        fonctionSnackBarService.make(requireContext(), getString(text), Snackbar.LENGTH_LONG).show();
                        return;
                    }
                    com.project_t48.t8.instances.InstanceSessions.tie(address, group.getIdGroup(),
                            com.projectt48.T6.enums.enumRefActionGroupSuivi.suivi);
                    // a favourite connects it on its stream and the « Suivi » tab shows it
                    if (com.project_t48.t8.instances.InstanceStreams.isOpen(address)) {
                        com.project_t48.t8.instances.FavouriteGroups.joined(address, created.value());
                    }
                    fonctionSnackBarService.make(requireContext(), getString(R.string.servers_new_group_done,
                            com.project_t48.t8.instances.InstanceIdentityView.title(address)), Snackbar.LENGTH_LONG).show();
                    requireActivity().finish();
                });
    }

    /** The boxes of the form, one per kind of content: ticked means allowed. */
    @NonNull
    private static Map<enumGroupContent, Boolean> contentChoices(@NonNull FragmentNewGroupBinding screen) {
        final Map<enumGroupContent, Boolean> allowed = new EnumMap<>(enumGroupContent.class);
        allowed.put(enumGroupContent.text, screen.contentText.isChecked());
        allowed.put(enumGroupContent.image, screen.contentImage.isChecked());
        allowed.put(enumGroupContent.video, screen.contentVideo.isChecked());
        allowed.put(enumGroupContent.sound, screen.contentSound.isChecked());
        allowed.put(enumGroupContent.location, screen.contentLocation.isChecked());
        allowed.put(enumGroupContent.event, screen.contentEvent.isChecked());
        allowed.put(enumGroupContent.survey, screen.contentSurvey.isChecked());
        allowed.put(enumGroupContent.link, screen.contentLink.isChecked());
        return allowed;
    }

    /**
     * Montre l'aperçu du fond sur le bouton de la galerie, ou y remet l'icône quand plus aucun fond n'est choisi.
     * Appelée sur le fil d'affichage, l'image est déjà décodée en réduction.
     */
    private void showBackground(@Nullable Bitmap preview) {
        final FragmentNewGroupBinding current = views;
        if (current == null) return;
        final ImageView target = current.includeMedia.addMediaContentByGallery;
        if (preview == null) target.setImageDrawable(galleryIcon);
        else new fonctionRounted(preview, R.color.color_Green_Avatar, requireContext(), target);
    }

    /**
     * Un {@link TextWatcher} dont on ne réécrit que ce qui sert.
     */
    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }
    }
}
