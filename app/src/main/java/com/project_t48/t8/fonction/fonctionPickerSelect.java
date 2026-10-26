package com.project_t48.t8.fonction;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterPicker;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefMedia;
import com.project_t48.t8.model.modelCommonWs;
import com.projectt48.T6.model.modelMedia;

import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The type Fonction picker select.
 */
public class fonctionPickerSelect implements adapterPicker.InterfacePicker {

    /**
     * The Olds position.
     */
    private final ArrayList<String> oldsPosition = new ArrayList<String>();
    @NonNull
    ConcurrentHashMap<String, adapterPicker.selected> list = new ConcurrentHashMap<>();

    /**
     * The Old position.
     */
    private int oldPosition = -1;
    /**
     * The Image adapter.
     */
    private adapterPicker imageAdapter;
/**
 * The Multiple select.
 */
    /**
     * The Context.
     */
    private Context context;
    /**
     * The Parent.
     */
    private RecyclerView parent;

    /**
     * The Is multiple select.
     */
    private boolean IsMultipleSelect;
    /**
     * The Result.
     */
    private FonctionPickerResult result;
    private int maxSize;
    /**
     * The Size.
     */
    private double Size;
    /**
     * The Number.
     */
    private int number;
    /**
     * The Compress.
     */
    private boolean compress;

    /**
     * Gets type select.
     *
     * @param context             the context
     * @param parent              the parent
     * @param IsMultipleSelect    the is multiple select
     * @param displayNoImageMedia the display no image media
     * @param result              the result
     * @param returnView          the return view
     */
    void getTypeSelect(@NonNull Context context, @NonNull RecyclerView parent,
                       boolean IsMultipleSelect, boolean displayNoImageMedia, FonctionPickerResult result, @NonNull ReturnView returnView) {
        this.context = context;
        this.parent = parent;
        this.IsMultipleSelect = IsMultipleSelect;
        this.result = result;
        new Thread(() -> {
            boolean[] newReward = new boolean[2];
            fonctionUserPreferences.getIdUserCurrent();
            if (!fonctionUserPreferences.getIdUserCurrent().isEmpty()
                    && modelCommonWs.getUserService(fonctionUserPreferences.getIdUserCurrent()) != null) {
                fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);
                newReward[0] = circleRule.infoCircleWs(R.integer.IMAGE, true);
                newReward[1] = circleRule.infoCircleWs(R.integer.VIDEO, false);

            } else {
                newReward[0] = true;
                newReward[1] = false;
            }

            ArrayList<modelMedia> arrayList = new ArrayList<>();
            imageAdapter = new adapterPicker(Objects.requireNonNull(context), new ArrayList<>(),
                    parent, fonctionPickerSelect.this::interfacePickerPhoto);

            ArrayList<adapterPicker.selected> selecteds = new ArrayList<>();
            if (newReward[0]) {
                arrayList.addAll(fonctionUser.readImage(Objects.requireNonNull(context)));
                for (modelMedia item : arrayList) {
                    adapterPicker.selected selected = new adapterPicker.selected();
                    // une simple affectation : elle lançait un fil par image de la galerie
                    selected.setBitmap(item.getPath());
                    selected.setSelected(false);
                    selected.setAnimation(true);
                    selected.setMediaSelectedBrut(item);
                    selected.setIdItem(fonctionIdUtil.generate(enumLength.idShort));
                    selecteds.add(selected);
                }
            }
            arrayList.clear();
            arrayList = new ArrayList<>();

            if (newReward[1] && displayNoImageMedia) {
                arrayList.addAll(fonctionUser.readVideo(Objects.requireNonNull(context)));
                for (modelMedia item : arrayList) {
                    adapterPicker.selected selected = new adapterPicker.selected();
                    selected.setSelected(false);
                    selected.setAnimation(true);
                    selected.setMediaSelectedBrut(item);
                    // la table des éléments choisis est indexée par cet identifiant : sans lui, choisir une
                    // vidéo levait une NullPointerException dans le fil du clic
                    selected.setIdItem(fonctionIdUtil.generate(enumLength.idShort));
                    selecteds.add(selected);
                }
            }
            parent.setHasFixedSize(true);
            parent.setItemViewCacheSize(selecteds.size());
            parent.setDrawingCacheEnabled(true);
            parent.setDrawingCacheQuality(View.DRAWING_CACHE_QUALITY_AUTO);

            int parentWidth = Math.max(parent.getWidth(), 1);
            parentWidth =
                    parentWidth / (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 95, context.getResources().getDisplayMetrics());

            if (parentWidth == 0) {
                parentWidth = 3;
            }
            int finalParentWidth = parentWidth;
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                if (!selecteds.isEmpty()) {
                    imageAdapter.add(selecteds);
                    GridLayoutManager gridLayoutManager = new GridLayoutManager(context, finalParentWidth, GridLayoutManager.VERTICAL, false);
                    parent.setLayoutManager(gridLayoutManager);
                    parent.setAdapter(imageAdapter);
                    returnView.DisplayView();
                } else {
                    if (!newReward[1] && !newReward[0])
                        fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
                    else
                        fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_no_media_error), Snackbar.LENGTH_LONG).show();
                }
            });
        }).

                start();
    }

    /**
     * Le nombre d'éléments actuellement choisis. {@code list} garde aussi les éléments décochés (avec
     * {@code selected = false}) : sa taille ne diminuait jamais, et après quelques cochages et
     * décochages la limite était atteinte sans qu'aucun élément ne soit choisi, avec un « déjà choisis »
     * faux dans le message.
     */
    private int selectedCount() {
        int count = 0;
        for (adapterPicker.selected entry : list.values()) {
            if (entry.isSelected()) count++;
        }
        return count;
    }

    /**
     * Interface picker photo.
     *
     * @param item     the item
     * @param position the position
     * @param cardView the card view
     * @param size     the size
     */
    @Override
    public synchronized void interfacePickerPhoto(@NonNull modelMedia item, int position, CardView cardView, TextView size) {

        new Thread(() -> {

            if (!fonctionUserPreferences.getIdUserCurrent().isEmpty() && modelCommonWs.getUserService(fonctionUserPreferences.getIdUserCurrent()) != null) {

                compress = fonctionUserPreferences.getCompressImage();

                final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);
                if (item.getMediaType() == enumRefMedia.simpleImage) {
                    // la taille du média est en Mo (voir readImage), comme la règle du cercle
                    Size = item.getSize();
                    maxSize = rule.getSizeRule();

                } else if (item.getMediaType() == enumRefMedia.simpleVideo) {
                    // la durée du média est en minutes (voir readVideo), la règle du cercle en millisecondes
                    Size = item.getSize();
                    maxSize = (int) rule.getVideoDurationRuleMinutes();
                }
                number = rule.getNumberRule();
                if (maxSize > 0 && maxSize >= Size || (compress && item.getMediaType() == enumRefMedia.simpleImage)) {
                    if (!IsMultipleSelect) {
                        new Thread(() -> {
                            if (oldPosition == -1) {
                                new Thread(() -> {
                                    if (maxSize < Size && (compress && item.getMediaType() == enumRefMedia.simpleImage)) {
                                        new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() -> Snackbar.make(parent,
                                                context.getResources().getText(R.string.picker_camera_resize_image), Snackbar.LENGTH_SHORT).setTextColor(context.getResources().getColor(R.color.color_Blue_Light)).show())).start();
                                    }
                                    oldPosition = position;
                                    adapterPicker.selected selected = imageAdapter.getItem(position);
                                    if (selected != null) {
                                        selected.setSelected(true);

                                        list.remove(selected.getIdItem());
                                        list.put(selected.getIdItem(), selected);
                                        result.PickerResult(list, null);

                                        parent.post(() -> imageAdapter.notifyItemChanged(position, null));
                                        parent.post(() -> new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() -> imageAdapter.notifyItemChanged(position))).start());
                                    }
                                }).start();
                            } else {
                                new Thread(() -> {
                                    if (oldPosition == position) {
                                        new Thread(() -> {
                                            adapterPicker.selected selected = imageAdapter.getItem(position);
                                            if (selected != null) {
                                                selected.setSelected(false);

                                                list.remove(selected.getIdItem());
                                                list.put(selected.getIdItem(), selected);
                                                result.PickerResult(list, null);

                                                parent.post(() -> imageAdapter.notifyItemChanged(position, null));
                                                parent.post(() -> new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() -> imageAdapter.notifyItemChanged(position))).start());
                                            }
                                            oldPosition = -1;
                                        }).start();
                                    } else {
                                        new Thread(() -> {
                                            adapterPicker.selected selected = imageAdapter.getItem(oldPosition);
                                            if (selected != null) {
                                                selected.setSelected(false);

                                                list.remove(selected.getIdItem());
                                                list.put(selected.getIdItem(), selected);

                                                parent.post(() -> imageAdapter.notifyItemChanged(oldPosition, null));
                                                parent.post(() -> new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() -> imageAdapter.notifyItemChanged(oldPosition))).start());
                                            }
                                            selected = imageAdapter.getItem(position);
                                            if (selected != null) {
                                                selected.setSelected(true);

                                                list.remove(selected.getIdItem());
                                                list.put(selected.getIdItem(), selected);
                                                result.PickerResult(list, null);

                                                parent.post(() -> imageAdapter.notifyItemChanged(position, null));
                                                parent.post(() -> new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() -> imageAdapter.notifyItemChanged(position))).start());
                                            }
                                            oldPosition = position;
                                        }).start();
                                    }
                                }).start();
                            }
                        }).start();
                    } else {
                        new Thread(() -> {
                            if (!oldsPosition.contains(String.valueOf(position))) {
                                if (number > selectedCount()) {
                                    if (maxSize < Size && (compress && item.getMediaType() == enumRefMedia.simpleImage)) {
                                        new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() -> Snackbar.make(parent,
                                                context.getResources().getText(R.string.picker_camera_resize_image), Snackbar.LENGTH_SHORT).setTextColor(context.getResources().getColor(R.color.color_Blue_Light)).show())).start();
                                    }
                                    new Thread(() -> {
                                        oldsPosition.add(String.valueOf(position));
                                        adapterPicker.selected selected = imageAdapter.getItem(position);
                                        if (selected != null) {
                                            selected.setSelected(true);

                                            list.remove(selected.getIdItem());
                                            list.put(selected.getIdItem(), selected);
                                            result.PickerResult(list, null);

                                            parent.post(() -> imageAdapter.notifyItemChanged(position, null));
                                            parent.post(() -> new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() -> imageAdapter.notifyItemChanged(position))).start());
                                        }
                                    }).start();
                                } else {
                                    new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() ->
                                            fonctionSnackBarService.make(context, Objects.requireNonNull(context).getString(R.string.picker_max_number_error, number, selectedCount()),
                                                    Snackbar.LENGTH_LONG).show()
                                    )).start();
                                }
                            } else {
                                new Thread(() -> {
                                    oldsPosition.remove(String.valueOf(position));
                                    adapterPicker.selected selected = imageAdapter.getItem(position);
                                    if (selected != null) {
                                        selected.setSelected(false);

                                        list.remove(selected.getIdItem());
                                        list.put(selected.getIdItem(), selected);
                                        result.PickerResult(list, null);

                                        parent.post(() -> imageAdapter.notifyItemChanged(position, null));
                                        parent.post(() -> new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() -> imageAdapter.notifyItemChanged(position))).start());
                                    }
                                }).start();
                            }

                        }).start();
                    }
                } else {

                    new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() ->
                            fonctionSnackBarService.make(context,
                                    Objects.requireNonNull(context).getString(R.string.picker_max_size_error, maxSize, String.valueOf(Size)), Snackbar.LENGTH_LONG).show()
                    )).start();
                }
            } else {
                // l'orsque l'id de l'user est ,null on permet l'insertion uniquement d'une seule photo quelque soi sa taille

                if (item.getMediaType() == enumRefMedia.simpleImage) {
                    Size = item.getSize();
                    new Thread(() -> {
                        if (oldPosition == -1) {
                            new Thread(() -> {
                                oldPosition = position;
                                adapterPicker.selected selected = imageAdapter.getItem(position);
                                if (selected != null) {
                                    selected.setSelected(true);

                                    list.remove(selected.getIdItem());
                                    list.put(selected.getIdItem(), selected);
                                    result.PickerResult(list, null);

                                    parent.post(() -> imageAdapter.notifyItemChanged(position, null));
                                    parent.post(() -> new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() -> imageAdapter.notifyItemChanged(position))).start());
                                }
                            }).start();
                        } else {
                            new Thread(() -> {
                                if (oldPosition == position) {
                                    new Thread(() -> {
                                        adapterPicker.selected selected = imageAdapter.getItem(position);
                                        if (selected != null) {
                                            selected.setSelected(false);

                                            list.remove(selected.getIdItem());
                                            list.put(selected.getIdItem(), selected);
                                            result.PickerResult(list, null);

                                            parent.post(() -> imageAdapter.notifyItemChanged(position, null));
                                            parent.post(() -> new Thread(() -> fonctionCallHandlerSecure.runOnUiThread(() -> imageAdapter.notifyItemChanged(position))).start());
                                        }
                                    }).start();
                                    oldPosition = -1;

                                }
                            }).start();
                        }
                    }).start();
                }
            }
        }).start();
    }

    /**
     * The interface Return view.
     */
    public interface ReturnView {
        /**
         * Display view.
         */
        void DisplayView();
    }

    /**
     * The interface Fonction picker result.
     */
    public interface FonctionPickerResult {
        /**
         * Picker result.
         *
         * @param remove the remove
         */
        void PickerResult(ConcurrentHashMap<String, adapterPicker.selected> list, Boolean remove);
    }
}
