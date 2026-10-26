package com.project_t48.t8.fragment;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.databinding.FragmentNewGroupBinding;
import com.project_t48.t8.fonction.fonctionButtonTextAnimator;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionCreateGroup;
import com.project_t48.t8.fonction.fonctionDecodeBitmap;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionPickerSelect;
import com.project_t48.t8.fonction.fonctionProgressButton;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.PickerItem;
import com.project_t48.t8.newgroup.GroupTypeSpinner;
import com.project_t48.t8.newgroup.NewGroupForm;
import com.project_t48.t8.newgroup.NewGroupPreview;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;

import java.io.File;
import java.time.Clock;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * L'écran de création d'un groupe : le formulaire, l'aperçu de la ligne que le groupe aura dans la liste,
 * et le choix d'un fond par la galerie ou la caméra.
 *
 * <p>Tout se lie dans {@link #onViewCreated}, une fois par vue : liée depuis {@code onResume}, la saisie
 * ajoutait à chaque retour sur l'écran un écouteur de plus sur les mêmes champs.
 */
public class fragmentNewGroup extends Fragment
        implements fonctionPickerSelect.FonctionPickerResult,
        fonctionT8Dialog.ActionCamera {

    /**
     * Le dossier distant du fond d'un groupe, sous {@code ressources_Group_<idGroup>/}, et le nom du
     * fichier : l'adresse du fond est connue avant la fin du dépôt. Même rangement que les médias de
     * message (hypothèse : le serveur de ressources place le dépôt sous {@code RessourceUser/<idUser>/}).
     */
    private static final String BACKGROUND_DIR = "background";
    private static final String BACKGROUND_NAME = "background.jpg";
    /**
     * La taille visée, en kilo-octets, du fond déposé.
     */
    private static final int BACKGROUND_MAX_KB = 500;

    /**
     * Les vues de l'écran, de {@link #onCreateView} à {@link #onDestroyView}.
     */
    @Nullable
    private FragmentNewGroupBinding views;
    /**
     * Le chemin local du fond choisi, ou une chaîne vide.
     */
    private volatile String imgDecodableString = "";
    @NonNull
    private enumTypeGroup value_spinner = enumTypeGroup.Public;

    @NonNull
    public static fragmentNewGroup CustomInstance() {
        return new fragmentNewGroup();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        views = FragmentNewGroupBinding.inflate(inflater, container, false);
        return views.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final NewGroupPreview preview = new NewGroupPreview(views.demoNewGroup, requireContext());
        bindTexts();
        bindFields(preview);
        bindMedia();
        bindValidation();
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
        field.setError(getString(R.string.error_field_required));
        field.startAnimation(AnimationUtils.loadAnimation(requireContext(), R.anim.vibration_text));
    }

    /**
     * Le cercle du créateur autorise-t-il les images ? Sans cette règle, ni la galerie ni la caméra ne servent.
     */
    private boolean imageAllowed() {
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);
        return rule.infoCircleWs(R.integer.IMAGE, false) && rule.getSizeRule() > 0;
    }

    private void showImageNotAllowed() {
        fonctionSnackBarService.make(requireContext(), getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
    }

    private void bindTexts() {
        views.textTitle.setText(R.string.new_group_title);
        views.textInfo.setText(R.string.inscription_message);
        views.textBackround.setText(R.string.new_group_background);
    }

    /**
     * Les champs du formulaire : le type, et le nom et les étiquettes dont l'aperçu suit la saisie.
     */
    private void bindFields(@NonNull NewGroupPreview preview) {
        GroupTypeSpinner.install(views.spinnerStatus, type -> value_spinner = type);
        fonctionUserPreferences.tintAccent(views.editNameGroupe);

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
                    new fonctionModificationInterface(host, host).ListenerPickerMedia(current.includeMediaPicker.getRoot(), null, false, false, this, R.color.color_Cyan_Light, true);
                });
            } else {
                showImageNotAllowed();
            }
        });

        if (imageAllowed()) {
            new fonctionModificationInterface(requireContext(), requireActivity()).camera(views.includeCamera.getRoot(),
                    activityPermission.gate(views.includeMedia.addMediaContentByCamera, activityPermission.Kind.CAMERA), null, true, this);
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
        screen.buttonValidation.setText(R.string.button_submit);
        fonctionProgressButton.bindProgressButton(screen.buttonValidation);
        fonctionButtonTextAnimator.attachTextChangeAnimator(screen.buttonValidation);
        final fonctionDisposeProgressButton disposeProgressButton =
                new fonctionDisposeProgressButton(requireContext(), screen.buttonValidation,
                        ContextCompat.getColor(requireContext(), R.color.color_Blue_Grey_var_4), 10, 8, true);

        screen.buttonValidation.setOnClickListener(v -> {
            // les champs obligatoires doivent être remplis : chacun de ceux qui manquent est signalé
            final NewGroupForm form = NewGroupForm.read(screen.editNameGroupe.getText(), screen.editDescriptif.getText(),
                    screen.editTag.getText(), value_spinner);
            final Set<NewGroupForm.Field> missing = form.validate();
            if (missing.contains(NewGroupForm.Field.NAME)) markMissing(screen.editNameGroupe);
            if (missing.contains(NewGroupForm.Field.DESCRIPTION)) markMissing(screen.editDescriptif);
            if (missing.contains(NewGroupForm.Field.TAGS)) markMissing(screen.editTag);
            if (!missing.isEmpty()) return;

            disposeProgressButton.left();
            final String userId = fonctionUserPreferences.getIdUserCurrent();
            String id_group = fonctionIdUtil.generate(enumLength.idMedium);
            // le groupe est daté à la validation, non à l'affichage de l'écran
            modelGroup group = form.toGroup(id_group, userId, Clock.systemDefaultZone());

            // le fond est déposé sur le serveur de ressources : le groupe porte son adresse, pas le chemin
            // local, que les autres appareils ne peuvent pas lire
            final String localBackground = imgDecodableString;
            if (!localBackground.isEmpty()) {
                final String dir = "ressources_Group_" + id_group + "/" + BACKGROUND_DIR;
                group.setBackground(fragmentUploadImage.remotePath(userId, dir, BACKGROUND_NAME));
                fragmentUploadImage.enqueue(requireContext(), dir, BACKGROUND_NAME, localBackground, BACKGROUND_MAX_KB);
            }

            new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(screen.includeMediaPicker.getRoot(), null, false, false, this, R.color.color_Indigo_Light, false);
            new fonctionCreateGroup(getContext(), group, disposeProgressButton,
                    message -> fonctionSnackBarService.make(getContext(), message, Snackbar.LENGTH_LONG).show())
                    .send();
        });
    }

    /**
     * Picker result.
     *
     * @param multipleSelect the multiple select
     * @param remove         the remove
     */
    @Override
    public void PickerResult(@NonNull ConcurrentHashMap<String, PickerItem> multipleSelect, Boolean remove) {
        new Thread(() -> {
            String chosen = "";
            for (Map.Entry<String, PickerItem> entry : multipleSelect.entrySet()) {
                if (entry.getValue().isSelected()) {
                    chosen = entry.getValue().getMedia().getPath();
                    break;
                }
            }
            imgDecodableString = chosen != null ? chosen : "";
            showBackground(imgDecodableString);
        }).start();
    }

    /**
     * La photo prise devient le fond du groupe, comme un choix dans la galerie.
     */
    @Override
    public void CameraAction(boolean sendImmediately, enumRefMedia type, File media) {
        if (type != enumRefMedia.simpleImage || media == null) return;
        imgDecodableString = media.getAbsolutePath();
        new Thread(() -> showBackground(media.getAbsolutePath())).start();
    }

    /**
     * Montre l'aperçu du fond. L'image est décodée en réduction ici, sur un fil de travail : seul le
     * résultat est posé sur le fil d'affichage.
     */
    private void showBackground(@NonNull String path) {
        final Bitmap preview = path.isEmpty() ? null : fonctionDecodeBitmap.decodeSampledBitmapFromResource(path, 200, 200);
        final android.app.Activity activity = getActivity();
        if (activity == null || preview == null) return;
        activity.runOnUiThread(() -> {
            final FragmentNewGroupBinding current = views;
            if (current != null && isAdded())
                new fonctionRounted(preview, R.color.color_Green_Avatar, requireContext(), current.includeMedia.addMediaContentByGallery);
        });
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
