package com.project_t48.t8.fonction;

import static com.project_t48.t8.model.modelCommonWs.getUserService;
import static com.project_t48.t8.model.modelCommonWs.isUserReported24h;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.enumClass.enumParamCircle;
import com.projectt48.T6.enums.enumRefCircleCommon;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;

/**
 * The type Fonction compil circle rule.
 */
public class fonctionCompilCircleRule {

    private final modelUserWs userWs;
    @Nullable
    private final modelCirclePurchase circlePurchaseSelected;
    private ArrayList<modelCircle> listOfCircle = new ArrayList<modelCircle>();
    private final String idCircleCurrent;


    public fonctionCompilCircleRule(@NotNull String idUser, @Nullable modelCirclePurchase circlePurchaseSelected) {

        this.userWs = getUserService(idUser);
        this.circlePurchaseSelected = circlePurchaseSelected;
        this.listOfCircle = fonctionUserPreferences.getCircleAll();
        this.idCircleCurrent = getActualCircle().getIdCircle();

    }


    public modelCircle getModelForCircle(String id_Circle) {

        modelCircle Circle = listOfCircle.get(1);
        for (modelCircle modelForCircle : listOfCircle) {
            if (modelForCircle.getIdCircle().equals(id_Circle)) {
                Circle = modelForCircle;
                break;
            }
        }
        return Circle;
    }


    public int getNumberUserConversRule() {
        int MaxSize = 5;
        if (!listOfCircle.isEmpty()) {

            if (isUserReported24h(userWs.getIdUser())) {
                return getModelForCircle("5tV79Qge").getNumberUserConvers();
            } else if (circlePurchaseSelected != null) {
                if (circlePurchaseSelected.isNumberUserConvers()) {
                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchaseSelected.getIdCircle())) {
                            MaxSize = circle.getNumberUserConvers();
                            break;
                        }
                    }
                }
            } else {

                for (modelCirclePurchase circlePurchase : userWs.getModelCirclePurchases()) {
                    if (circlePurchase.isNumberUserConvers()) {

                        for (modelCircle circle : listOfCircle) {
                            if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                                if (circle.getNumberUserConvers() > MaxSize) {
                                    MaxSize = circle.getNumberUserConvers();
                                }
                                if (idCircleCurrent != null) {
                                    if (idCircleCurrent.equals(circle.getIdCircle())) break;
                                }
                            }
                        }
                    }
                }
            }
        }
        return MaxSize;

    }

    public int getLawnLevel() {
        int level = 0;
        if (!listOfCircle.isEmpty()) {
            if (isUserReported24h(userWs.getIdUser())) {
                return getModelForCircle("5tV79Qge").getLawLevel();
            } else {
                for (modelCircle circle : listOfCircle) {
                    if (circle.getIdCircle().equals(getActualCircle().getIdCircle())) {
                        level = circle.getLawLevel();
                        break;
                    }
                }
            }
        }
        return level;
    }

    public long getTimeDisplayMessageRule() {

        long maxTime = 7200000;
        if (!listOfCircle.isEmpty()) {

            if (isUserReported24h(userWs.getIdUser())) {
                return getModelForCircle("5tV79Qge").getTimeDisplays();
            } else if (circlePurchaseSelected != null) {
                if (circlePurchaseSelected.isTimeDisplays()) {
                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchaseSelected.getIdCircle())) {
                            maxTime = circle.getTimeDisplays();
                            break;
                        }
                    }
                }
            } else {

                for (modelCirclePurchase circlePurchase : userWs.getModelCirclePurchases()) {
                    if (circlePurchase.isTimeDisplays()) {

                        for (modelCircle circle : listOfCircle) {
                            if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                                if (circle.getTimeDisplays() > maxTime) {
                                    maxTime = circle.getTimeDisplays();
                                }
                                if (idCircleCurrent != null) {
                                    if (idCircleCurrent.equals(circle.getIdCircle())) break;
                                }
                            }
                        }

                    }
                }

            }
        }
        return maxTime;
    }

    public int getSizeRule() {
        int MaxSize = 2;
        if (!listOfCircle.isEmpty()) {

            if (isUserReported24h(userWs.getIdUser())) {
                return getModelForCircle("5tV79Qge").getSizeExtraUser();
            } else if (circlePurchaseSelected != null) {
                if (circlePurchaseSelected.isSizeExtraUser()) {
                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchaseSelected.getIdCircle())) {
                            MaxSize = circle.getSizeExtraUser();
                            break;
                        }
                    }
                }
            } else {

                for (modelCirclePurchase circlePurchase : userWs.getModelCirclePurchases()) {
                    if (circlePurchase.isSizeExtraUser()) {

                        for (modelCircle circle : listOfCircle) {
                            if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                                if (circle.getSizeExtraUser() > MaxSize) {
                                    MaxSize = circle.getSizeExtraUser();
                                }
                                if (idCircleCurrent != null) {
                                    if (idCircleCurrent.equals(circle.getIdCircle())) break;
                                }
                            }
                        }

                    }
                }

            }
        }
        return MaxSize;
    }

    /**
     * Le plafond d'une image en octets, pour le comparer à la longueur réelle d'un fichier : la règle
     * du cercle est en Mo, comme l'annonce « mb dans les messages ».
     */
    public long getSizeRuleBytes() {
        return getSizeRule() * 1024L * 1024L;
    }

    /**
     * Le plafond d'une vidéo en minutes, l'unité de {@code modelMedia.getSize()} pour une vidéo
     * (comme les Mo pour une image) : la règle du cercle est en millisecondes.
     */
    public long getVideoDurationRuleMinutes() {
        return getTimeDisplayMessageRule() / 60000L;
    }

    public int getNumberRule() {

        int MaxSize = 0;
        if (!listOfCircle.isEmpty()) {

            if (isUserReported24h(userWs.getIdUser())) {
                return getModelForCircle("5tV79Qge").getNumberExtraUser();
            } else if (circlePurchaseSelected != null) {
                if (circlePurchaseSelected.isNumberExtraUser()) {
                    for (modelCircle circle : listOfCircle) {
                        if (circle.getIdCircle().equals(circlePurchaseSelected.getIdCircle())) {
                            MaxSize = circle.getNumberExtraUser();
                            break;
                        }
                    }
                }
            } else {

                for (modelCirclePurchase circlePurchase : userWs.getModelCirclePurchases()) {
                    if (circlePurchase.isNumberExtraUser()) {

                        for (modelCircle circle : listOfCircle) {
                            if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                                if (circle.getNumberExtraUser() > MaxSize) {
                                    MaxSize = circle.getNumberExtraUser();
                                }
                                if (idCircleCurrent != null) {
                                    if (idCircleCurrent.equals(circle.getIdCircle())) break;
                                }
                            }
                        }

                    }
                }
            }

        }
        return MaxSize;
    }

    public modelCircle getActualCircle() {
        if (!listOfCircle.isEmpty()) {
            modelCircle modelCircle = listOfCircle.get(1);
            if (isUserReported24h(userWs.getIdUser())) {
                return getModelForCircle("5tV79Qge");
            } else {
                for (modelCirclePurchase circlePurchase : userWs.getModelCirclePurchases()) {
                    if (circlePurchase.isCircle()) {
                        for (modelCircle circle : listOfCircle) {
                            if (circle.getIdCircle().equals(circlePurchase.getIdCircle())) {
                                modelCircle = circle;
                            }
                        }
                    }
                }
            }
            return modelCircle;
        } else return null;
    }

    public boolean infoCircleWs(int valeurRecherche, boolean defaultValue) {
        boolean valueReturn = defaultValue;
        modelCircle circle = getActualCircle();
        if (!listOfCircle.isEmpty()) {
            if (isUserReported24h(userWs.getIdUser())) {
                return false;
            } else {
                for (modelCirclePurchase circlePurchase : userWs.getModelCirclePurchases()) {
                    if (circlePurchase.getIdCircle().equals(circle.getIdCircle())) {
                        if (circlePurchase.isCircle()) {
                            // les identifiants de ressources ne sont plus des constantes de
                            // compilation depuis AGP 8 : un switch ne les accepte donc plus
                            if (valeurRecherche == R.integer.IMAGE) {
                                valueReturn = circle.getNewReward().contains(enumParamCircle.imageMedia.name());
                            } else if (valeurRecherche == R.integer.VIDEO) {
                                valueReturn = circle.getNewReward().contains(enumParamCircle.videoMedia.name());
                            } else if (valeurRecherche == R.integer.SON) {
                                valueReturn = circle.getNewReward().contains(enumParamCircle.sonMedia.name());
                            }
                        }
                        break;
                    }
                }
            }
        }
        return valueReturn;
    }

    public int getPointRequiredForItem(@NonNull enumRefCircleCommon valeurRecherche, @NotNull modelCircle circleSearch) {
        int valueReturn = 0;
        if (!listOfCircle.isEmpty()) {
            for (modelCircle circle : listOfCircle) {
                if (!circleSearch.getIdCircle().equals(circle.getIdCircle())) {
                    valueReturn += circle.getPointEntry();
                    valueReturn += circle.getPriceArticle() * circle.getNbItemCircle();
                } else {
                    if (valeurRecherche.equals(enumRefCircleCommon.circle)) {
                        valueReturn += circle.getPointEntry();
                    } else if (valeurRecherche.equals(enumRefCircleCommon.sizeExtraUser)) {
                        valueReturn += circle.getPointEntry();
                        valueReturn += circle.getPriceArticle() * 2;
                    } else if (valeurRecherche.equals(enumRefCircleCommon.numberExtraUser)) {
                        valueReturn += circle.getPointEntry();
                        valueReturn += circle.getPriceArticle() * 3;
                    } else if (valeurRecherche.equals(enumRefCircleCommon.numberUserConvers)) {
                        valueReturn += circle.getPointEntry();
                        valueReturn += circle.getPriceArticle() * 4;
                    } else if (valeurRecherche.equals(enumRefCircleCommon.timeDisplay)) {
                        valueReturn += circle.getPointEntry();
                        valueReturn += circle.getPriceArticle();
                    }
                    break;
                }
            }
        }
        return valueReturn;
    }
}
