package com.project_t48.t8.fragment;

import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterGroupT8;
import com.project_t48.t8.adapter.adapterGroupTag;
import com.project_t48.t8.adapter.adapterPicker;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.fonction.fonctionCreateGroup;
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
import java.sql.Timestamp;
import java.util.ArrayList;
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

    @NonNull
    String[] imageSelected = new String[4];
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
    private String imgDecodableString = "";
/**
 * The Item.
 */
    /**
     * The Ressource.
     */
    private String Ressource;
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
    public static final fragmentNewGroup CustomInstance() {
        fragmentNewGroup groupActivity = new fragmentNewGroup();
        Bundle bdl = new Bundle(1);
        groupActivity.setArguments(bdl);
        return groupActivity;
    }

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        assert getArguments() != null;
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

        return view;
    }

    /**
     * On resume.
     */
    @Override
    public void onResume() {
        super.onResume();
        imageSelected[0] = "";
        affichage();
    }

    private void affichage() {
        ArrayList<String> listTags = new ArrayList<>();
        user_logo = view.findViewById(R.id.PhotoUser);

        if (getImageUser(fonctionUserPreferences.getIdUserCurrent()) == null) {

            ArrayList<modelUserWs> userWsArrayList = new ArrayList<>();
            userWsArrayList.add(getUserService(fonctionUserPreferences.getIdUserCurrent()));

            new callDownloadImageUserWs(getContext(), fonctionModificationInterface.convertDpToPx(requireContext(), 50),
                    fonctionModificationInterface.convertDpToPx(getContext(), 50), true, user_logo, (adapterGroupT8) null).executeOrder(Executors.newSingleThreadExecutor(), userWsArrayList);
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

        adapterGroupTag groupTag = new adapterGroupTag(getActivity());

        tags.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        tags.setAdapter(groupTag);

        /**
         * The Date.
         */
        TextView date1 = view.findViewById(R.id.Date);
        Timestamp date = new Timestamp(System.currentTimeMillis());

        date1.setText(new fonctionDate(getActivity()).convertMilisecond(date.getTime(), true));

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
                switch (position) {
                    case 0 -> {
                        value_spinner = enumTypeGroup.Public;
                        Ressource = getActivity().getResources().getString(R.string.Group_Statut) + " "
                                + value_spinner.toString() + " " + requireContext().getResources().getString(R.string.Group_public)
                                + " " + getActivity().getResources().getString(R.string.Group_user_name)
                                + getUserService(fonctionUserPreferences.getIdUserCurrent()).getName();
                    }
                    case 1 -> {
                        value_spinner = enumTypeGroup.Protected;
                        Ressource = getActivity().getResources().getString(R.string.Group_Statut) + " " + value_spinner.toString() + " " + getActivity().getResources().getString(R.string.Group_protected)
                                + " " + getActivity().getResources().getString(R.string.Group_user_name) + getUserService(fonctionUserPreferences.getIdUserCurrent()).getName();
                    }
                    case 2 -> {
                        value_spinner = enumTypeGroup.Private;
                        Ressource = getActivity().getResources().getString(R.string.Group_Statut)
                                + " " + value_spinner.toString() + " " + requireContext().getResources().getString(R.string.Group_private)
                                + " " + getActivity().getResources().getString(R.string.Group_user_name) + getUserService(fonctionUserPreferences.getIdUserCurrent()).getName();
                    }
                    default -> {
                        value_spinner = enumTypeGroup.Public;
                        Ressource = getActivity().getResources().getString(R.string.Group_Statut) + " " + value_spinner.toString() + " " +
                                requireContext().getResources().getString(R.string.Group_public) + " "
                                + getActivity().getResources().getString(R.string.Group_user_name) + getUserService(fonctionUserPreferences.getIdUserCurrent()).getName();
                    }
                }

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
                    Matcher matcherFlag = Pattern.compile("[A-Za-z0-9-_]+\\s").matcher(message);

                    while (matcherFlag.find()) {
                        String flagType = matcherFlag.group();

                        listTags.add(flagType);
                        if (!groupTag.containItem(flagType)) {
                            groupTag.add(flagType);
                        }
                    }
                    groupTag.removeByList(listTags);
                    listTags.clear();

                } else {
                    tags.setVisibility(View.GONE);
                    if (groupTag.getItemCount() > 0) {
                        groupTag.removeAll();
                    }
                }

            }
        });

        fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);

        galleryAdd = view.findViewById(R.id.add_media_content_by_gallery);
        galleryAdd.setOnClickListener(v -> {
            if (circleRule.infoCircleWs(R.integer.IMAGE, false) && circleRule.getSizeRule() > 0) {
                new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(getActivity().findViewById(R.id.include_media_picker), null, false, false, this, R.color.color_Cyan_Light, true);
            } else {
                fonctionSnackBarService.make(getContext(), getContext().getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
            }
        });

        cameraAdd = view.findViewById(R.id.add_media_content_by_camera);
        if (circleRule.infoCircleWs(R.integer.IMAGE, false) && circleRule.getSizeRule() > 0) {
            new fonctionModificationInterface(getContext(), getActivity()).camera(getActivity().findViewById(R.id.include_camera), cameraAdd, null, true, this);
        } else {
            fonctionSnackBarService.make(getContext(), getContext().getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
        }

        Button validation = view.findViewById(R.id.button_validation);
        validation.setText(R.string.button_submit);
        fonctionProgressButton.bindProgressButton(validation);
        fonctionButtonTextAnimator.attachTextChangeAnimator(validation);
        fonctionDisposeProgressButton disposeProgressButton =
                new fonctionDisposeProgressButton(getContext(), validation, getContext().getResources().getColor(R.color.color_Blue_Grey_var_4, null),
                        10, 8, true);

        validation.setOnClickListener(v -> {
            // verifiaction que les champs obligatoire sont repli
            if (nom_edit != null && !nom_edit.getText().toString().isEmpty() && descriptif_edit != null && !descriptif_edit.getText().toString().isEmpty() &&
                    !groupTag.getItems().isEmpty()) {
                disposeProgressButton.left();
                String id_group = fonctionIdUtil.generate(enumLength.idMedium);
                modelGroup group = new modelGroup();
                group.setDescriptif(descriptif_edit.getText().toString());
                group.setName(nom_edit.getText().toString());
                group.setIdGroup(id_group);
                group.setIdUser(fonctionUserPreferences.getIdUserCurrent());
                group.setTags(groupTag.getItems());
                group.setBackground(imgDecodableString);
                group.setTypeGroup(value_spinner);
                group.setDate(date.getTime());

                new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(requireActivity().findViewById(R.id.include_media_picker), null, false, false, this, R.color.color_Indigo_Light, false);
                new fonctionCreateGroup(getContext(), group, disposeProgressButton,
                        message -> fonctionSnackBarService.make(getContext(), message, Snackbar.LENGTH_LONG).show())
                        .send();

            }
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

            for (Map.Entry<String, adapterPicker.selected> entry : multipleSelect.entrySet()) {
                if (entry.getValue().isSelected()) {
                    requireActivity().runOnUiThread(() -> {
                        new fonctionRounted(BitmapFactory.decodeFile(entry.getValue().getMediaSelectedBrut().getPath()), "#7CB342", this.getContext(), galleryAdd);
                    });
                    imgDecodableString = entry.getValue().getMediaSelectedBrut().getPath();
                    break;
                } else {
                    imgDecodableString = "";
                }
            }
        }).start();
    }

    @Override
    public void CameraAction(boolean sendImmediately, enumRefMedia type, File media) {

    }
}
