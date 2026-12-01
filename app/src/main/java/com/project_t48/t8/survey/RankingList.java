package com.project_t48.t8.survey;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.projectt48.T6.enums.enumSurveyQuestionType;
import com.projectt48.T6.model.modelSurveyAnswer;
import com.projectt48.T6.model.modelSurveyQuestion;

import java.util.List;

/**
 * The options of a ranking to put in order (HiF INTERFACE-V2-PARTIES.md, part 8; owner, 2026-12-01: « Glisser pour
 * classer »): a micro-card per option with its place and a handle to drag; a long press drags too. The small arrows
 * stay, for TalkBack and for who does not drag. The order is the answer's choices, kept at each move.
 */
final class RankingList {

    /** A button that can do nothing more, as elsewhere. */
    private static final float DISABLED_ALPHA = 0.3f;

    private RankingList() {
    }

    /** The list of {@code question}'s options in the order of {@code answer}, which it keeps up to date. */
    @NonNull
    static RecyclerView of(@NonNull Context context, @NonNull modelSurveyQuestion question,
                           @NonNull modelSurveyAnswer answer) {
        final RecyclerView list = new RecyclerView(context);
        list.setLayoutManager(new LinearLayoutManager(context));
        // inside the page that scrolls: the list grows with its options and lets the page scroll
        list.setNestedScrollingEnabled(false);
        list.setOverScrollMode(View.OVER_SCROLL_NEVER);
        final Adapter adapter = new Adapter(question, answer);
        list.setAdapter(adapter);
        final ItemTouchHelper helper = new ItemTouchHelper(new Dragging(adapter));
        helper.attachToRecyclerView(list);
        adapter.helper = helper;
        return list;
    }

    private static final class Holder extends RecyclerView.ViewHolder {

        final TextView label;
        final ImageButton up;
        final ImageButton down;
        final View handle;

        Holder(@NonNull View row) {
            super(row);
            label = row.findViewById(R.id.survey_option_label);
            up = row.findViewById(R.id.survey_option_up);
            down = row.findViewById(R.id.survey_option_down);
            handle = row.findViewById(R.id.survey_option_handle);
        }
    }

    private static final class Adapter extends RecyclerView.Adapter<Holder> {

        private final modelSurveyQuestion question;
        private final modelSurveyAnswer answer;
        ItemTouchHelper helper;

        Adapter(@NonNull modelSurveyQuestion question, @NonNull modelSurveyAnswer answer) {
            this.question = question;
            this.answer = answer;
        }

        @NonNull
        @Override
        @SuppressLint("ClickableViewAccessibility")
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            final View row = OptionRow.inflate(parent, R.layout.item_survey_option);
            final RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = parent.getResources().getDimensionPixelSize(R.dimen.v2_space_xs);
            row.setLayoutParams(params);
            OptionRow.mark(row, enumSurveyQuestionType.ranking, 1);
            row.setBackground(Look.of(parent.getContext()).micro(false));
            final Holder holder = new Holder(row);
            final ColorStateList ink = ColorStateList.valueOf(Look.of(parent.getContext()).color(R.color.v2_text));
            for (ImageButton arrow : new ImageButton[]{holder.up, holder.down}) {
                arrow.setVisibility(View.VISIBLE);
                arrow.setImageTintList(ink);
            }
            ((android.widget.ImageView) holder.handle).setImageTintList(ink);
            holder.handle.setVisibility(View.VISIBLE);
            holder.up.setOnClickListener(v -> step(holder, -1));
            holder.down.setOnClickListener(v -> step(holder, 1));
            // the handle starts the drag at once; the row itself after a long press
            holder.handle.setOnTouchListener((v, event) -> {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN && helper != null) helper.startDrag(holder);
                return false;
            });
            return holder;
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            final List<Integer> order = answer.getChoices();
            final int option = order.get(position);
            final String label = question.getOptions().get(option);
            holder.label.setText(label);
            OptionRow.place(holder.itemView, position + 1);
            holder.itemView.setContentDescription(holder.itemView.getContext().getString(R.string.survey_option_ranked,
                    label, position + 1, order.size()));
            enable(holder.up, position > 0);
            enable(holder.down, position < order.size() - 1);
        }

        @Override
        public int getItemCount() {
            return answer.getChoices().size();
        }

        private static void enable(@NonNull ImageButton arrow, boolean enabled) {
            arrow.setEnabled(enabled);
            arrow.setAlpha(enabled ? 1f : DISABLED_ALPHA);
        }

        /** One place up or down with the arrows; the places shown follow. */
        private void step(@NonNull Holder holder, int delta) {
            final int from = holder.getBindingAdapterPosition();
            if (from == RecyclerView.NO_POSITION) return;
            final int to = from + delta;
            if (to < 0 || to >= getItemCount()) return;
            move(from, to);
            renumber();
        }

        void move(int from, int to) {
            answer.setChoices(SurveyRules.moved(answer.getChoices(), from, to - from));
            notifyItemMoved(from, to);
        }

        void renumber() {
            notifyItemRangeChanged(0, getItemCount());
        }
    }

    /** Dragging up and down, never sideways; the row held is bordered by the ambiance. */
    private static final class Dragging extends ItemTouchHelper.SimpleCallback {

        private final Adapter adapter;

        Dragging(@NonNull Adapter adapter) {
            super(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0);
            this.adapter = adapter;
        }

        @Override
        public boolean onMove(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder dragged,
                              @NonNull RecyclerView.ViewHolder target) {
            final int from = dragged.getBindingAdapterPosition();
            final int to = target.getBindingAdapterPosition();
            if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false;
            adapter.move(from, to);
            return true;
        }

        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder holder, int direction) {
            // no swipe
        }

        @Override
        public void onSelectedChanged(RecyclerView.ViewHolder holder, int state) {
            super.onSelectedChanged(holder, state);
            if (holder != null && state == ItemTouchHelper.ACTION_STATE_DRAG) {
                holder.itemView.setBackground(Look.of(holder.itemView.getContext()).action(WaveWindow.Kind.MAIN));
            }
        }

        @Override
        public void clearView(@NonNull RecyclerView list, @NonNull RecyclerView.ViewHolder holder) {
            super.clearView(list, holder);
            holder.itemView.setBackground(Look.of(holder.itemView.getContext()).micro(false));
            // the places shown follow once the row is dropped, not during the drag
            list.post(adapter::renumber);
        }
    }
}
