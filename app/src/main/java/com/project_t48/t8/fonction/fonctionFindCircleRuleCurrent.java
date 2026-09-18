package com.project_t48.t8.fonction;

import static com.project_t48.t8.model.modelCommonWs.getUserService;

import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;

public class fonctionFindCircleRuleCurrent {

    @androidx.annotation.Nullable
    private final modelUserWs userWs;
    private final String idCircleCurrent;
    private ArrayList<modelCircle> listOfCircle = new ArrayList<>();
    public fonctionFindCircleRuleCurrent(@NotNull String idUser) {

        this.userWs = getUserService(idUser);
        this.listOfCircle = fonctionUserPreferences.getCircleAll();
        this.idCircleCurrent = new fonctionCompilCircleRule(idUser, null).getActualCircle().getIdCircle();
    }

    public int getNumberUserConversRule() {
        int MaxSize = 0;
        if (!listOfCircle.isEmpty()) {
            for (modelCirclePurchase circlePurchase : userWs.getModelCirclePurchases()) {
                if (circlePurchase.isNumberUserConvers()) {

                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                            if (idCircleCurrent.equals(circle.getIdCircle())) {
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

            for (modelCirclePurchase circlePurchase : userWs.getModelCirclePurchases()) {
                if (circlePurchase.isTimeDisplays()) {
                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                            if (idCircleCurrent.equals(circle.getIdCircle())) {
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
            for (modelCirclePurchase circlePurchase : userWs.getModelCirclePurchases()) {
                if (circlePurchase.isSizeExtraUser()) {

                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                            if (idCircleCurrent.equals(circle.getIdCircle())) {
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

            for (modelCirclePurchase circlePurchase : userWs.getModelCirclePurchases()) {
                if (circlePurchase.isNumberExtraUser()) {
                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                            if (idCircleCurrent.equals(circle.getIdCircle())) {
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


