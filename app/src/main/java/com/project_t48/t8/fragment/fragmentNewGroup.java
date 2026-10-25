package com.project_t48.t8.fragment;

import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.adapter.adapterGroupT8;
import com.project_t48.t8.adapter.adapterGroupTag;
import com.project_t48.t8.adapter.adapterPicker;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.fonction.fonctionCreateGroup;
import com.project_t48.t8.fonction.fonctionDecodeBitmap;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.enums.enumTypeGroup;
import com.project_t48.t8.fonction.fonctionButtonTextAnimator;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionPickerSelect;
import com.project_t48.t8.fonction.fonctionProgressButton;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelUserWs;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The type Fragment new group.
 */
public class fragmentNewGroup extends Fragment
        implements fonctionPickerSelect.FonctionPickerResult,
        fonctionT8Dialog.ActionCamera {

    /**
     * Les types de groupe, dans l'ordre du sélecteur (R.array.spiner_groupe).
     */
    private static final enumTypeGroup[] TYPES = {enumTypeGroup.Public, enumTypeGroup.Protected, enumTypeGroup.Private};

    /**
     * Une étiquette : lettres (accents compris), chiffres, tiret et soulignement, terminée par un blanc
     * ou par la fin de la saisie. Le groupe 2 est vide quand c'est la fin de la saisie.
     */
    private static final Pattern TAG = Pattern.compile("([\\p{L}\\p{N}_-]+)(\\s|$)");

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
     * The View.
     */
    private View view;
    /**
     * The Photo edit.
     */
    private ImageView galleryAdd, cameraAdd, /**
     * The User logo.
     */
    user_logo;
    /**
     * The Nom edit.
     */
    private EditText nom_edit;
    private EditText /**
     * The Descriptif edit.
     */
            descriptif_edit;
    private TextView /**
     * The Name group.
     */
            name_group;
    /**
     * The Img decodable string.
     */
    private volatile String imgDecodableString = "";
    /**
     * Vrai une fois l'écran lié à ses vues : la liaison ne se refait pas à chaque reprise.
     */
    private boolean bound;
    @NonNull
    private enumTypeGroup value_spinner = enumTypeGroup.Public;
/**
 * The Tableau user.
 */
    /**
     * The Backround.
     */
    private ConstraintLayout backround;
    /**
     * The Frame.
     */
    private View frame;

/**
 * The Color theme.
 */

    /**
     * Custom instance fragment new group.
     *
     * @return the fragment new group
     */
    @NonNull
    public static fragmentNewGroup CustomInstance() {
        return new fragmentNewGroup();
    }

    /**
     * On create view view.
     *
     * @param inflater           the inflater
     * @param container          the container
     * @param savedInstanceState the saved instance state
     * @return the view
     */
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        view = inflater.inflate(R.layout.fragment_new_group, container, false);
        bound = false;

        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        bound = false;
    }

    /**
     * On resume.
     */
    @Override
    public void onResume() {
        super.onResume();
        // chaque reprise ajoutait un écouteur de plus sur les mêmes champs : la liaison se fait une fois
        if (bound) return;
        bound = true;
        affichage();
    }

    /**
     * Les étiquettes saisies, sans doublon et dans l'ordre. Sans {@code includeLast}, la dernière n'est
     * prise que si un blanc la termine (elle est encore en cours de saisie) ; à la validation, elle
     * compte aussi.
     */
    @NonNull
    private static ArrayList<String> parseTags(@NonNull String text, boolean includeLast) {
        final LinkedHashSet<String> tags = new LinkedHashSet<>();
        final Matcher matcher = TAG.matcher(text);
        while (matcher.find()) {
            if (includeLast || !matcher.group(2).isEmpty()) tags.add(matcher.group(1));
        }
        return new ArrayList<>(tags);
    }

    /**
     * Signale un champ obligatoire resté vide : message sur le champ et vibration, comme l'écran de
     * connexion.
     */
    private void markMissing(@NonNull EditText field) {
        field.setError(getString(R.string.error_field_required));
        field.startAnimation(AnimationUtils.loadAnimation(requireContext(), R.anim.vibration_text));
    }

    private void affichage() {
        user_logo = view.findViewById(R.id.PhotoUser);

        if (getImageUser(fonctionUserPreferences.getIdUserCurrent()) == null) {

            // le profil peut ne pas être chargé : l'avatar attend alors, plutôt que de planter le téléchargement
            final modelUserWs me = getUserService(fonctionUserPreferences.getIdUserCurrent());
            if (me != null) {
                ArrayList<modelUserWs> userWsArrayList = new ArrayList<>();
                userWsArrayList.add(me);

                new callDownloadImageUserWs(getContext(), fonctionModificationInterface.convertDpToPx(requireContext(), 50),
                        fonctionModificationInterface.convertDpToPx(getContext(), 50), true, user_logo, (adapterGroupT8) null).executeOrder(Executors.newSingleThreadExecutor(), userWsArrayList);
            }
        } else {
            new fonctionRounted(getImageUser(fonctionUserPreferences.getIdUserCurrent()), "#7CB342", getContext(), user_logo);
        }

        /**
         * The Label title.
         */
        TextView label_title = view.findViewById(R.id.text_title);
        label_title.setText(R.string.newGroup_title);
        fonctionUserPreferences.ApplyThemeForView(label_title, -1);

        //##                               partie include                                        ##

        frame = view.findViewById(R.id.demoNewGroup);
        fonctionUserPreferences.ApplyThemeForView(frame, -1);
        fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.frameLayout2), -1);
        name_group = view.findViewById(R.id.Connected);
        name_group.setVisibility(View.INVISIBLE);
        fonctionUserPreferences.ApplyThemeForView(name_group, 1);
        backround = view.findViewById(R.id.layout_group_item);
        fonctionUserPreferences.ApplyThemeForView(backround, -1);

        view.findViewById(R.id.infoReportItemGroup).setVisibility(View.GONE);
        fonctionUserPreferences.ApplyThemeForCardView(view.findViewById(R.id.cardViewGroup), -1);

        RecyclerView tags = view.findViewById(R.id.tags);
        tags.setVisibility(View.INVISIBLE);
        fonctionUserPreferences.ApplyThemeForView(tags, 1);

        adapterGroupTag groupTag = new adapterGroupTag();

        tags.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        tags.setAdapter(groupTag);

        /**
         * The Date.
         */
        TextView date1 = view.findViewById(R.id.Date);
        // la date d'aperçu ; celle du groupe est prise à la validation
        date1.setText(new fonctionDate(getActivity()).convertMilisecond(System.currentTimeMillis(), true));

        /**
         * The Label info.
         */
        TextView label_info = view.findViewById(R.id.text_info);
        label_info.setText(R.string.Inscription_message);
        fonctionUserPreferences.ApplyThemeForView(label_info, -1);

        /**
         * The Nom.
         */
        TextView nom = view.findViewById(R.id.name_group);
        nom.setText(R.string.newGroup_name);
        Spinner spinnerStatut = view.findViewById(R.id.spinner_status);
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(getContext(), R.array.spiner_groupe, R.layout.item_spiner);
        adapter.setDropDownViewResource(R.layout.item_spiner);
        adapter.setDropDownViewTheme(getContext().getTheme());

        spinnerStatut.setAdapter(adapter);
        spinnerStatut.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                value_spinner = position >= 0 && position < TYPES.length ? TYPES[position] : enumTypeGroup.Public;
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        TextView photo = view.findViewById(R.id.text_backround);
        photo.setText(R.string.newGroup_background);

        /**
         * The Statu.
         */
        TextView statu = view.findViewById(R.id.status_group);
        statu.setText(R.string.newGroup_statut);

        /**
         * The Label descriptif.
         */
        TextView label_descriptif = view.findViewById(R.id.text_descriptif);
        label_descriptif.setText(R.string.newGroup_descriptif);

        descriptif_edit = view.findViewById(R.id.edit_descriptif);
        nom_edit = view.findViewById(R.id.edit_name_groupe);
        fonctionUserPreferences.ApplyThemeForView(nom_edit, 1);

        nom_edit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

                if (nom_edit.getText().length() <= 0) name_group.setVisibility(View.INVISIBLE);
                else {
                    name_group.setVisibility(View.VISIBLE);
                    name_group.setText(nom_edit.getText());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {

            }
        });

        TextView label_tag = view.findViewById(R.id.text_tag);
        label_tag.setText(R.string.newGroup_tag);

        /**
         * The Edit tag.
         */
        EditText edit_tag = view.findViewById(R.id.edit_tag);
        edit_tag.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(@NonNull Editable s) {

                String message = s.toString();
                if (!message.isEmpty()) {
                    tags.setVisibility(View.VISIBLE);
                    // seules les étiquettes terminées par un blanc s'affichent en puces
                    groupTag.setAll(parseTags(message, false));
                } else {
                    tags.setVisibility(View.GONE);
                    groupTag.setAll(null);
                }

            }
        });

        fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);

        galleryAdd = view.findViewById(R.id.add_media_content_by_gallery);
        galleryAdd.setOnClickListener(v -> {
            if (circleRule.infoCircleWs(R.integer.IMAGE, false) && circleRule.getSizeRule() > 0) {
                // la galerie ne s'ouvre qu'avec l'accès aux photos, demandé à ce moment-là
                activityPermission.ensure(requireContext(), activityPermission.Kind.MEDIA, () -> {
                    // l'écran a pu être recréé pendant la demande : la prochaine pression rouvrira la galerie
                    final android.app.Activity host = getActivity();
                    if (host == null || !isAdded()) return;
                    new fonctionModificationInterface(host, host).ListenerPickerMedia(host.findViewById(R.id.include_media_picker), null, false, false, this, R.color.color_Cyan_Light, true);
                });
            } else {
                fonctionSnackBarService.make(getContext(), getContext().getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
            }
        });

        cameraAdd = view.findViewById(R.id.add_media_content_by_camera);
        if (circleRule.infoCircleWs(R.integer.IMAGE, false) && circleRule.getSizeRule() > 0) {
            new fonctionModificationInterface(getContext(), getActivity()).camera(getActivity().findViewById(R.id.include_camera),
                    activityPermission.gate(cameraAdd, activityPermission.Kind.CAMERA), null, true, this);
        } else {
            fonctionSnackBarService.make(getContext(), getContext().getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
        }

        Button validation = view.findViewById(R.id.button_validation);
        validation.setText(R.string.button_submit);
        fonctionProgressButton.bindProgressButton(validation);
        fonctionButtonTextAnimator.attachTextChangeAnimator(validation);
        fonctionDisposeProgressButton disposeProgressButton =
                new fonctionDisposeProgressButton(getContext(), validation, ContextCompat.getColor(getContext(), R.color.color_Blue_Grey_var_4),
                        10, 8, true);

        validation.setOnClickListener(v -> {
            // les champs obligatoires doivent être remplis : chacun de ceux qui manquent est signalé
            final String name = nom_edit.getText().toString().trim();
            final String descriptif = descriptif_edit.getText().toString().trim();
            // la dernière étiquette compte même sans blanc après elle
            final ArrayList<String> tagsEntered = parseTags(edit_tag.getText().toString(), true);
            boolean missing = false;
            if (name.isEmpty()) {
                markMissing(nom_edit);
                missing = true;
            }
            if (descriptif.isEmpty()) {
                markMissing(descriptif_edit);
                missing = true;
            }
            if (tagsEntered.isEmpty()) {
                markMissing(edit_tag);
                missing = true;
            }
            if (missing) return;

            disposeProgressButton.left();
            final String userId = fonctionUserPreferences.getIdUserCurrent();
            String id_group = fonctionIdUtil.generate(enumLength.idMedium);
            modelGroup group = new modelGroup();
            group.setDescriptif(descriptif);
            group.setName(name);
            group.setIdGroup(id_group);
            group.setIdUser(userId);
            group.setTags(tagsEntered);
            group.setTypeGroup(value_spinner);
            group.setDate(System.currentTimeMillis());

            // le fond est déposé sur le serveur de ressources : le groupe porte son adresse, pas le chemin
            // local, que les autres appareils ne peuvent pas lire
            final String localBackground = imgDecodableString;
            if (!localBackground.isEmpty()) {
                final String dir = "ressources_Group_" + id_group + "/" + BACKGROUND_DIR;
                group.setBackground(fragmentUploadImage.remotePath(userId, dir, BACKGROUND_NAME));
                fragmentUploadImage.enqueue(requireContext(), dir, BACKGROUND_NAME, localBackground, BACKGROUND_MAX_KB);
            }

            new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(requireActivity().findViewById(R.id.include_media_picker), null, false, false, this, R.color.color_Indigo_Light, false);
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
    public void PickerResult(@NonNull ConcurrentHashMap<String, adapterPicker.selected> multipleSelect, Boolean remove) {
        new Thread(() -> {
            String chosen = "";
            for (Map.Entry<String, adapterPicker.selected> entry : multipleSelect.entrySet()) {
                if (entry.getValue().isSelected()) {
                    chosen = entry.getValue().getMediaSelectedBrut().getPath();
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
            if (galleryAdd != null && isAdded())
                new fonctionRounted(preview, "#7CB342", getContext(), galleryAdd);
        });
    }
}
