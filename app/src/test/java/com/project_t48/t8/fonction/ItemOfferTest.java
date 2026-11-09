package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;

import com.projectt48.T6.model.modelItemWallet;

import org.junit.Test;

/**
 * Ce qu'une ligne d'article propose, d'après le porte-monnaie rendu par le serveur (POINTS-V2.md §6).
 */
public class ItemOfferTest {

    /** 125 points, seuil 90, 25 dépensés : 10 à dépenser. */
    private static final modelItemWallet ADA = new modelItemWallet(125, 90, 25, 10, true);

    @Test
    public void anOwnedItemIsCheckedWhateverTheWallet() {
        assertEquals(ItemOffer.OWNED, ItemOffer.of(true, null, 25));
        assertEquals(ItemOffer.OWNED, ItemOffer.of(true, new modelItemWallet(0, 0, 0, 0, false), 25));
    }

    @Test
    public void nothingIsBoughtBeforeTheWalletIsKnown() {
        assertEquals(ItemOffer.UNKNOWN, ItemOffer.of(false, null, 0));
    }

    @Test
    public void aMasterOrAFallenAccountBuysNothing() {
        assertEquals(ItemOffer.BLOCKED, ItemOffer.of(false, new modelItemWallet(500, 90, 0, 410, false), 5));
    }

    @Test
    public void anItemIsBoughtUpToWhatIsSpendable() {
        assertEquals(ItemOffer.BUY, ItemOffer.of(false, ADA, 10));
        assertEquals(ItemOffer.BUY, ItemOffer.of(false, ADA, 9.99));
        assertEquals(ItemOffer.SHORT, ItemOffer.of(false, ADA, 10.01));
        assertEquals(ItemOffer.SHORT, ItemOffer.of(false, ADA, 25));
    }

    @Test
    public void theProgressIsThePartOfThePriceThatCanBeSpent() {
        assertEquals(40, ItemOffer.percent(10, 25));
        assertEquals(100, ItemOffer.percent(30, 25));
        assertEquals(0, ItemOffer.percent(-4, 25));
        assertEquals(0, ItemOffer.percent(Double.NaN, 25));
        assertEquals("a free item is reached", 100, ItemOffer.percent(0, 0));
        assertEquals("never rounded up to reached", 99, ItemOffer.percent(24.99, 25));
    }

    @Test
    public void theConfirmationSaysWhatWillBeLeft() {
        assertEquals(5, ItemOffer.leftAfter(ADA, 5), 0);
        assertEquals(0, ItemOffer.leftAfter(ADA, 10), 0);
    }
}
