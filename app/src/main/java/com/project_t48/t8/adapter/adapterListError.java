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
import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class adapterListError extends RecyclerView.Adapter {


    private final Context context;
    @Nullable
    private ConcurrentHashMap<String, String> errorMap = null;

    public adapterListError(Context context) {
        this.context = context;
        errorMap = new ConcurrentHashMap<>();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(context).inflate(R.layout.item_extra_new, parent, false);
        return new item(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ((item) holder).createView(position);

    }

    public void addAll(@NonNull ConcurrentHashMap<String, String> newList) {
        errorMap.putAll(newList);
    }

    @Override
    public int getItemCount() {
        return errorMap.size();
    }

    @Nullable
    public Map.Entry<String, String> getItemPosition(int position) {
        Map.Entry<String, String> entry = null;
        int i = 0;
        for (Map.Entry<String, String> value : errorMap.entrySet()) {
            if (position == i) {
                entry = value;
                break;
            }
            i++;
        }
        return entry;
    }

    class item extends RecyclerView.ViewHolder {

        TextView title, message;


        public item(@NonNull View view) {
            super(view);
            title = view.findViewById(R.id.idNewExtra);
            message = view.findViewById(R.id.descNewExtra);
            view.findViewById(R.id.dateNewExtra).setVisibility(View.GONE);

            fonctionUserPreferences.ApplyThemeForView(title, -1);
            fonctionUserPreferences.ApplyThemeForView(message, -1);
            fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.layoutItemExtraNew), -1);
        }

        public void createView(int position) {
            Map.Entry<String, String> entry = getItemPosition(position);
            if (entry != null) {

                title.setText(entry.getKey());
                message.setText(entry.getValue());

            }
        }
    }
}

