package com.project_t48.t8.fonction;

import android.content.Context;
import android.util.Log;
import android.util.TypedValue;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.PickerSelectionListener;
import com.project_t48.t8.adapter.adapterPicker;
import com.project_t48.t8.chat.CameraMediaRules;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefMedia;
import com.project_t48.t8.model.PickerItem;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelMedia;

import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The type Fonction picker select.
 */
public class fonctionPickerSelect implements PickerSelectionListener {

    /**
     * La session de chat du processus : le sélecteur lit les droits du cercle de l'utilisateur courant. Il se
     * crée à la demande, dans le gabarit d'une fenêtre ; c'est ici que la session lui est donnée.
     */
    private final ChatSession session = T8Context.session();

    /**
     * The Olds position.
     */
    private final ArrayList<String> oldsPosition = new ArrayList<String>();
    @NonNull
    ConcurrentHashMap<String, PickerItem> list = new ConcurrentHashMap<>();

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
            try {
                load(context, parent, displayNoImageMedia, returnView);
            } catch (RuntimeException e) {
                // la galerie illisible (permission retirée, média corrompu) : un fil brut qui lève fait tomber
                // l'application, le sélecteur reste simplement vide
                Log.w("fonctionPickerSelect", "galerie illisible : " + e);
            }
        }, "t8PickerLoad").start();
    }

    private void load(@NonNull Context context, @NonNull RecyclerView parent, boolean displayNoImageMedia,
                      @NonNull ReturnView returnView) {
        {
            boolean[] newReward = new boolean[2];
            fonctionUserPreferences.getIdUserCurrent();
            if (!fonctionUserPreferences.getIdUserCurrent().isEmpty()
                    && session.users().await(fonctionUserPreferences.getIdUserCurrent()) != null) {
                fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(session, fonctionUserPreferences.getIdUserCurrent());
                newReward[0] = circleRule.infoCircleWs(R.integer.IMAGE, true);
                newReward[1] = circleRule.infoCircleWs(R.integer.VIDEO, false);

            } else {
                newReward[0] = true;
                newReward[1] = false;
            }

            ArrayList<modelMedia> arrayList = new ArrayList<>();
            imageAdapter = new adapterPicker(new ArrayList<>(), this);

            ArrayList<PickerItem> selecteds = new ArrayList<>();
            if (newReward[0]) {
                arrayList.addAll(fonctionUser.readImage(Objects.requireNonNull(context)));
                for (modelMedia item : arrayList) {
                    selecteds.add(new PickerItem(item, fonctionIdUtil.generate(enumLength.idShort)));
                }
            }
            arrayList.clear();
            arrayList = new ArrayList<>();

            if (newReward[1] && displayNoImageMedia) {
                arrayList.addAll(fonctionUser.readVideo(Objects.requireNonNull(context)));
                for (modelMedia item : arrayList) {
                    // la table des éléments choisis est indexée par l'identifiant : une vidéo en reçoit un
                    // comme une photo
                    selecteds.add(new PickerItem(item, fonctionIdUtil.generate(enumLength.idShort)));
                }
            }
            int parentWidth = Math.max(parent.getWidth(), 1);
            parentWidth =
                    parentWidth / (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 95, context.getResources().getDisplayMetrics());

            if (parentWidth == 0) {
                parentWidth = 3;
            }
            int finalParentWidth = parentWidth;
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                // sur le fil d'affichage, comme toute modification d'une vue. Plus de cache d'une vue par média ni
                // de cache de dessin : sur une galerie de milliers de photos, toutes les tuiles restaient en mémoire
                parent.setHasFixedSize(true);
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
        }
    }

    /**
     * Le nombre d'éléments actuellement choisis. {@code list} garde aussi les éléments décochés (avec
     * {@code selected = false}) : sa taille ne diminuait jamais, et après quelques cochages et
     * décochages la limite était atteinte sans qu'aucun élément ne soit choisi, avec un « déjà choisis »
     * faux dans le message.
     */
    private int selectedCount() {
        int count = 0;
        for (PickerItem entry : list.values()) {
            if (entry.isSelected()) count++;
        }
        return count;
    }

    /**
     * Ce que les règles du cercle disent d'un média touché : lues hors du fil d'affichage (le profil de
     * l'utilisateur peut devoir être attendu), appliquées ensuite sur lui.
     *
     * @param anonymous aucun utilisateur connu (inscription) : une seule photo, quelle que soit sa taille
     * @param allowed   le média peut être choisi
     * @param resize    une photo trop grande, admise parce qu'elle sera réduite
     */
    private record Verdict(boolean anonymous, boolean allowed, boolean resize, int number, int maxSize, double size,
                           String refusal) {
    }

    /** Un seul fil pour juger les touchers, dans l'ordre : deux touchers rapides ne se doublent plus. */
    private static final ExecutorService JUDGE = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8Picker");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * Une tuile est touchée. Les règles se lisent sur un fil à part ; la sélection, elle, ne change que sur le fil
     * d'affichage : {@code oldPosition}, {@code oldsPosition} et {@code list} n'y sont touchés que par lui. Chaque
     * toucher lançait jusqu'à cinq fils qui les modifiaient sans ordre : deux touchers rapides pouvaient cocher
     * deux photos dans un choix unique, ou lever une exception de modification concurrente.
     */
    @Override
    public void onMediaClicked(@NonNull modelMedia item, int position, @NonNull CardView cardView, @NonNull TextView size) {
        JUDGE.execute(() -> {
            final Verdict verdict;
            try {
                verdict = judge(item);
            } catch (RuntimeException e) {
                // un fil brut qui lève fait tomber l'application : le toucher est simplement ignoré
                Log.w("fonctionPickerSelect", "règles du cercle illisibles : " + e);
                return;
            }
            fonctionCallHandlerSecure.runOnUiThread(() -> apply(position, verdict));
        });
    }

    private Verdict judge(@NonNull modelMedia item) {
        final String current = fonctionUserPreferences.getIdUserCurrent();
        final boolean image = item.getMediaType() == enumRefMedia.simpleImage;
        if (current == null || current.isEmpty() || session.users().await(current) == null) {
            return new Verdict(true, image, false, 1, 0, item.getSize(), "");
        }
        final boolean compressImages = fonctionUserPreferences.getCompressImage();
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(session, current);
        final boolean video = item.getMediaType() == enumRefMedia.simpleVideo;
        // la taille d'une photo est en Mo (voir readImage), la durée d'une vidéo en minutes (voir readVideo) ; une
        // vidéo est aussi pesée, sur le fichier : deux limites, la taille et la durée (décision du 2026-11-13)
        final long size = item.getSize() != null ? item.getSize() : 0L;
        final long sizeMb = video ? fonctionCompilCircleRule.imageSizeMegabytes(fileLength(item.getPath())) : size;
        final long durationMin = video ? size : 0L;
        final long sizeLimitMb = rule.getSizeRule();
        final long durationLimitMin = rule.getMediaDurationRuleMinutes();
        final CameraMediaRules.Verdict verdict = CameraMediaRules.check(item.getMediaType(), sizeMb, durationMin,
                rule.infoCircleWs(R.integer.IMAGE, false), rule.infoCircleWs(R.integer.VIDEO, false),
                sizeLimitMb, durationLimitMin, compressImages);
        final boolean allowed = verdict == CameraMediaRules.Verdict.ACCEPTED;
        final boolean resize = image && sizeMb > sizeLimitMb && compressImages;
        final String refusal;
        if (verdict == CameraMediaRules.Verdict.NOT_ALLOWED) {
            refusal = context == null ? "" : context.getString(R.string.picker_camera_media_no_authorise);
        } else if (verdict == CameraMediaRules.Verdict.TOO_LARGE && context != null) {
            refusal = video
                    ? context.getString(R.string.media_video_too_large, durationLimitMin, sizeLimitMb, durationMin, sizeMb)
                    : context.getString(R.string.media_image_too_large, sizeLimitMb, sizeMb);
        } else {
            refusal = "";
        }
        return new Verdict(false, allowed, resize, rule.getNumberRule(), (int) (video ? durationLimitMin : sizeLimitMb),
                size, refusal);
    }

    /** La taille d'un fichier en octets, 0 s'il ne se lit pas (HiF refusera de toute façon ce qui dépasse). */
    private static long fileLength(String path) {
        if (path == null) return 0L;
        try {
            return new java.io.File(path).length();
        } catch (SecurityException unreadable) {
            return 0L;
        }
    }

    /** Applique le verdict à la sélection ; sur le fil d'affichage. */
    private void apply(int position, @NonNull Verdict verdict) {
        if (imageAdapter == null || context == null) return;
        Size = verdict.size();
        maxSize = verdict.maxSize();
        number = verdict.number();

        if (verdict.anonymous()) {
            // sans compte, une seule photo
            if (verdict.allowed()) chooseSingle(position);
            return;
        }
        if (!verdict.allowed()) {
            final String text = verdict.refusal() == null || verdict.refusal().isEmpty()
                    ? context.getString(R.string.picker_max_size_error, verdict.maxSize(), String.valueOf(verdict.size()))
                    : verdict.refusal();
            fonctionSnackBarService.make(context, text, Snackbar.LENGTH_LONG).show();
            return;
        }
        if (!IsMultipleSelect) {
            if (verdict.resize() && oldPosition != position) showResizeNotice();
            chooseSingle(position);
            return;
        }
        final String key = String.valueOf(position);
        if (oldsPosition.contains(key)) {
            oldsPosition.remove(key);
            select(position, false, true);
        } else if (verdict.number() > selectedCount()) {
            if (verdict.resize()) showResizeNotice();
            oldsPosition.add(key);
            select(position, true, true);
        } else {
            fonctionSnackBarService.make(context, context.getString(R.string.picker_max_number_error, verdict.number(),
                    selectedCount()), Snackbar.LENGTH_LONG).show();
        }
    }

    /** Choix unique : la tuile touchée se coche, ou se décoche si c'était elle ; l'ancienne se décoche. */
    private void chooseSingle(int position) {
        if (oldPosition == position) {
            select(position, false, true);
            oldPosition = -1;
            return;
        }
        if (oldPosition != -1) select(oldPosition, false, false);
        select(position, true, true);
        oldPosition = position;
    }

    private void select(int position, boolean value, boolean announce) {
        final PickerItem selected = imageAdapter.getItem(position);
        if (selected == null) return;
        selected.setSelected(value);
        list.remove(selected.getIdItem());
        list.put(selected.getIdItem(), selected);
        if (announce && result != null) result.PickerResult(list, null);
        imageAdapter.notifyItemChanged(position);
    }

    private void showResizeNotice() {
        if (parent == null) return;
        Snackbar.make(parent, context.getResources().getText(R.string.picker_camera_resize_image), Snackbar.LENGTH_SHORT)
                .setTextColor(context.getResources().getColor(R.color.color_Blue_Light, context.getTheme())).show();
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
        void PickerResult(ConcurrentHashMap<String, PickerItem> list, Boolean remove);
    }
}
