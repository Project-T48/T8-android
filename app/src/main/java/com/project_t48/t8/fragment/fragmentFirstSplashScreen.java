package com.project_t48.t8.fragment;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.Motion;

/**
 * The type Fragment first splash screen.
 */
public class fragmentFirstSplashScreen extends Fragment {
    /**
     * The Image.
     */
    private int image, /**
     * The Title.
     */
    title, /**
     * The Subtitle.
     */
    Subtitle;
    /**
     * The Layout.
     */
    private ConstraintLayout layout;
    /**
     * The View.
     */
    private View view;
    /**
     * The Animation.
     */
    private Animation animation;

    /**
     * A page of the introduction. Its colour is no longer its own: every page is a glass card in the ambiance (HiF
     * INTERFACE-V2-PARTIES.md, part 2).
     *
     * @param title    the title
     * @param SubTitle the text
     * @param resImage the picture, a vector icon drawn in the ambiance
     * @return the page
     */
    @NonNull
    public static fragmentFirstSplashScreen CustomInstance(int title, int SubTitle, int resImage) {
        fragmentFirstSplashScreen fragment = new fragmentFirstSplashScreen();
        Bundle args = new Bundle(3);
        args.putInt("title", title);
        args.putInt("subTitle", SubTitle);
        args.putInt("image", resImage);
        fragment.setArguments(args);
        return fragment;
    }

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        title = getArguments().getInt("title");
        Subtitle = getArguments().getInt("subTitle");
        image = getArguments().getInt("image");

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
        view = inflater.inflate(R.layout.fragment_splash_screen, container, false);
        layout = view.findViewById(R.id.Layout_FirstSplashScreen);
        animation = Motion.load(getContext(), R.anim.vibration_text);
        return view;
    }

    /**
     * The text, the image and the glass are set when the view is created, and not on resume: ViewPager2 only resumes
     * the current page, the neighbouring page coming in while scrolling stayed empty.
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // a glass card over the page of the web; its picture takes the ambiance
        final Look look = Look.of(view.getContext());
        layout.setBackground(look.card(false));
        layout.setClipToOutline(true);
        TextView Title = view.findViewById(R.id.Title);
        Title.setText(title);

        TextView SubTitle = view.findViewById(R.id.SubTitle);
        SubTitle.setText(Subtitle);

        ImageView imageView = view.findViewById(R.id.image);
        imageView.setImageResource(image);
        ImageViewCompat.setImageTintList(imageView, ColorStateList.valueOf(look.ambiance().accent()));
    }

    /**
     * The image vibrates when the page becomes the current page.
     */
    @Override
    public void onResume() {
        super.onResume();
        ImageView imageView = view.findViewById(R.id.image);
        imageView.startAnimation(animation);
    }
}
