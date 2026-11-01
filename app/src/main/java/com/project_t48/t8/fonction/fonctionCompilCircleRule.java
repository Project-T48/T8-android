package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.enumClass.enumParamCircle;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.session.ReportRegistry;
import com.project_t48.t8.session.UserDirectory;
import com.projectt48.T6.enums.enumRefCircleCommon;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The type Fonction compil circle rule.
 */
public class fonctionCompilCircleRule {

    /**
     * Le profil de l'utilisateur, ou {@code null} tant que le serveur ne l'a pas rendu : toutes les
     * règles retombent alors sur leur valeur par défaut au lieu de lever une exception.
     */
    @Nullable
    private final modelUserWs userWs;
    @Nullable
    private final modelCirclePurchase circlePurchaseSelected;
    /**
     * Les expulsions : un utilisateur expulsé n'a que les droits du cercle des expulsés.
     */
    @NonNull
    private final ReportRegistry reports;
    private final List<modelCircle> listOfCircle;
    private final String idCircleCurrent;


    /**
     * @param session le profil de l'utilisateur et ses expulsions se lisent dans la session de chat
     */
    public fonctionCompilCircleRule(@NonNull ChatSession session, @NotNull String idUser,
                                   @Nullable modelCirclePurchase circlePurchaseSelected) {
        this(session.users(), idUser, session.reports(), fonctionUserPreferences.getCircleAll(),
                circlePurchaseSelected);
    }

    /**
     * La règle d'un utilisateur d'après ce qu'on lui donne : l'annuaire de son profil, les expulsions et la
     * liste des cercles. Les tests la construisent ainsi, avec un faux annuaire, sans préférences ni flux.
     *
     * @param circles la liste des cercles, ou {@code null} tant qu'elle n'est pas reçue
     */
    fonctionCompilCircleRule(@NonNull UserDirectory users, @NotNull String idUser, @NonNull ReportRegistry reports,
                             @Nullable List<modelCircle> circles,
                             @Nullable modelCirclePurchase circlePurchaseSelected) {
        this.userWs = users.await(idUser);
        this.reports = reports;
        this.circlePurchaseSelected = circlePurchaseSelected;
        this.listOfCircle = circles != null ? circles : new ArrayList<modelCircle>();
        // la liste peut être vide (cercles pas encore reçus) : il n'y a alors pas de cercle courant
        final modelCircle actual = getActualCircle();
        this.idCircleCurrent = actual != null ? actual.getIdCircle() : null;

    }

    /**
     * @deprecated donner la session que l'on a reçue : {@link #fonctionCompilCircleRule(ChatSession, String, modelCirclePurchase)}
     */
    @Deprecated
    public fonctionCompilCircleRule(@NotNull String idUser, @Nullable modelCirclePurchase circlePurchaseSelected) {
        this(T8Context.session(), idUser, circlePurchaseSelected);
    }

    /**
     * Vrai si la règle repose sur un profil et une liste de cercles connus. Sinon ce sont les valeurs
     * par défaut qui sont rendues, et un appelant qui garde le résultat ne doit pas le figer.
     */
    public boolean isResolved() {
        return userWs != null && !listOfCircle.isEmpty();
    }

    @Nullable
    private String idUser() {
        return userWs != null ? userWs.getIdUser() : null;
    }

    @NonNull
    private List<modelCirclePurchase> purchases() {
        if (userWs == null || userWs.getModelCirclePurchases() == null) return Collections.emptyList();
        return userWs.getModelCirclePurchases();
    }

    /**
     * Le cercle de repli : le deuxième de la liste, comme avant, ou le premier si elle n'en a qu'un.
     * La liste ne doit pas être vide.
     */
    private modelCircle defaultCircle() {
        return listOfCircle.size() > 1 ? listOfCircle.get(1) : listOfCircle.get(0);
    }

    /**
     * @return le cercle demandé, le cercle de repli s'il n'existe pas, ou {@code null} si la liste
     * des cercles est vide
     */
    @Nullable
    public modelCircle getModelForCircle(String id_Circle) {
        if (listOfCircle.isEmpty()) return null;

        modelCircle Circle = defaultCircle();
        for (modelCircle modelForCircle : listOfCircle) {
            if (modelForCircle.getIdCircle() != null && modelForCircle.getIdCircle().equals(id_Circle)) {
                Circle = modelForCircle;
                break;
            }
        }
        return Circle;
    }


    public int getNumberUserConversRule() {
        int MaxSize = 5;
        if (!listOfCircle.isEmpty()) {

            if (reports.isSuspended(idUser())) {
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

                for (modelCirclePurchase circlePurchase : purchases()) {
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
            if (reports.isSuspended(idUser())) {
                return getModelForCircle("5tV79Qge").getLawLevel();
            } else {
                for (modelCircle circle : listOfCircle) {
                    if (idCircleCurrent != null && idCircleCurrent.equals(circle.getIdCircle())) {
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

            if (reports.isSuspended(idUser())) {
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

                for (modelCirclePurchase circlePurchase : purchases()) {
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

            if (reports.isSuspended(idUser())) {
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

                for (modelCirclePurchase circlePurchase : purchases()) {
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

    /**
     * La durée d'une vidéo en minutes, arrondie vers le haut : une vidéo de 5 min 30 s compte pour
     * 6 min et dépasse donc un plafond de 5 min, au lieu de passer sous le plafond par l'arrondi.
     */
    public static long videoDurationMinutes(long durationMs) {
        return (Math.max(0L, durationMs) + 59_999L) / 60_000L;
    }

    public int getNumberRule() {

        int MaxSize = 0;
        if (!listOfCircle.isEmpty()) {

            if (reports.isSuspended(idUser())) {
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

                for (modelCirclePurchase circlePurchase : purchases()) {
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

    @Nullable
    public modelCircle getActualCircle() {
        if (!listOfCircle.isEmpty()) {
            modelCircle modelCircle = defaultCircle();
            if (reports.isSuspended(idUser())) {
                return getModelForCircle("5tV79Qge");
            } else {
                for (modelCirclePurchase circlePurchase : purchases()) {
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
            if (reports.isSuspended(idUser())) {
                return false;
            } else {
                for (modelCirclePurchase circlePurchase : purchases()) {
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
