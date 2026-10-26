package com.project_t48.t8.fragment;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;

/**
 * The type Fragment first splash screen.
 */
public class fragmentFirstSplashScreen extends Fragment {
    /**
     * The Image.
     */
    private int image, /**
     * The Color backround.
     */
    ColorBackround, /**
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
     * Custom instance fragment first splash screen.
     *
     * @param title          the title
     * @param SubTitle       the sub title
     * @param resImage       the res image
     * @param ColorBackround the color backround
     * @return the fragment first splash screen
     */
    @NonNull
    public static fragmentFirstSplashScreen CustomInstance(int title, int SubTitle, int resImage, int ColorBackround) {
        fragmentFirstSplashScreen fragment = new fragmentFirstSplashScreen();
        Bundle args = new Bundle(4);
        args.putInt("title", title);
        args.putInt("subTitle", SubTitle);
        args.putInt("image", resImage);
        args.putInt("backround", ColorBackround);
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
        ColorBackround = getArguments().getInt("backround");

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
        animation = AnimationUtils.loadAnimation(getContext(), R.anim.vibration_text);
        return view;
    }

    /**
     * Le texte, l'image et la couleur se posent à la création de la vue, et non à la reprise : ViewPager2
     * ne reprend que la page courante, la page voisine qui entre pendant le défilement restait vide.
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // la couleur du fond est celle de la page d'introduction (une donnée, la même en clair et en sombre)
        layout.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(view.getContext(), ColorBackround)));
        TextView Title = view.findViewById(R.id.Title);
        Title.setText(title);

        TextView SubTitle = view.findViewById(R.id.SubTitle);
        SubTitle.setText(Subtitle);

        ImageView imageView = view.findViewById(R.id.image);
        imageView.setImageResource(image);
    }

    /**
     * L'image vibre quand la page devient la page courante.
     */
    @Override
    public void onResume() {
        super.onResume();
        ImageView imageView = view.findViewById(R.id.image);
        imageView.startAnimation(animation);
    }
}
