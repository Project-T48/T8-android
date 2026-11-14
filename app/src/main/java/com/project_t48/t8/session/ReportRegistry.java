package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionUser;
import com.projectt48.T6.model.modelReportedUser;

import java.util.Collection;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.LongSupplier;

/**
 * Les utilisateurs signalés et la durée de leur expulsion.
 *
 * <p>Lue depuis l'affichage, écrite depuis le flux et les services : une copie à chaque écriture (elles
 * sont rares) garde les parcours à l'abri des modifications concurrentes, et les écritures qui se
 * composent — remplacer, ajouter en retirant l'ancienne entrée — se font sous le verrou de la liste.
 */
public final class ReportRegistry {

    private final CopyOnWriteArrayList<modelReportedUser> reports = new CopyOnWriteArrayList<>();
    private final LongSupplier clockMs;

    public ReportRegistry() {
        this(System::currentTimeMillis);
    }

    /**
     * Pour les tests : l'heure se règle.
     */
    ReportRegistry(@NonNull LongSupplier clockMs) {
        this.clockMs = clockMs;
    }

    /**
     * Remplace la liste des utilisateurs signalés par celle du serveur. Elle s'ajoutait à la
     * précédente : chaque redémarrage du service doublait les entrées. Sans effet si la liste manque.
     */
    public void replaceAll(@Nullable Collection<modelReportedUser> reported) {
        if (reported == null) return;
        synchronized (reports) {
            reports.clear();
            reports.addAll(reported);
        }
    }

    /**
     * Range le signalement d'un utilisateur, qui remplace le précédent.
     */
    public void put(@NonNull modelReportedUser report) {
        synchronized (reports) {
            for (modelReportedUser existing : reports) {
                if (sameUser(existing, report.getIdUserReported())) {
                    reports.remove(existing);
                    break;
                }
            }
            reports.add(report);
        }
    }

    /**
     * Le signalement de cet utilisateur, ou {@code null} s'il n'en a pas.
     */
    @Nullable
    public modelReportedUser find(@Nullable String idUser) {
        for (modelReportedUser report : reports) {
            if (sameUser(report, idUser)) return report;
        }
        return null;
    }

    /**
     * Is this account in the thirteenth circle now, as HiF decided (HiF APRES-TESTS.md §11)? T8 no longer computes the
     * banishment from the number of reports.
     */
    public boolean isSuspended(@Nullable String idUser) {
        final modelReportedUser report = find(idUser);
        return report != null && report.isBannedAt(clockMs.getAsLong());
    }

    /**
     * Oublie tous les signalements : la session change de compte.
     */
    public void clear() {
        synchronized (reports) {
            reports.clear();
        }
    }

    /**
     * L'identifiant d'un signalement peut manquer (un message du serveur incomplet) : il ne désigne
     * alors personne, et ne fait pas lever d'exception.
     */
    private static boolean sameUser(@NonNull modelReportedUser report, @Nullable String idUser) {
        final String reported = report.getIdUserReported();
        return reported != null && reported.equals(idUser);
    }
}
