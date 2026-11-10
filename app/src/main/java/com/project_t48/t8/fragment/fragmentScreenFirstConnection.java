package com.project_t48.t8.fragment;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.util.List;

/**
 * The type Fragment screen first connection.
 */
public class fragmentScreenFirstConnection extends activityBase {
    /**
     * The Next.
     */
    private Button Next;
    /**
     * The Dot container.
     */
    private LinearLayout dotContainer;
    /**
     * The Vp pager.
     */
    private ViewPager2 vpPager;
    /**
     * The Dot.
     */
    private TextView[] dot;
    /**
     * La puce d'une pastille.
     */
    private static final String DOT = "•";
    /**
     * La couleur d'une pastille dont la page n'est pas affichée.
     */
    private ColorStateList dotInactive;
    /**
     * The Adapter view pager.
     */
    private MyPagerAdapter adapterViewPager;

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.splash_screen_first_load);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        vpPager = findViewById(R.id.pager_introduction);
        dotContainer = findViewById(R.id.dotContainer);
        adapterViewPager = new MyPagerAdapter(this);
        vpPager.setAdapter(adapterViewPager);
        vpPager.setPageTransformer(new HingeTransformation());
        createDot();
        Button skip = findViewById(R.id.Skip);
        skip.setText(R.string.intro_skip);
        skip.setOnClickListener(v -> leaveIntroduction());
        Next = findViewById(R.id.Next);
        Next.setOnClickListener(v -> {
            final int current = vpPager.getCurrentItem();
            if (current + 1 < adapterViewPager.getItemCount()) {
                // les pastilles et le libellé du bouton suivent par le rappel de changement de page
                vpPager.setCurrentItem(current + 1, true);
            } else {
                leaveIntroduction();
            }
        });

        vpPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                showPage(position);
            }
        });
        showPage(vpPager.getCurrentItem());
    }

    /**
     * Après une rotation, ViewPager2 rétablit la page courante en restaurant l'état de la vue : les
     * pastilles et le bouton la suivent. Le rappel de changement de page s'en charge déjà ; cette
     * reprise ne dépend pas du moment où ViewPager2 le déclenche.
     */
    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        showPage(vpPager.getCurrentItem());
    }

    /**
     * Met les pastilles et le libellé du bouton « suivant » à l'état de la page affichée.
     */
    private void showPage(int position) {
        colorDots(position);
        Next.setText(position + 1 < adapterViewPager.getItemCount() ? R.string.intro_next : R.string.intro_finish);
    }

    /**
     * Passer ou terminer l'introduction mène au même endroit, et elle ne se montre plus ensuite.
     */
    private void leaveIntroduction() {
        fonctionUserPreferences.FirstEnregistrement(true);
        Intent intent = new Intent(getBaseContext(), activityFirst.class);
        startActivity(intent);
        finish();
    }

    /**
     * Create dot.
     *
     * @param position the position
     */
    private void createDot() {
        dot = new TextView[adapterViewPager.getItemCount()];
        dotContainer.removeAllViews();
        for (int i = 0; i < dot.length; i++) {
            dot[i] = new TextView(this);
            dot[i].setText(DOT);
            dot[i].setTextSize(45);
            dot[i].setBackgroundColor(Color.TRANSPARENT);
            dotContainer.addView(dot[i]);
        }
        // la couleur qu'une pastille prend par défaut, pour la lui rendre quand sa page n'est plus la courante
        if (dot.length > 0) dotInactive = dot[0].getTextColors();
    }

    /**
     * Colore la pastille de la page affichée ; les autres reprennent leur couleur par défaut.
     * Les pastilles ne sont plus recréées à chaque page.
     *
     * @param position the position
     */
    private void colorDots(int position) {
        for (int i = 0; i < dot.length; i++) {
            if (i == position) {
                dot[i].setTextColor(ContextCompat.getColor(this, R.color.color_Red_Light));
            } else {
                dot[i].setTextColor(dotInactive);
            }
        }
    }

    /**
     * Une page de l'introduction : son titre, son texte, son image et la couleur de son fond.
     */
    private record IntroPage(int title, int subtitle, int image, int background) {
    }

    /**
     * Les pages de l'introduction, dans l'ordre.
     */
    private static final List<IntroPage> PAGES = List.of(
            new IntroPage(R.string.first_splash_screen_welcome, R.string.first_splash_screen_intro, R.drawable.check, R.color.color_Green),
            new IntroPage(R.string.first_splash_screen_honnor, R.string.first_splash_screen_h_intro, R.drawable.verified, R.color.color_Blue_Dark),
            new IntroPage(R.string.first_splash_screen_compte, R.string.first_splash_screen_c_intro, R.drawable.account_box, R.color.color_Pink_Dark),
            new IntroPage(R.string.first_splash_screen_new_fonction, R.string.first_splash_screen_nf_intro, R.drawable.bug_t8_black_192x192, R.color.color_Cyan_Dark),
            new IntroPage(R.string.first_splash_screen_equipe, R.string.first_splash_screen_e_intro, R.drawable.search_t8_216x216, R.color.color_Deep_Purple_Light));

    /**
     * Les pages de l'introduction pour ViewPager2. Un {@link FragmentStateAdapter} : l'ancien
     * {@code FragmentPagerAdapter} est déprécié, et sa méthode {@code getItem} rendait {@code null}
     * pour une position inconnue.
     */
    public static class MyPagerAdapter extends FragmentStateAdapter {

        public MyPagerAdapter(@NonNull FragmentActivity activity) {
            super(activity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            final IntroPage page = PAGES.get(position);
            return fragmentFirstSplashScreen.CustomInstance(page.title(), page.subtitle(), page.image(), page.background());
        }

        @Override
        public int getItemCount() {
            return PAGES.size();
        }
    }

    /**
     * La page qui sort pivote autour de son coin haut gauche en s'effaçant, celle qui entre se tient
     * déjà en place derrière elle et apparaît à mesure.
     */
    public static class HingeTransformation implements ViewPager2.PageTransformer {
        /**
         * Transform page.
         *
         * @param page     the page
         * @param position the position
         */
        @Override
        public void transformPage(@NonNull View page, float position) {

            page.setTranslationX(-position * page.getWidth());
            // ViewPager2 dessine les pages dans l'ordre de leur position : sans cela la page qui entre
            // recouvrirait celle qui pivote. ViewPager gérait cet ordre avec « setPageTransformer(true, ...) ».
            // La profondeur est d'un pixel au plus : elle ne projette pas d'ombre visible.
            page.setTranslationZ(-position);
            page.setPivotX(0);
            page.setPivotY(0);

            if (position < -1) {    // [-Infinity,-1)
                // This page is way off-screen to the left.
                page.setAlpha(0);

            } else if (position <= 0) {    // [-1,0]
                page.setRotation(90 * Math.abs(position));
                page.setAlpha(1 - Math.abs(position));

            } else if (position <= 1) {    // (0,1]
                page.setRotation(0);
                // La page suivante attend exactement derrière la page affichée, dont le fond est en verre (80 %) :
                // opaque, elle se voyait au travers dès qu'elle avait été créée, après un retour arrière. Elle ne
                // paraît donc qu'à mesure qu'elle entre : invisible au repos, pleine une fois en place.
                page.setAlpha(1 - position);

            } else {    // (1,+Infinity]
                // This page is way off-screen to the right.
                page.setAlpha(0);

            }

        }
    }

}
