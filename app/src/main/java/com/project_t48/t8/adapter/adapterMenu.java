package com.project_t48.t8.adapter;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.model.modelMenu;

import org.jetbrains.annotations.NotNull;

/**
 * The type Adapter menu.
 */
public class adapterMenu extends ArrayAdapter<modelMenu> {

    /**
     * The M context.
     */
    Context mContext;
    /**
     * The Layout resource id.
     */
    int layoutResourceId;
    /**
     * The Item menu.
     */
    modelMenu[] itemMenu;

    /**
     * Instantiates a new Adapter menu.
     *
     * @param mContext         the m context
     * @param layoutResourceId the layout resource id
     * @param itemMenu         the item menu
     */
    public adapterMenu(@NonNull Context mContext, int layoutResourceId, @NonNull modelMenu[] itemMenu) {

        super(mContext, layoutResourceId, itemMenu);
        this.layoutResourceId = layoutResourceId;
        this.mContext = mContext;
        this.itemMenu = itemMenu;
    }

    /**
     * Add.
     *
     * @param object the object
     */
    @Override
    public void add(@Nullable modelMenu object) {
        super.add(object);
    }

    /**
     * Gets view.
     *
     * @param position    the position
     * @param convertView the convert view
     * @param parent      the parent
     * @return the view
     */
    @NotNull
    @SuppressLint("ViewHolder")
    @Override
    public View getView(int position, View convertView, @NotNull ViewGroup parent) {

        View listItem;

        LayoutInflater inflater = ((Activity) mContext).getLayoutInflater();
        listItem = inflater.inflate(layoutResourceId, parent, false);

        ImageView imageViewIcon = listItem.findViewById(R.id.imageItemMenu);
        TextView textViewName = listItem.findViewById(R.id.itemMenulabel);

        modelMenu folder = itemMenu[position];

        imageViewIcon.setImageDrawable(folder.getIcon());
        textViewName.setText(folder.getName());

        return listItem;
    }
}

