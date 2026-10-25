package com.project_t48.t8.fragment;

import static com.project_t48.t8.R.color.color_Green;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Html;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.fonction.fonctionUserPreferences;

/**
 * The type Fragment screen first connection.
 */
public class fragmentScreenFirstConnection extends AppCompatActivity {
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
    private ViewPager vpPager;
    /**
     * The Dot.
     */
    private TextView[] dot;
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
        // le thème se pose avant la création de l'écran : après, il n'est plus appliqué
        setTheme(fonctionUserPreferences.getThemes());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.splash_screen_first_load);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        vpPager = findViewById(R.id.pager_introduction);
        dotContainer = findViewById(R.id.dotContainer);
        adapterViewPager = new MyPagerAdapter(getSupportFragmentManager());
        vpPager.setAdapter(adapterViewPager);
        vpPager.setPageTransformer(true, new HingeTransformation());
        // après une rotation la page restaurée n'est pas la première
        createDot(vpPager.getCurrentItem());
        Button skip = findViewById(R.id.Skip);
        skip.setText("SKIP");
        skip.setOnClickListener(v -> {
            fonctionUserPreferences.FirstEnregistrement(true);
            Intent intent = new Intent(getBaseContext(), activityFirst.class);
            startActivity(intent);
            finish();
        });
        Next = findViewById(R.id.Next);
        Next.setText("NEXT");
        Next.setOnClickListener(v -> {
            if (vpPager.getCurrentItem() + 1 < adapterViewPager.getCount()) {
                vpPager.setCurrentItem(getItem(), true);
                if (vpPager.getCurrentItem() + 1 == adapterViewPager.getCount()) {
                    Next.setText("Finish");
                }
            } else if (vpPager.getCurrentItem() + 1 == adapterViewPager.getCount()) {
                fonctionUserPreferences.FirstEnregistrement(true);
                Intent intent = new Intent(getBaseContext(), activityFirst.class);
                startActivity(intent);
                finish();
            }
        });

        vpPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int i, float v, int i1) {

            }

            @Override
            public void onPageSelected(int i) {
                createDot(i);
                if (vpPager.getCurrentItem() + 1 < adapterViewPager.getCount()) {
                    Next.setText("NEXT");
                } else if (vpPager.getCurrentItem() + 1 == adapterViewPager.getCount()) {
                    Next.setText("Finish");
                }
            }

            @Override
            public void onPageScrollStateChanged(int i) {

            }
        });
    }

    /**
     * Create dot.
     *
     * @param position the position
     */
    private void createDot(int position) {
        dot = new TextView[adapterViewPager.getCount()];
        dotContainer.removeAllViews();
        for (int i = 0; i < adapterViewPager.getCount(); i++) {
            dot[i] = new TextView(this);
            dot[i].setText(Html.fromHtml("&#8226;"));
            dot[i].setTextSize(45);
            dot[i].setBackgroundColor(Color.TRANSPARENT);
            dotContainer.addView(dot[i]);
        }
        if (dot.length > 0) {
            dot[position].setTextColor(ContextCompat.getColor(this, R.color.color_Red_Light));
        }
    }

    /**
     * Gets item.
     *
     * @return the item
     */
    private int getItem() {
        return vpPager.getCurrentItem() + 1;
    }

    /**
     * The type My pager adapter.
     */
    public static class MyPagerAdapter extends FragmentPagerAdapter {

        /**
         * Instantiates a new My pager adapter.
         *
         * @param fm the fm
         */
        public MyPagerAdapter(@NonNull FragmentManager fm) {
            super(fm);
        }

        /**
         * Gets item.
         *
         * @param position the position
         * @return the item
         */
        @NonNull
        @Override
        public Fragment getItem(int position) {

            switch (position) {
                case 0:
                    return fragmentFirstSplashScreen.CustomInstance(R.string.FirstSplashScreen_Welcome, R.string.FirstSplashScreen_Intro, R.drawable.check, color_Green);
                case 1:
                    return fragmentFirstSplashScreen.CustomInstance(R.string.FirstSplashScreen_Honnor, R.string.FirstSplashScreen_H_Intro, R.drawable.verified, R.color.color_Blue_Dark);
                case 2:
                    return fragmentFirstSplashScreen.CustomInstance(R.string.FirstSplashScreen_Compte, R.string.FirstSplashScreen_C_Intro, R.drawable.account_box, R.color.color_Pink_Dark);
                case 3:
                    return fragmentFirstSplashScreen.CustomInstance(R.string.FirstSplashScreen_NewFonction, R.string.FirstSplashScreen_NF_Intro, R.drawable.bug_t8_black_192x192, R.color.color_Cyan_Dark);
                case 4:
                    return fragmentFirstSplashScreen.CustomInstance(R.string.FirstSplashScreen_Equipe, R.string.FirstSplashScreen_E_Intro, R.drawable.search_t8_216x216, R.color.color_Deep_Purple_Light);
                default:
                    return null;
            }
        }

        /**
         * Gets count.
         *
         * @return the count
         */
        @Override
        public int getCount() {
            return 5;
        }
    }

    /**
     * The type Hinge transformation.
     */
    public static class HingeTransformation implements ViewPager.PageTransformer {
        /**
         * Transform page.
         *
         * @param page     the page
         * @param position the position
         */
        @Override
        public void transformPage(@NonNull View page, float position) {

            page.setTranslationX(-position * page.getWidth());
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
                page.setAlpha(1);

            } else {    // (1,+Infinity]
                // This page is way off-screen to the right.
                page.setAlpha(0);

            }

        }
    }

}
