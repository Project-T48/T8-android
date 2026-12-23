package com.project_t48.t8.profile;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.client.AppAccount;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.adapterPurchaseCircleUser;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.databinding.InflaterPurchaseCircleBinding;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T7.account.ItemOffer;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.PurchaseLabels;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumRefCircleCommon;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelItemWallet;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;

/**
 * The profile's « Achats » tab (POINTS-V2.md §6): the progress towards the circles above and the items of the circles
 * reached. The header says what can be spent; touching an item asks « Acheter X (cercle Y) pour P points ? Il vous
 * restera R points dépensables », then buys it. It only exists for a user who is not sanctioned.
 *
 * <p>The flags per circle and the wallet come from the server at each opening, after each purchase and when the
 * stream announces a circle change ({@link CircleChangeWatcher}). Without a network, the list takes the flags of the
 * profile kept in the session, and nothing can be bought.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 6; owner, 2026-12-01: « Une carte par cercle »): a header card « Points
 * dépensables » (the number, or why nothing can be bought), the complex contents in their own card, then one glass
 * card per circle; the confirmation stays a wave window. The page scrolls as a whole.
 */
public class PurchasesFragment extends Fragment {

    /** What the tab shows: the flags per circle and, if it could be read, the wallet. */
    record State(@NonNull List<modelCirclePurchase> circles, @Nullable modelItemWallet wallet) {
    }

    /**
     * The tab's views, from {@link #onCreateView} to {@link #onDestroyView}.
     */
    @Nullable
    private InflaterPurchaseCircleBinding views;

    /** The last wallet read, for the confirmation question. */
    @Nullable
    private modelItemWallet wallet;

    /**
     * True when this tab is the one that has just announced a circle change, after a purchase: the announcement comes
     * back through the observer, which does not read again a list that has just been read.
     */
    private boolean selfAnnounced;

    @NonNull
    public static PurchasesFragment newInstance() {
        return new PurchasesFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        views = InflaterPurchaseCircleBinding.inflate(inflater, container, false);
        return views.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final Look look = Look.of(view.getContext());
        views.purchaseHeaderCard.setBackground(look.card(false));
        views.complexContentCard.setBackground(look.card(false));
        ActionButton.dress(views.complexContentBuy, WaveWindow.Kind.MAIN);
        showPurchase();
        // a circle change announced after the opening: the list is read again. The first value (that of the opening)
        // is already requested by showPurchase.
        final boolean[] first = {true};
        ProfileViewModel.of(this).circle().observe(getViewLifecycleOwner(), circle -> {
            if (first[0]) {
                first[0] = false;
                return;
            }
            if (selfAnnounced) {
                selfAnnounced = false;
                return;
            }
            load(false);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        views = null;
    }

    private void showPurchase() {
        if (views == null || getActivity() == null) return;
        header(null, false);
        final RecyclerView list = views.purchaseAndItem;
        // one card under the other, the page scrolling as a whole
        list.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false));
        list.setAdapter(new adapterPurchaseCircleUser(requireContext(), null, null, this::onItem));
        load(false);
    }

    /**
     * The header card: the points that can be spent, large; or, in a body text, why nothing can be bought (reading,
     * refused by the status, no answer).
     */
    private void header(@Nullable modelItemWallet wallet, boolean read) {
        if (views == null) return;
        final boolean number = wallet != null && wallet.canBuy();
        final String spendable;
        if (wallet == null) {
            spendable = getString(read ? R.string.purchase_refused_other : R.string.purchase_spendable_reading);
        } else if (!wallet.canBuy()) {
            spendable = getString(lastTier() ? R.string.purchase_refused_circle13 : R.string.purchase_spendable_blocked);
        } else {
            spendable = PointsText.number(getResources(), wallet.spendable());
        }
        TextViewCompat.setTextAppearance(views.purchaseSpendableValue,
                number ? R.style.TextAppearance_T8_V2_Headline : R.style.TextAppearance_T8_V2_Body);
        views.purchaseSpendableValue.setTextColor(Look.of(requireContext()).color(R.color.v2_text));
        views.purchaseSpendableValue.setText(spendable);
    }

    /** Is the account in the 13th circle, where nothing is bought and the points are frozen (HiF UNDERGROUND.md §6.3)? */
    private static boolean lastTier() {
        return com.project_t48.t8.T8Context.session().reports().inLastTier(fonctionUserPreferences.getIdUserCurrent());
    }

    /**
     * Reads the flags and the wallet again, then rebuilds the list.
     *
     * @param announce after a purchase: once the profile's flags are replaced, the « Cercle » tab reads the rights
     *         again
     */
    private void load(boolean announce) {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        if (idUser == null || getContext() == null) return;
        final Context app = requireContext().getApplicationContext();
        final ProfileViewModel model = ProfileViewModel.of(this);
        t8Call.run(() -> {
            final State state = read(app, idUser);
            if (announce) model.circleChanged();
            return result.success(state);
        }, new t8Call.onResult<State>() {
            @Override
            public void onSuccess(State state) {
                show(state);
            }
        });
    }

    /**
     * Reads the state on the server; without an answer, the flags of the profile kept in the session and no wallet.
     * The fresh flags replace those of the profile, and the rights computed by HiF are read again.
     */
    @NonNull
    private static State read(@NonNull Context app, @NonNull String idUser) {
        final clientT7 client = t8Client.get(app);
        final modelUserWs user = T8Context.session().users().await(idUser);
        final result<List<modelCirclePurchase>> circles = client.server().purchasedCircles(idUser);
        if (!circles.successful() || circles.value() == null) {
            final List<modelCirclePurchase> kept = user != null ? user.getModelCirclePurchases() : null;
            return new State(kept != null ? kept : List.of(), null);
        }
        if (user != null) user.setModelCirclePurchases(new ArrayList<>(circles.value()));
        com.project_t48.t8.client.AppAccount.state().refresh(client, idUser);
        final result<modelItemWallet> wallet = client.server().wallet(idUser);
        return new State(circles.value(), wallet.successful() ? wallet.value() : null);
    }

    private void show(@NonNull State state) {
        if (views == null || getContext() == null) return;
        header(state.wallet(), true);
        wallet = state.wallet();
        views.purchaseAndItem.setAdapter(new adapterPurchaseCircleUser(requireContext(), state.circles(), state.wallet(),
                this::onItem));
        complexContent();
    }

    /**
     * The right to create complex contents (events, surveys; HiF APRES-TESTS.md §1): bought once, here, at the price HiF
     * gives with the rights (already divided by the weight of the circle). HiF decides who may buy it.
     */
    private void complexContent() {
        if (views == null) return;
        final modelCircleRights rights = AppAccount.state().rights();
        final boolean owned = rights != null && rights.complexContent();
        final double cost = rights == null ? -1 : rights.cost("complex_content");
        if (owned) {
            views.complexContentLabel.setText(R.string.complex_content_owned);
        } else if (cost < 0) {
            views.complexContentLabel.setText(R.string.complex_content_unknown);
        } else {
            views.complexContentLabel.setText(getString(R.string.complex_content_offer, PointsText.number(getResources(), cost)));
        }
        views.complexContentBuy.setVisibility(owned || cost < 0 ? View.GONE : View.VISIBLE);
        views.complexContentBuy.setOnClickListener(v -> confirmComplexContent(cost));
    }

    /**
     * The tag of the purchases in Logcat (defect D21 of the tests of 2026-11-25: a purchase of the complex contents
     * failed with the generic message, and neither T8 nor HiF had written why). One line per attempt and per answer.
     */
    static final String TAG = "T8Purchase";

    private void confirmComplexContent(double cost) {
        if (getContext() == null) return;
        if (wallet != null && wallet.spendable() < cost) {
            android.util.Log.i(TAG, "contenus complexes : refusé par T8 avant l'appel, prix " + cost
                    + ", dépensable lu " + wallet.spendable());
            toast(PurchaseLabels.refusal("points"));
            return;
        }
        final String message = wallet == null
                ? getString(R.string.complex_content_confirm_short, PointsText.number(getResources(), cost))
                : getString(R.string.complex_content_confirm, PointsText.number(getResources(), cost),
                PointsText.number(getResources(), ItemOffer.leftAfter(wallet, cost)));
        confirmPurchase(message, () -> buyComplexContent(cost), "achat : contenus complexes");
    }

    private void buyComplexContent(double cost) {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        if (idUser == null || getContext() == null) {
            android.util.Log.w(TAG, "contenus complexes : pas d'appel, " + (idUser == null ? "aucun compte" : "écran fermé"));
            return;
        }
        final Context app = requireContext().getApplicationContext();
        android.util.Log.i(TAG, "contenus complexes : achat demandé, prix montré " + cost + ", dépensable lu "
                + (wallet != null ? wallet.spendable() : "inconnu"));
        t8Call.run(() -> t8Client.get(app).server().buyComplexContent(idUser),
                new t8Call.onResult<modelItemWallet>() {
                    @Override
                    public void onSuccess(modelItemWallet left) {
                        android.util.Log.i(TAG, "contenus complexes : achat fait, reste "
                                + (left != null ? left.spendable() : "inconnu"));
                        toast(R.string.complex_content_done);
                        afterPurchase();
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        android.util.Log.w(TAG, "contenus complexes : achat refusé, code « " + reason + " »");
                        toast(PurchaseLabels.complexRefusal(reason));
                        afterPurchase();
                    }
                });
    }

    private void onItem(@NonNull modelCircle circle, @NonNull enumRefCircleCommon item, @NonNull ItemOffer offer) {
        if (getContext() == null) return;
        switch (offer) {
            // HiF also refuses a banished account and an identity entered from another master: « Maître ou déchu »
            // only when the rights say so
            case BLOCKED -> toast(lastTier() ? PurchaseLabels.refusal("circle13")
                    : PurchaseLabels.blocked(AppAccount.state().rights()));
            case SHORT -> toast(PurchaseLabels.refusal("points"));
            case CLOSED -> toast(PurchaseLabels.refusal("circle"));
            case BUY -> confirm(circle, item);
            default -> {
            }
        }
    }

    private void confirm(@NonNull modelCircle circle, @NonNull enumRefCircleCommon item) {
        if (wallet == null) return;
        final double price = circle.getPriceArticle();
        final String message = getString(R.string.purchase_confirm_message, getString(PurchaseLabels.item(item)),
                circle.getName(), PointsText.number(getResources(), price),
                PointsText.number(getResources(), ItemOffer.leftAfter(wallet, price)));
        confirmPurchase(message, () -> buy(circle, item), "achat : " + item.name());
    }

    /** The last word before a purchase: its price and what is left after it, then « Acheter » or « Annuler ». */
    private void confirmPurchase(@NonNull String message, @NonNull Runnable buy, @NonNull String what) {
        final WaveWindow window = WaveWindow.create(requireContext()).title(R.string.purchase_confirm_title)
                .message(message);
        window.action(R.string.purchase_confirm_buy, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            buy.run();
        });
        window.action(R.string.purchase_confirm_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show(what);
    }

    private void buy(@NonNull modelCircle circle, @NonNull enumRefCircleCommon item) {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        if (idUser == null || getContext() == null) return;
        final Context app = requireContext().getApplicationContext();
        final String what = "article " + item.name() + " du cercle " + circle.getIdCircle();
        android.util.Log.i(TAG, what + " : achat demandé, prix montré " + circle.getPriceArticle() + ", dépensable lu "
                + (wallet != null ? wallet.spendable() : "inconnu"));
        t8Call.run(() -> t8Client.get(app).server().buyItem(idUser, circle.getIdCircle(), item),
                new t8Call.onResult<modelItemWallet>() {
                    @Override
                    public void onSuccess(modelItemWallet left) {
                        android.util.Log.i(TAG, what + " : achat fait, reste " + (left != null ? left.spendable() : "inconnu"));
                        toast(R.string.purchase_done);
                        afterPurchase();
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        android.util.Log.w(TAG, what + " : achat refusé, code « " + reason + " »");
                        toast(PurchaseLabels.refusal(reason));
                        afterPurchase();
                    }
                });
    }

    /**
     * Reads the list again, and the « Cercle » tab reads the rights again: an item bought changes what the account
     * can do.
     */
    private void afterPurchase() {
        if (views == null) return;
        selfAnnounced = true;
        load(true);
    }

    private void toast(int text) {
        final Context context = getContext();
        if (context != null) fonctionSnackBarService.make(context, text, Snackbar.LENGTH_LONG).show();
    }
}
