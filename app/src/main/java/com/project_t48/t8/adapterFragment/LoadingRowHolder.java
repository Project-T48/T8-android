package com.project_t48.t8.adapterFragment;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;

/**
 * La ligne d'attente d'un rechargement : la barre est indéterminée dès son layout, il n'y a rien à lier. UI v2 part 5:
 * the waiting circle turns in the ambiance, as everywhere else.
 */
public class LoadingRowHolder extends RecyclerView.ViewHolder {

    public LoadingRowHolder(@NonNull View v) {
        super(v);
        final ProgressBar progress = v.findViewById(R.id.progressBar1);
        progress.setIndeterminateTintList(ColorStateList.valueOf(Look.of(v.getContext()).ambiance().accent()));
    }
}
