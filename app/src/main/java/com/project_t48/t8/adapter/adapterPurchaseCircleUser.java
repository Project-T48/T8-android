package com.project_t48.t8.adapter;

import com.project_t48.t8.client.AppAccount;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.AmbianceBar;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.projectt48.T7.account.CircleCard;
import com.projectt48.T7.account.ItemOffer;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.PurchaseLabels;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumRefCircleCommon;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelItemWallet;

import java.util.ArrayList;
import java.util.List;

/**
 * The rows of the « Achats » tab: one per circle, in the order returned by the server (POINTS-V2.md §6).
 *
 * <ul>
 *   <li>a circle not reached yet shows the progress of the points towards its entry threshold and what it
 *       unlocks;</li>
 *   <li>a circle reached (the circle held and those below) shows its items: a check if the item is already
 *       bought, otherwise its price and the share of what can be spent in that price. Touching an item not bought
 *       hands
 *       over to the screen ({@link OnItemTap}), which asks for confirmation then buys.</li>
 * </ul>
 *
 * <p>The purchase rules are the server's: the adapter only displays the flags and the wallet it returned. The old
 * calculation of cumulated prices (each circle's threshold plus the price of the items of the previous circles) no
 * longer exists.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 6; owner, 2026-12-01: « Une carte par cercle »): one glass card per
 * circle, its name in a pill, the way to its entry as a bar of the ambiance; an item to buy has its price in a
 * micro-card and « Acheter », an item bought the check of the ambiance, an item that cannot be bought now is pale
 * with a lock.
 */
public class adapterPurchaseCircleUser extends RecyclerView.Adapter<adapterPurchaseCircleUser.CircleRow> {

    /**
     * What the screen does with a touched item: confirm then buy, or say why it cannot be bought.
     */
    public interface OnItemTap {
        void onItem(@NonNull modelCircle circle, @NonNull enumRefCircleCommon item, @NonNull ItemOffer offer);
    }

    private final Context context;
    /** The flags per circle, read once: the number of rows and their content come from the same list. */
    @NonNull
    private final ArrayList<modelCirclePurchase> circles = new ArrayList<>();
    /** What can be spent; {@code null} as long as the server has not returned it. */
    @Nullable
    private final modelItemWallet wallet;
    @NonNull
    private final OnItemTap onItemTap;
    /** The circles received at startup, read once rather than at each row. */
    @NonNull
    private final List<modelCircle> known = AppAccount.state().circles();
    /** The rights HiF computed for the account (its rewards, its items now); {@code null} while not read. */
    @Nullable
    private final modelCircleRights rights = AppAccount.state().rights();

    public adapterPurchaseCircleUser(@NonNull Context context, @Nullable List<modelCirclePurchase> circles,
                                     @Nullable modelItemWallet wallet, @NonNull OnItemTap onItemTap) {
        this.context = context;
        if (circles != null) this.circles.addAll(circles);
        this.wallet = wallet;
        this.onItemTap = onItemTap;
    }

    @Override
    public int getItemCount() {
        return circles.size();
    }

    @Nullable
    public modelCirclePurchase getItem(int position) {
        return position >= 0 && position < circles.size() ? circles.get(position) : null;
    }

    /** The circle received at startup that carries this identifier, {@code null} if it is unknown. */
    @Nullable
    private modelCircle circleOf(@Nullable String idCircle) {
        if (idCircle == null) return null;
        for (modelCircle circle : known) {
            if (idCircle.equals(circle.getIdCircle())) return circle;
        }
        return null;
    }

    /** The account's points: the wallet's if it is known, fresher than those kept at startup. */
    private double points() {
        if (wallet != null) return wallet.points();
        return AppAccount.state().points();
    }

    @NonNull
    @Override
    public CircleRow onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        final CircleRow row = new CircleRow(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_purchase_circle, parent, false));
        final Look look = Look.of(parent.getContext());
        row.itemView.setBackground(look.card(false));
        row.title.setBackground(look.chip());
        AmbianceBar.dress(row.progress);
        return row;
    }

    @Override
    public void onBindViewHolder(@NonNull CircleRow holder, int position) {
        final modelCirclePurchase flags = getItem(position);
        final modelCircle circle = flags != null ? circleOf(flags.getIdCircle()) : null;

        // a recycled row does not start again from the default state
        holder.progress.setVisibility(View.GONE);
        holder.rewards.setVisibility(View.GONE);
        holder.items.setVisibility(View.GONE);
        if (circle == null) {
            holder.title.setText("");
            return;
        }
        holder.title.setText(circle.getName());

        // the rules of HiF, in T7 (POINTS-V2.md §4–6; owner, 2026-12-06): a circle below 0 is not reached with points
        // and sells nothing, a circle reached shows its items, one ahead its way and what it would add
        switch (CircleCard.of(flags, circle, earlier(position))) {
            case ITEMS -> {
                holder.items.setVisibility(View.VISIBLE);
                holder.items.setAdapter(new ItemsAdapter(context, circle, flags, wallet, rights, onItemTap));
            }
            case FALLEN -> {
                holder.rewards.setVisibility(View.VISIBLE);
                holder.rewards.setText(R.string.purchase_circle_fallen);
            }
            case MASTERS -> {
                holder.rewards.setVisibility(View.VISIBLE);
                holder.rewards.setText(R.string.purchase_circle_masters);
            }
            case AHEAD -> ahead(holder, circle, position);
        }
    }

    /**
     * A circle not reached yet: the way of the points to its threshold, then the rewards it would add to those the
     * account has (the catalogue gives each circle its rewards accumulated with those below: listing them all named
     * again what the account already has).
     */
    private void ahead(@NonNull CircleRow holder, @NonNull modelCircle circle, int position) {
        holder.progress.setVisibility(View.VISIBLE);
        holder.progress.setMax(100);
        holder.progress.setProgress(ItemOffer.percent(points(), circle.getPointEntry()));

        final List<String> added = CircleCard.newRewards(circle.getNewReward(), rewardsBefore(position), rights);
        // the header, then one line per right the circle adds; a right the application cannot name adds nothing
        final StringBuilder text = new StringBuilder();
        for (String reward : added) {
            final int label = PurchaseLabels.reward(reward);
            if (label != 0) text.append('\n').append(context.getString(label));
        }
        if (text.length() == 0) return;
        holder.rewards.setVisibility(View.VISIBLE);
        holder.rewards.setText(context.getString(R.string.purchase_reward_header) + text);
    }

    /** The circles of the rows before this one, in HiF's order; {@code null} for one the catalogue does not know. */
    @NonNull
    private List<modelCircle> earlier(int position) {
        final List<modelCircle> before = new ArrayList<>();
        for (int i = 0; i < position && i < circles.size(); i++) before.add(circleOf(circles.get(i).getIdCircle()));
        return before;
    }

    /** The accumulated rewards of the circle of the row before, {@code null} for the first or an unknown one. */
    @Nullable
    private List<String> rewardsBefore(int position) {
        if (position <= 0) return null;
        final modelCircle before = circleOf(circles.get(position - 1).getIdCircle());
        return before == null ? null : before.getNewReward();
    }

    static class CircleRow extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView rewards;
        final ProgressBar progress;
        final RecyclerView items;

        CircleRow(@NonNull View view) {
            super(view);
            title = view.findViewById(R.id.circlePurchase);
            rewards = view.findViewById(R.id.info_newReward_circlePurchase);
            progress = view.findViewById(R.id.progress_purchase_circle);
            items = view.findViewById(R.id.recyclerView_purchase_circle);
            // the layout manager never changes: it is set once, before any adapter
            items.setLayoutManager(new LinearLayoutManager(view.getContext(), LinearLayoutManager.VERTICAL, false));
        }
    }

    /**
     * The items of a circle reached.
     */
    static class ItemsAdapter extends RecyclerView.Adapter<ItemRow> {
        /** The opacity of an item that cannot be bought now, as a disabled control. */
        static final float PALE = 0.5f;
        private final Context context;
        private final modelCircle circle;
        private final modelCirclePurchase flags;
        @Nullable
        private final modelItemWallet wallet;
        /** What the account has now for each item, to say when a purchase here would add nothing. */
        @Nullable
        private final modelCircleRights rights;
        private final OnItemTap onItemTap;
        /** The server may announce more items than the application names. */
        private final enumRefCircleCommon[] items;

        ItemsAdapter(@NonNull Context context, @NonNull modelCircle circle, @NonNull modelCirclePurchase flags,
                     @Nullable modelItemWallet wallet, @Nullable modelCircleRights rights,
                     @NonNull OnItemTap onItemTap) {
            this.context = context;
            this.circle = circle;
            this.flags = flags;
            this.wallet = wallet;
            this.rights = rights;
            this.onItemTap = onItemTap;
            this.items = PurchaseLabels.items(circle.getNbItemCircle());
        }

        @NonNull
        @Override
        public ItemRow onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            final ItemRow row = new ItemRow(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_recycler_view_no_purchase, parent, false));
            final Look look = Look.of(parent.getContext());
            row.price.setBackground(look.micro(true));
            ActionButton.dress(row.buy, WaveWindow.Kind.MAIN);
            AmbianceBar.dress(row.progress);
            row.done.setImageTintList(ColorStateList.valueOf(look.ambiance().accent()));
            row.lock.setImageTintList(ColorStateList.valueOf(look.color(R.color.v2_text_secondary)));
            return row;
        }

        @Override
        public void onBindViewHolder(@NonNull ItemRow holder, int position) {
            final enumRefCircleCommon item = items[position];
            final double price = circle.getPriceArticle();
            // a circle below 0 (the fallen, the Masters) sells nothing, as HiF refuses there (owner, 2026-12-01)
            final ItemOffer offer = ItemOffer.of(ItemOffer.owned(flags, item), circle.getPointEntry(), wallet,
                    price);
            final String name = context.getString(PurchaseLabels.item(item));

            // what the item gives in this circle: an item bought here gives this circle's value (POINTS-V2.md §6)
            holder.title.setText(context.getString(R.string.purchase_item_with_value, name, valueText(item)));
            holder.itemView.setOnClickListener(null);
            holder.itemView.setClickable(false);
            holder.buy.setOnClickListener(null);
            final boolean owned = offer == ItemOffer.OWNED;
            final boolean locked = offer == ItemOffer.SHORT || offer == ItemOffer.BLOCKED
                    || offer == ItemOffer.CLOSED;
            holder.done.setVisibility(owned ? View.VISIBLE : View.GONE);
            // a circle that sells nothing has no price to show
            holder.price.setVisibility(owned || offer == ItemOffer.CLOSED ? View.GONE : View.VISIBLE);
            holder.price.setText(PointsText.format(context.getResources(), (float) price));
            holder.buy.setVisibility(offer == ItemOffer.BUY ? View.VISIBLE : View.GONE);
            holder.lock.setVisibility(locked ? View.VISIBLE : View.GONE);
            // already as much or more now: it may still be bought, it only counts if the account goes down
            holder.note.setVisibility(!owned && offer != ItemOffer.CLOSED
                    && ItemOffer.covered(false, circle, rights, item) ? View.VISIBLE : View.GONE);
            // the part of the price that can be spent, while there is something to buy and the wallet is known
            final boolean measured = !owned && offer != ItemOffer.CLOSED && wallet != null;
            holder.progress.setVisibility(measured ? View.VISIBLE : View.GONE);
            if (measured) {
                holder.progress.setMax(100);
                holder.progress.setProgress(ItemOffer.percent(wallet.spendable(), price));
            }
            // not buyable now (or not known yet): pale, as a disabled control
            final float alpha = owned || offer == ItemOffer.BUY ? 1f : PALE;
            holder.title.setAlpha(alpha);
            holder.price.setAlpha(alpha);
            holder.lock.setAlpha(alpha);
            if (offer == ItemOffer.BUY) {
                holder.buy.setOnClickListener(v -> onItemTap.onItem(circle, item, offer));
                holder.itemView.setOnClickListener(v -> onItemTap.onItem(circle, item, offer));
            } else if (locked) {
                // a touch says why it cannot be bought (points short, status, a circle that sells nothing)
                holder.itemView.setOnClickListener(v -> onItemTap.onItem(circle, item, offer));
            }
        }

        @Override
        public int getItemCount() {
            return items.length;
        }

        /** What the item gives in this circle, with its unit. */
        @NonNull
        private String valueText(@NonNull enumRefCircleCommon item) {
            final long value = Math.max(0, ItemOffer.valueIn(circle, item));
            return switch (item) {
                case timeDisplay -> PurchaseLabels.hours(value);
                case sizeExtraUser -> context.getString(R.string.purchase_item_megabytes, String.valueOf(value));
                default -> String.valueOf(value);
            };
        }
    }

    static class ItemRow extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView price;
        final Button buy;
        final ImageView done;
        final ImageView lock;
        final ProgressBar progress;
        final TextView note;

        ItemRow(@NonNull View view) {
            super(view);
            title = view.findViewById(R.id.text_item_circle_purchase);
            price = view.findViewById(R.id.purchase_item_price);
            buy = view.findViewById(R.id.purchase_item_buy);
            done = view.findViewById(R.id.status_ok_item_circle_purchase);
            lock = view.findViewById(R.id.purchase_item_lock);
            progress = view.findViewById(R.id.purchase_item_progress);
            note = view.findViewById(R.id.purchase_item_note);
        }
    }
}
