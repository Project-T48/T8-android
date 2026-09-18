package com.project_t48.t8.adapterFragment;

import android.view.View;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;

public class adapterFragmentProgressView extends RecyclerView.ViewHolder {
    public final ProgressBar progressBar;

    public adapterFragmentProgressView(@NonNull View v) {
        super(v);
        progressBar = v.findViewById(R.id.progressBar1);
    }
}
