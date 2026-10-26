package com.project_t48.t8.adapterFragment;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/**
 * La ligne d'attente d'un rechargement : la barre est indéterminée dès son layout, il n'y a rien à lier.
 */
public class adapterFragmentProgressView extends RecyclerView.ViewHolder {

    public adapterFragmentProgressView(@NonNull View v) {
        super(v);
    }
}
