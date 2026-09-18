package com.project_t48.t8.bubble;

import static com.project_t48.t8.fonction.fonctionProtectedUser.convertDpToPixel;
import static com.project_t48.t8.webSocket.webSocketHiF.interfaceMessageGroup;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Build;
import android.graphics.Point;
import android.graphics.drawable.BitmapDrawable;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.adapterNotificationWs;
import com.project_t48.t8.adapter.adapterViewPagerGroupMessage;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.fragment_include_view_recyclerView_service;
import com.project_t48.t8.interfaces.interfaceCircleAnimFinish;
import com.project_t48.t8.service.serviceGroup;

public class bubbleMainChat {

    private final Point szWindow = new Point();
    private final View bubbleRoot;
    @NonNull
    private final WindowManager.LayoutParams params;
    private final ImageView minimalView;

    private final ImageView notificationView;
    private final RecyclerView recyclerview;
    private final ConstraintLayout includeNotification, layout_notification;
    private final TextView nbNotification;
    private final WindowManager mWindowManager;
    private final bubbleRemoveChat removeChat;
    private final Context context;
    @NonNull
    private final fragment_include_view_recyclerView_service view_service;
    @NonNull
    private final com.project_t48.t8.adapter.adapterViewPagerGroupMessage adapterViewPagerGroupMessage;
    @NonNull
    private final adapterNotificationWs notificationWs;
    private final View widget;
    public boolean clearAndBlock = true;
    private int x_init_cord = 0, y_init_cord = 0, x_init_margin = 0, y_init_margin = 0, remove_img_width = 0, remove_img_height = 0;
    private boolean vibrateRight = false;
    private String messageVibrate = "";
    public bubbleMainChat(@NonNull Context context,
                          @NonNull LayoutInflater inflater,
                          WindowManager manager,
                          bubbleRemoveChat removeChat,
                          com.project_t48.t8.adapter.adapterViewPagerGroupMessage.clickListenerServiceMessageGroup serviceMessageGroup) {
        this.mWindowManager = manager;
        this.context = context;
        bubbleRoot = inflater.inflate(R.layout.custom_widget, null);
        this.removeChat = removeChat;

        notificationWs = new adapterNotificationWs(context);

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        // LEFT et non START : x et y sont ici des coordonnées absolues, calculées à partir des
        // déplacements du doigt. START ferait basculer l'origine à droite en locale RTL, et la
        // bulle partirait du mauvais côté à chaque geste.
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = 0;
        params.y = 100;
        mWindowManager.addView(bubbleRoot, params);
        minimalView = bubbleRoot.findViewById(R.id.image_view);
        widget = bubbleRoot.findViewById(R.id.widget);
        widget.setBackgroundColor(context.getColor(android.R.color.transparent));
        widget.setVisibility(View.GONE);
        minimalView.setVisibility(View.GONE);

        layout_notification = bubbleRoot.findViewById(R.id.layout_notification);
        fonctionUserPreferences.ApplyThemeForView(layout_notification, 1);

        includeNotification = bubbleRoot.findViewById(R.id.LinearViewNotification);
        fonctionUserPreferences.ApplyThemeForView(includeNotification, android.R.color.transparent);
        includeNotification.setVisibility(View.GONE);

        notificationView = bubbleRoot.findViewById(R.id.imageNotification);
        fonctionUserPreferences.ApplyThemeForView(notificationView, -1);
        notificationView.setVisibility(View.GONE);

        nbNotification = bubbleRoot.findViewById(R.id.nbNotification);
        fonctionUserPreferences.ApplyThemeForView(notificationView, -1);
        nbNotification.setVisibility(View.GONE);

        notificationView.setOnClickListener(view -> setVisibilityNotificationView(includeNotification.getVisibility() != View.VISIBLE));
        ImageView notificationTriangle = bubbleRoot.findViewById(R.id.triangle_info_T);
        fonctionUserPreferences.ApplyThemeForView(notificationTriangle, -1);

        RecyclerView recyclerViewNotificationList = bubbleRoot.findViewById(R.id.ListViewNotification);
        recyclerViewNotificationList.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));

        recyclerViewNotificationList.setAdapter(notificationWs);
        fonctionUserPreferences.ApplyThemeForView(recyclerViewNotificationList, -1);

        new fonctionRounted(((BitmapDrawable) context.getResources().getDrawable(R.drawable.t8, null)).getBitmap(),
                R.color.color_Light_Green, context, minimalView);

        recyclerview = bubbleRoot.findViewById(R.id.tabService);

        view_service = new fragment_include_view_recyclerView_service(context, minimalView, bubbleRoot.findViewById(R.id.include_activity_message));

        recyclerview.setVisibility(View.GONE);
        fonctionUserPreferences.ApplyThemeForView(recyclerview, -1);
        fonctionUserPreferences.ApplyThemeForView(bubbleRoot.findViewById(R.id.layoutIncludeMedia), -1);
        adapterViewPagerGroupMessage = new adapterViewPagerGroupMessage(context,
                serviceMessageGroup,
                minimalView);

        recyclerview.setAdapter(adapterViewPagerGroupMessage);
        LinearLayoutManager linearLayoutManager = new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false);
        recyclerview.setLayoutManager(linearLayoutManager);
        refreshWindowSize();
        implementTouchListenerToFloatingWidgetView();
        reduceLayout();
    }

    public adapterNotificationWs getNotificationWs() {
        return notificationWs;
    }

    public TextView getNbNotification() {
        return nbNotification;
    }

    public ImageView getMinimalView() {
        return minimalView;
    }

    public View getWidget() {
        return widget;
    }

    public void setVisibilityNotificationView(boolean visibilityNotification) {
        if (includeNotification != null && recyclerview != null && notificationView != null) {
            notificationView.setVisibility(View.VISIBLE);
            nbNotification.setVisibility(View.VISIBLE);
            if (visibilityNotification) {
                ExpanseView();
                new fonctionModificationInterface(T8Context.getAppContext(), null).playCircleAnimation(includeNotification, includeNotification.getBackground(), R.color.color_Red_Light, false, true, new interfaceCircleAnimFinish() {
                    @Override
                    public void animateFinish() {
                        fonctionCallHandlerSecure.runOnUiThread(() -> {
                            fonctionUserPreferences.ApplyThemeForView(nbNotification, -1);
                            nbNotification.setText("0");
                        });

                    }
                });
            } else {
                includeNotification.setVisibility(View.GONE);

            }
        }
    }

    public com.project_t48.t8.adapter.adapterViewPagerGroupMessage getAdapterViewPagerGroupMessage() {
        return adapterViewPagerGroupMessage;
    }

    public fragment_include_view_recyclerView_service getView_service() {
        return view_service;
    }

    private void ExpanseView() {
        if (recyclerview != null) {
            if (!recyclerview.isShown() && !clearAndBlock) {
                WindowManager.LayoutParams layoutParams =
                        (WindowManager.LayoutParams) bubbleRoot.getLayoutParams();
                layoutParams.x = 0;
                layoutParams.y = 0;

                layoutParams = new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                        PixelFormat.TRANSLUCENT);
                recyclerview.setVisibility(View.VISIBLE);
                minimalView.getLayoutParams().height = (int) convertDpToPixel(50, context);
                minimalView.getLayoutParams().width = (int) convertDpToPixel(50, context);

                minimalView.requestLayout();
                mWindowManager.updateViewLayout(bubbleRoot, layoutParams);
            }
        }
    }

    /**
     * Retire la bulle de l'écran.
     *
     * <p>{@code removeView} lève une {@code IllegalArgumentException} sur une vue déjà retirée :
     * le service pouvant s'arrêter deux fois, la vérification n'est pas de trop.
     */
    public void remove() {
        if (bubbleRoot.isAttachedToWindow()) mWindowManager.removeView(bubbleRoot);
    }

    /**
     * Relève les dimensions de l'écran.
     *
     * <p>Elles n'étaient mesurées qu'à la construction, et par {@code getDefaultDisplay()},
     * déprécié depuis Android 11 : après une rotation, la zone de suppression et les limites de
     * déplacement restaient calculées pour l'orientation précédente.
     */
    private void refreshWindowSize() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            final Rect bounds = mWindowManager.getCurrentWindowMetrics().getBounds();
            szWindow.set(bounds.width(), bounds.height());
        } else {
            mWindowManager.getDefaultDisplay().getSize(szWindow);
        }
    }

    public void reduceLayout() {

        if (minimalView != null &&
                recyclerview != null &&
                mWindowManager != null
        ) {
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                minimalView.getLayoutParams().height = (int) convertDpToPixel(65, context);
                minimalView.getLayoutParams().width = (int) convertDpToPixel(65, context);
                minimalView.requestLayout();
                recyclerview.setVisibility(View.GONE);
                setVisibilityNotificationView(false);
                mWindowManager.updateViewLayout(bubbleRoot, params);
            });
        }

    }

    private void longClick() {

        WindowManager.LayoutParams param_remove = (WindowManager.LayoutParams) removeChat.getRemoveRoot().getLayoutParams();
        int x_cord_remove = (szWindow.x - removeChat.getRemoveRoot().getWidth()) / 2;
        int y_cord_remove = szWindow.y - (removeChat.getRemoveRoot().getHeight() + getStatusBarHeight());

        param_remove.x = x_cord_remove;
        param_remove.y = y_cord_remove;

        mWindowManager.updateViewLayout(removeChat.getRemoveRoot(), param_remove);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void implementTouchListenerToFloatingWidgetView() {
        minimalView.setOnTouchListener(new View.OnTouchListener() {

            // Handler() sans Looper est déprécié depuis Android 11, et ambigu : il prend celui du
            // thread courant, qui n'est pas garanti d'en avoir un
            final Handler handler_longClick = new Handler(Looper.getMainLooper());
            long time_start = 0, time_end = 0;
            boolean isLongclick = false, inBounded = false;
            final Runnable runnable_longClick = new Runnable() {
                @Override
                public void run() {

                    isLongclick = true;
                    removeChat.getRemoveRoot().setVisibility(View.VISIBLE);
                    longClick();
                }
            };

            @Override
            public boolean onTouch(View v, @NonNull MotionEvent event) {
                WindowManager.LayoutParams layoutParams = (WindowManager.LayoutParams) bubbleRoot.getLayoutParams();

                int x_cord = (int) event.getRawX();
                int y_cord = (int) event.getRawY();
                int x_cord_Destination, y_cord_Destination;

                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN -> {
                        // l'écran a pu tourner depuis le geste précédent
                        refreshWindowSize();
                        time_start = System.currentTimeMillis();
                        handler_longClick.postDelayed(runnable_longClick, 600);
                        remove_img_width = removeChat.getRemoveImg().getLayoutParams().width;
                        remove_img_height = removeChat.getRemoveImg().getLayoutParams().height;
                        x_init_cord = x_cord;
                        y_init_cord = y_cord;
                        x_init_margin = layoutParams.x;
                        y_init_margin = layoutParams.y;
                    }
                    case MotionEvent.ACTION_MOVE -> {
                        int x_diff_move = x_cord - x_init_cord;
                        int y_diff_move = y_cord - y_init_cord;
                        x_cord_Destination = x_init_margin + x_diff_move;
                        y_cord_Destination = y_init_margin + y_diff_move;
                        if (isLongclick) {
                            int x_bound_left = szWindow.x / 2 - (int) (remove_img_width * 1.5);
                            int x_bound_right = szWindow.x / 2 + (int) (remove_img_width * 1.5);
                            int y_bound_top = szWindow.y - (int) (remove_img_height * 1.5);

                            if ((x_cord >= x_bound_left && x_cord <= x_bound_right) && y_cord >= y_bound_top) {
                                inBounded = true;

                                // largeur et hauteur étaient interverties : l'abscisse se calcule
                                // sur la largeur, l'ordonnée sur la hauteur
                                int x_cord_remove = (int) ((szWindow.x - (remove_img_width * 1.5)) / 2);
                                int y_cord_remove = (int) (szWindow.y - ((remove_img_height * 1.5) + getStatusBarHeight()));

                                if (removeChat.getRemoveImg().getLayoutParams().height == remove_img_height) {
                                    removeChat.getRemoveImg().getLayoutParams().height = (int) (remove_img_height * 1.5);
                                    removeChat.getRemoveImg().getLayoutParams().width = (int) (remove_img_width * 1.5);

                                    WindowManager.LayoutParams param_remove = (WindowManager.LayoutParams) removeChat.getRemoveRoot().getLayoutParams();
                                    param_remove.x = x_cord_remove;
                                    param_remove.y = y_cord_remove;

                                    mWindowManager.updateViewLayout(removeChat.getRemoveRoot(), param_remove);
                                }

                                layoutParams.x = x_cord_remove + (Math.abs(removeChat.getRemoveRoot().getWidth() - minimalView.getWidth())) / 2;
                                layoutParams.y = y_cord_remove + (Math.abs(removeChat.getRemoveRoot().getHeight() - minimalView.getHeight())) / 2;

                                mWindowManager.updateViewLayout(bubbleRoot, layoutParams);
                                break;
                            } else {
                                inBounded = false;
                                removeChat.getRemoveImg().getLayoutParams().height = remove_img_height;
                                removeChat.getRemoveImg().getLayoutParams().width = remove_img_width;

                                WindowManager.LayoutParams param_remove = (WindowManager.LayoutParams) removeChat.getRemoveRoot().getLayoutParams();
                                int x_cord_remove = (szWindow.x - removeChat.getRemoveRoot().getWidth()) / 2;
                                int y_cord_remove = szWindow.y - (removeChat.getRemoveRoot().getHeight() + getStatusBarHeight());

                                param_remove.x = x_cord_remove;
                                param_remove.y = y_cord_remove;

                                mWindowManager.updateViewLayout(removeChat.getRemoveRoot(), param_remove);
                            }
                            layout_notification.setVisibility(View.GONE);
                        }
                        layoutParams.x = x_cord_Destination;
                        layoutParams.y = y_cord_Destination;
                        mWindowManager.updateViewLayout(bubbleRoot, layoutParams);
                    }
                    case MotionEvent.ACTION_UP -> {
                        isLongclick = false;
                        layout_notification.setVisibility(View.VISIBLE);
                        removeChat.getRemoveRoot().setVisibility(View.GONE);
                        removeChat.getRemoveImg().getLayoutParams().height = remove_img_height;
                        removeChat.getRemoveImg().getLayoutParams().width = remove_img_width;
                        handler_longClick.removeCallbacks(runnable_longClick);
                        if (inBounded) {
                            inBounded = false;

                            if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, T8Context.getAppContext())) {
                                if (interfaceMessageGroup != null) {
                                    interfaceMessageGroup.disconnectFromAllGroup();
                                }
                                T8Context.getAppContext().stopService(new Intent(T8Context.getAppContext(), serviceGroup.class));
                            }
                            break;
                        }
                        int x_diff = x_cord - x_init_cord;
                        int y_diff = y_cord - y_init_cord;
                        if (Math.abs(x_diff) < 5 && Math.abs(y_diff) < 5) {
                            time_end = System.currentTimeMillis();
                            if ((time_end - time_start) < 300) {
                                // un appui court est un clic : le déclarer permet aux services
                                // d'accessibilité de le provoquer eux-mêmes
                                v.performClick();
                                if (clearAndBlock) {
                                    reduceLayout();
                                    vibrateAndDisplayTxt(messageVibrate);
                                } else {
                                    if (!recyclerview.isShown()) ExpanseView();
                                    else reduceLayout();
                                }
                            }
                        }
                        y_cord_Destination = y_init_margin + y_diff;
                        int BarHeight = getStatusBarHeight();
                        if (y_cord_Destination < 0) {
                            y_cord_Destination = 0;
                        } else if (y_cord_Destination + (bubbleRoot.getHeight() + BarHeight) > szWindow.y) {
                            y_cord_Destination = szWindow.y - (bubbleRoot.getHeight() + BarHeight);
                        }
                        layoutParams.y = y_cord_Destination;
                        inBounded = false;
                        resetPosition(x_cord);
                    }
                    default -> {
                    }
                }
                return true;
            }
        });
    }

    private void vibrateAndDisplayTxt(String message) {
        this.messageVibrate = message;
        final int position = (bubbleRoot.getWidth()) + fonctionModificationInterface.convertDpToPx(context, 8);
        long step = 50;
        if (mWindowManager != null) {
            new CountDownTimer(1000, 75) {
                final WindowManager.LayoutParams mParams = (WindowManager.LayoutParams) bubbleRoot.getLayoutParams();

                public void onTick(long t) {
                    if (!vibrateRight) {
                        new fonctionModificationInterface(context, null);
                        mParams.x = (int) bounceValue(step, position);
                        vibrateRight = true;
                    } else {
                        mParams.x = (int) bounceValue(step, -position);
                        vibrateRight = false;
                    }
                    mWindowManager.updateViewLayout(bubbleRoot, mParams);
                }

                public void onFinish() {
                    mParams.x = 0;
                    mWindowManager.updateViewLayout(bubbleRoot, mParams);

                }
            }.start();
        }
    }
    /**
     * Reset position.
     *
     * @param x_cord_now the x cord now
     */
    private void resetPosition(int x_cord_now) {
        if (x_cord_now <= szWindow.x / 2) {
            moveToLeft(x_cord_now);
        } else {
            moveToRight(x_cord_now);

        }

    }

    /**
     * Move to left.
     *
     * @param x_cord_now the x cord now
     */
    private void moveToLeft(final int x_cord_now) {
        final int x = szWindow.x - x_cord_now;

        new CountDownTimer(500, 5) {
            final WindowManager.LayoutParams mParams = (WindowManager.LayoutParams) bubbleRoot.getLayoutParams();

            public void onTick(long t) {
                long step = (500 - t) / 5;
                mParams.x = -(int) bounceValue(step, x);
                mWindowManager.updateViewLayout(bubbleRoot, mParams);
            }

            public void onFinish() {
                mParams.x = 0;
                mWindowManager.updateViewLayout(bubbleRoot, mParams);
            }
        }.start();
    }

    /**
     * Move to right.
     *
     * @param x_cord_now the x cord now
     */
    private void moveToRight(final int x_cord_now) {
        new CountDownTimer(500, 5) {
            final WindowManager.LayoutParams mParams = (WindowManager.LayoutParams) bubbleRoot.getLayoutParams();

            public void onTick(long t) {
                long step = (500 - t) / 5;
                mParams.x = szWindow.x + (int) bounceValue(step, x_cord_now) - bubbleRoot.getWidth();
                mWindowManager.updateViewLayout(bubbleRoot, mParams);
            }

            public void onFinish() {
                mParams.x = szWindow.x - bubbleRoot.getWidth();
                mWindowManager.updateViewLayout(bubbleRoot, mParams);
            }
        }.start();
    }

    private int getStatusBarHeight() {
        return (int) Math.ceil(25 * context.getResources().getDisplayMetrics().density);
    }

    private double bounceValue(long step, long scale) {
        return scale * Math.exp(-0.055 * step) * Math.cos(0.08 * step);
    }
}
