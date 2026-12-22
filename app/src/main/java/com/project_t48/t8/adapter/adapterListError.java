package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

public class adapterListError extends RecyclerView.Adapter {


    private final Context context;
    /**
     * The errors in a stable order: the table that brings them has none, and two successive reads could give two rows
     * the same error.
     */
    @NonNull
    private final ArrayList<String> keys = new ArrayList<>();
    @NonNull
    private final HashMap<String, String> messages = new HashMap<>();

    public adapterListError(Context context) {
        this.context = context;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        // the constructor's context may be null (window without an activity): the parent's is always there
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_extra_new, parent, false);
        return new item(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ((item) holder).createView(position);

    }

    public void addAll(@NonNull Map<String, String> newList) {
        final int before = keys.size();
        for (String key : new TreeSet<>(newList.keySet())) {
            if (messages.put(key, newList.get(key)) == null) keys.add(key);
        }
        // the screen follows the addition: the new rows are announced, the old ones read again
        if (keys.size() > before) notifyItemRangeInserted(before, keys.size() - before);
        if (before > 0) notifyItemRangeChanged(0, before);
    }

    @Override
    public int getItemCount() {
        return keys.size();
    }

    @Nullable
    public Map.Entry<String, String> getItemPosition(int position) {
        if (position < 0 || position >= keys.size()) return null;
        final String key = keys.get(position);
        return new java.util.AbstractMap.SimpleImmutableEntry<>(key, messages.get(key));
    }

    class item extends RecyclerView.ViewHolder {

        TextView title, message;


        public item(@NonNull View view) {
            super(view);
            title = view.findViewById(R.id.idNewExtra);
            message = view.findViewById(R.id.descNewExtra);
            view.findViewById(R.id.dateNewExtra).setVisibility(View.GONE);
        }

        public void createView(int position) {
            Map.Entry<String, String> entry = getItemPosition(position);
            if (entry != null) {

                // the readable name of the step (defect D6), the key itself when it is not one of the sequence
                final int label = com.project_t48.t8.fonction.StartupSteps.label(entry.getKey());
                title.setText(label != 0 ? title.getContext().getString(label) : entry.getKey());
                message.setText(entry.getValue());

            }
        }
    }
}

