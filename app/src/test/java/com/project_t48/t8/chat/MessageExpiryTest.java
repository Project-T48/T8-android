package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * La durée d'affichage d'un message : sa comparaison à l'âge, la mémoire des durées établies et ce qui
 * ne doit jamais y entrer. L'horloge et les règles sont celles du test.
 */
public class MessageExpiryTest {

    private static final long HOUR = 3_600_000L;

    /**
     * Des règles dont on compte les demandes.
     */
    private static final class FakeRules implements MessageExpiry.Rules {
        final Map<String, MessageExpiry.Limit> limits = new HashMap<>();
        final Map<String, Integer> asked = new HashMap<>();
        MessageExpiry.Limit unknown = new MessageExpiry.Limit(2 * HOUR, false);

        @Override
        public MessageExpiry.Limit limitOf(String idUser) {
            asked.merge(String.valueOf(idUser), 1, Integer::sum);
            return limits.getOrDefault(idUser, unknown);
        }

        int askedFor(String idUser) {
            return asked.getOrDefault(String.valueOf(idUser), 0);
        }
    }

    private long now = 10 * HOUR;
    private final FakeRules rules = new FakeRules();
    private final MessageExpiry expiry = new MessageExpiry(rules, () -> now);

    @Test
    public void unMessageRecentN_estPasObsolete() {
        rules.limits.put("alice", new MessageExpiry.Limit(HOUR, true));
        assertFalse(expiry.isObsolete(now - HOUR / 2, "alice"));
    }

    @Test
    public void unMessagePlusVieuxQueLaDureeEstObsolete() {
        rules.limits.put("alice", new MessageExpiry.Limit(HOUR, true));
        assertTrue(expiry.isObsolete(now - HOUR - 1, "alice"));
    }

    @Test
    public void laLimiteExacteN_estPasEncoreDepassee() {
        rules.limits.put("alice", new MessageExpiry.Limit(HOUR, true));
        assertFalse(expiry.isObsolete(now - HOUR, "alice"));
    }

    @Test
    public void uneDureeEtablieEstRetenue() {
        rules.limits.put("alice", new MessageExpiry.Limit(HOUR, true));
        expiry.isObsolete(now, "alice");
        expiry.isObsolete(now, "alice");
        assertEquals(1, rules.askedFor("alice"));
    }

    @Test
    public void laDureeParDefautNe_estPasRetenue() {
        // le profil n'est pas encore arrivé : la durée par défaut sert, mais elle est redemandée passé quelques secondes
        assertFalse(expiry.isObsolete(now - HOUR, "bob"));
        rules.limits.put("bob", new MessageExpiry.Limit(HOUR / 2, true));
        now += MessageExpiry.UNRESOLVED_TTL_MS;
        assertTrue(expiry.isObsolete(now - HOUR, "bob"));
        assertEquals(2, rules.askedFor("bob"));
    }

    @Test
    public void uneDureeNonEtablieN_estPasRedemandeeAChaqueSeconde() {
        // chaque ligne affichée vérifie son message : la règle d'un auteur inconnu n'est relue qu'une fois par délai
        for (int i = 0; i < 4; i++) {
            expiry.isObsolete(now - HOUR, "bob");
            now += 1_000L;
        }
        assertEquals(1, rules.askedFor("bob"));
        now += MessageExpiry.UNRESOLVED_TTL_MS;
        expiry.isObsolete(now - HOUR, "bob");
        assertEquals(2, rules.askedFor("bob"));
    }

    @Test
    public void invalidateOublieAussiUneDureeNonEtablie() {
        expiry.isObsolete(now, "bob");
        rules.limits.put("bob", new MessageExpiry.Limit(HOUR, true));
        expiry.invalidate("bob");
        assertTrue(expiry.isObsolete(now - 2 * HOUR, "bob"));
        assertEquals(2, rules.askedFor("bob"));
    }

    @Test
    public void leTempsRestantSuitLaDureeEtResteIllimiteSansLimite() {
        rules.limits.put("alice", new MessageExpiry.Limit(HOUR, true));
        rules.limits.put("carol", new MessageExpiry.Limit(Long.MAX_VALUE, true));
        assertEquals(HOUR / 4, expiry.remainingMs(now - 3 * HOUR / 4, "alice"));
        assertTrue(expiry.remainingMs(now - 2 * HOUR, "alice") < 0);
        assertEquals(Long.MAX_VALUE, expiry.remainingMs(now - 1000 * HOUR, "carol"));
        // un message daté dans le futur (horloges décalées) ne déborde pas
        assertEquals(Long.MAX_VALUE, expiry.remainingMs(Long.MAX_VALUE / 2, "carol"));
    }

    @Test
    public void chaqueAuteurAsaDuree() {
        rules.limits.put("alice", new MessageExpiry.Limit(HOUR, true));
        rules.limits.put("bob", new MessageExpiry.Limit(3 * HOUR, true));
        assertTrue(expiry.isObsolete(now - 2 * HOUR, "alice"));
        assertFalse(expiry.isObsolete(now - 2 * HOUR, "bob"));
    }

    @Test
    public void sansAuteurLaDureeEstToujoursRedemandee() {
        expiry.isObsolete(now, null);
        expiry.isObsolete(now, null);
        assertEquals(2, rules.askedFor(null));
    }

    @Test
    public void invalidateRedemandeLaDureeDeCetAuteurSeulement() {
        rules.limits.put("alice", new MessageExpiry.Limit(HOUR, true));
        rules.limits.put("bob", new MessageExpiry.Limit(HOUR, true));
        expiry.isObsolete(now, "alice");
        expiry.isObsolete(now, "bob");

        // alice achète un cercle : sa durée change, celle de bob reste retenue
        rules.limits.put("alice", new MessageExpiry.Limit(5 * HOUR, true));
        expiry.invalidate("alice");

        assertFalse(expiry.isObsolete(now - 2 * HOUR, "alice"));
        assertTrue(expiry.isObsolete(now - 2 * HOUR, "bob"));
        assertEquals(2, rules.askedFor("alice"));
        assertEquals(1, rules.askedFor("bob"));
    }

    @Test
    public void clearOublieToutes() {
        rules.limits.put("alice", new MessageExpiry.Limit(HOUR, true));
        expiry.isObsolete(now, "alice");
        expiry.clear();
        expiry.isObsolete(now, "alice");
        assertEquals(2, rules.askedFor("alice"));
    }

    @Test
    public void refreshMarqueLesMessagesDepassesEtSauteLesLignesVides() {
        rules.limits.put("alice", new MessageExpiry.Limit(HOUR, true));
        final modelMessageGroup old = message("alice", now - 2 * HOUR);
        final modelMessageGroup recent = message("alice", now - HOUR / 2);
        // un message qui était obsolète et ne l'est plus (durée allongée) se rétablit
        final modelMessageGroup revived = message("alice", now - HOUR / 2);
        revived.setObsolete(true);

        final ArrayList<modelMessageGroup> list = new ArrayList<>();
        list.add(old);
        list.add(null); // la ligne d'attente d'un rechargement
        list.add(recent);
        list.add(revived);
        expiry.refresh(list);

        assertTrue(old.isObsolete());
        assertFalse(recent.isObsolete());
        assertFalse(revived.isObsolete());
    }

    @Test
    public void refreshAccepteUneListeAbsente() {
        expiry.refresh(null);
    }

    private static modelMessageGroup message(String idUser, long date) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdUser(idUser);
        message.setDate(date);
        return message;
    }

    @Test
    public void unChangementDeReglesAnnonceParHiFFaitRedemanderToutesLesDurees() {
        rules.limits.put("alice", new MessageExpiry.Limit(HOUR, true));
        rules.limits.put("bob", new MessageExpiry.Limit(HOUR, true));
        expiry.isObsolete(now, "alice");
        expiry.isObsolete(now, "bob");

        MessageExpiry.rulesChanged();
        rules.limits.put("alice", new MessageExpiry.Limit(4 * HOUR, true));
        assertFalse("la nouvelle durée de HiF", expiry.isObsolete(now - 2 * HOUR, "alice"));
        expiry.isObsolete(now, "bob");
        assertEquals(2, rules.askedFor("alice"));
        assertEquals(2, rules.askedFor("bob"));
    }
}
