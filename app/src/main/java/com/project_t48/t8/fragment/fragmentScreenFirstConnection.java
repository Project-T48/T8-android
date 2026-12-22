package com.project_t48.t8.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.shell.SystemBars;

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
     * The bullet of a dot.
     */
    private static final String DOT = "•";
    /**
     * The look of the screen: the dot of the page shown takes its ambiance, the others its secondary text.
     */
    private Look look;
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
        // the page of the web, its bubbles drifting (an entry screen); the bar of the buttons on glass
        Backdrop.install(this,this.getWindow().getDecorView(), false);
        final View root = findViewById(R.id.relativeLayout2);
        SystemBars.padContent(root, root);
        look = Look.of(this);
        findViewById(R.id.layout).setBackground(look.notice());
        vpPager = findViewById(R.id.pager_introduction);
        dotContainer = findViewById(R.id.dotContainer);
        adapterViewPager = new MyPagerAdapter(this);
        vpPager.setAdapter(adapterViewPager);
        vpPager.setPageTransformer(new HingeTransformation());
        createDot();
        Button skip = findViewById(R.id.Skip);
        ActionButton.dress(skip, WaveWindow.Kind.NEUTRAL);
        skip.setText(R.string.intro_skip);
        skip.setOnClickListener(v -> leaveIntroduction());
        Next = findViewById(R.id.Next);
        ActionButton.dress(Next, WaveWindow.Kind.MAIN);
        Next.setOnClickListener(v -> {
            final int current = vpPager.getCurrentItem();
            if (current + 1 < adapterViewPager.getItemCount()) {
                // the dots and the button's label follow through the page change callback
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

    /** The introduction lays its page under the bars and keeps its views clear of them. */
    @Override
    protected boolean drawsBehindSystemBars() {
        return true;
    }

    /**
     * After a rotation, ViewPager2 restores the current page by restoring the view's state: the dots and the button
     * follow it. The page change callback already takes care of it; this does not depend on the moment when
     * ViewPager2 triggers it.
     */
    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        showPage(vpPager.getCurrentItem());
    }

    /**
     * Brings the dots and the label of the « next » button to the state of the displayed page.
     */
    private void showPage(int position) {
        colorDots(position);
        Next.setText(position + 1 < adapterViewPager.getItemCount() ? R.string.intro_next : R.string.intro_finish);
    }

    /**
     * Skipping or finishing the introduction leads to the same place, and it no longer shows afterwards.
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
            dot[i].setTextSize(36);
            dot[i].setIncludeFontPadding(false);
            dotContainer.addView(dot[i]);
        }
    }

    /**
     * Colours the dot of the displayed page in the ambiance; the others take the secondary text colour. The dots are
     * no longer recreated at each page.
     *
     * @param position the position
     */
    private void colorDots(int position) {
        for (int i = 0; i < dot.length; i++) {
            dot[i].setTextColor(i == position ? look.ambiance().accent() : look.color(R.color.v2_text_secondary));
        }
    }

    /**
     * A page of the introduction: its title, its text and its image. It no longer has a colour of its own: each page
     * is a glass card in the ambiance (HiF INTERFACE-V2-PARTIES.md, part 2); the images are icons drawn in the
     * ambiance.
     */
    private record IntroPage(int title, int subtitle, int image) {
    }

    /**
     * The pages of the introduction, in order.
     */
    private static final List<IntroPage> PAGES = List.of(
            new IntroPage(R.string.first_splash_screen_welcome, R.string.first_splash_screen_intro, R.drawable.check),
            new IntroPage(R.string.first_splash_screen_honnor, R.string.first_splash_screen_h_intro, R.drawable.verified),
            new IntroPage(R.string.first_splash_screen_compte, R.string.first_splash_screen_c_intro, R.drawable.account_box),
            new IntroPage(R.string.first_splash_screen_new_fonction, R.string.first_splash_screen_nf_intro, R.drawable.bug_report),
            new IntroPage(R.string.first_splash_screen_equipe, R.string.first_splash_screen_e_intro, R.drawable.build));

    /**
     * The pages of the introduction for ViewPager2. A {@link FragmentStateAdapter}: the old {@code
     * FragmentPagerAdapter} is deprecated, and its {@code getItem} method returned {@code null} for an unknown
     * position.
     */
    public static class MyPagerAdapter extends FragmentStateAdapter {

        public MyPagerAdapter(@NonNull FragmentActivity activity) {
            super(activity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            final IntroPage page = PAGES.get(position);
            return fragmentFirstSplashScreen.CustomInstance(page.title(), page.subtitle(), page.image());
        }

        @Override
        public int getItemCount() {
            return PAGES.size();
        }
    }

    /**
     * The page going out pivots around its top left corner while fading, the one coming in already stands in place
     * behind it and appears gradually.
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
            // ViewPager2 draws the pages in the order of their position: without this the page coming in would cover
            // the one pivoting. ViewPager handled this order with « setPageTransformer(true, ...) ». The depth is one
            // pixel at most: it casts no visible shadow.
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
                // The next page waits exactly behind the displayed page, whose background is glass: opaque, it showed
                // through as soon as it had been created, after going back. It therefore only appears as it comes in:
                // invisible at rest, full once in place.
                page.setAlpha(1 - position);

            } else {    // (1,+Infinity]
                // This page is way off-screen to the right.
                page.setAlpha(0);

            }

        }
    }

}
