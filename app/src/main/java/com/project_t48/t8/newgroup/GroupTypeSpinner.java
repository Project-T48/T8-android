package com.project_t48.t8.newgroup;

import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumTypeGroup;

import java.util.function.Consumer;

/**
 * La liste où l'on choisit le type du nouveau groupe. Ses libellés sont ceux de {@code R.array.spiner_groupe},
 * dans le même ordre que {@link #TYPES} : la position choisie désigne le type.
 */
public final class GroupTypeSpinner {

    /**
     * Les types de groupe, dans l'ordre des libellés de la liste.
     */
    private static final enumTypeGroup[] TYPES = {enumTypeGroup.Public, enumTypeGroup.Protected, enumTypeGroup.Private};

    private GroupTypeSpinner() {
    }

    /**
     * Le type à cette place de la liste ; hors liste, un groupe public.
     */
    @NonNull
    public static enumTypeGroup typeAt(int position) {
        return position >= 0 && position < TYPES.length ? TYPES[position] : enumTypeGroup.Public;
    }

    /**
     * Le nombre de types proposés : celui des libellés de la liste.
     */
    public static int count() {
        return TYPES.length;
    }

    /**
     * Garnit la liste de ses libellés et annonce le type à chaque choix.
     */
    public static void install(@NonNull Spinner spinner, @NonNull Consumer<enumTypeGroup> onChosen) {
        final Context context = spinner.getContext();
        final ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(context, R.array.spiner_groupe, R.layout.item_spiner);
        adapter.setDropDownViewResource(R.layout.item_spiner);
        adapter.setDropDownViewTheme(context.getTheme());

        spinner.setAdapter(adapter);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                onChosen.accept(typeAt(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }
}
