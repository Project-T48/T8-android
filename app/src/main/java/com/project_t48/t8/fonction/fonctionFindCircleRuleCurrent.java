package com.project_t48.t8.fonction;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class fonctionFindCircleRuleCurrent {

    @androidx.annotation.Nullable
    private final modelUserWs userWs;
    @androidx.annotation.Nullable
    private final String idCircleCurrent;
    private ArrayList<modelCircle> listOfCircle = new ArrayList<>();
    public fonctionFindCircleRuleCurrent(@androidx.annotation.NonNull ChatSession session, @NotNull String idUser) {

        this.userWs = session.users().await(idUser);
        this.listOfCircle = fonctionUserPreferences.getCircleAll();
        // sans profil ou sans cercles chargés (premier lancement sans réseau), il n'y a pas de cercle
        // courant : toutes les règles valent 0, au lieu de lever une exception à l'ouverture du profil
        final modelCircle actual = new fonctionCompilCircleRule(session, idUser, null).getActualCircle();
        this.idCircleCurrent = actual != null ? actual.getIdCircle() : null;
    }

    /**
     * @deprecated donner la session que l'on a reçue : {@link #fonctionFindCircleRuleCurrent(ChatSession, String)}
     */
    @Deprecated
    public fonctionFindCircleRuleCurrent(@NotNull String idUser) {
        this(T8Context.session(), idUser);
    }

    @androidx.annotation.NonNull
    private List<modelCirclePurchase> purchases() {
        if (userWs == null || userWs.getModelCirclePurchases() == null) return Collections.emptyList();
        return userWs.getModelCirclePurchases();
    }

    public int getNumberUserConversRule() {
        int MaxSize = 0;
        if (!listOfCircle.isEmpty()) {
            for (modelCirclePurchase circlePurchase : purchases()) {
                if (circlePurchase.isNumberUserConvers()) {

                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                            if (circle.getIdCircle().equals(idCircleCurrent)) {
                                MaxSize = circle.getNumberUserConvers();
                                break;
                            }
                        }

                    }
                }
            }
        }

        return MaxSize;

    }


    public long getTimeDisplayMessageRule() {
        long maxTime = 0;
        if (!listOfCircle.isEmpty()) {

            for (modelCirclePurchase circlePurchase : purchases()) {
                if (circlePurchase.isTimeDisplays()) {
                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                            if (circle.getIdCircle().equals(idCircleCurrent)) {
                                maxTime = circle.getTimeDisplays();
                                break;
                            }
                        }

                    }
                }
            }
        }


        return maxTime;
    }

    public int getSizeRule() {
        int MaxSize = 0;
        if (!listOfCircle.isEmpty()) {
            for (modelCirclePurchase circlePurchase : purchases()) {
                if (circlePurchase.isSizeExtraUser()) {

                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                            if (circle.getIdCircle().equals(idCircleCurrent)) {
                                MaxSize = circle.getSizeExtraUser();
                                break;
                            }

                        }

                    }
                }
            }
        }

        return MaxSize;
    }

    public int getNumberRule() {
        int MaxSize = 0;
        if (!listOfCircle.isEmpty()) {

            for (modelCirclePurchase circlePurchase : purchases()) {
                if (circlePurchase.isNumberExtraUser()) {
                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                            if (circle.getIdCircle().equals(idCircleCurrent)) {
                                MaxSize = circle.getNumberExtraUser();
                                break;
                            }
                        }
                    }
                }
            }

        }
        return MaxSize;
    }
}


