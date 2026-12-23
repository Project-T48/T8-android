package com.project_t48.t8.exclusion;

import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.ServerLimits;

import java.util.function.Consumer;

/** Before a ban: whom, and why if one wishes to say it (HiF BANNISSEMENTS.md, owner 2026-12-23: optional). */
public final class ExclusionReason {

    private ExclusionReason() {
    }

    /** @param banned what was written, maybe empty; not called when the window is left */
    public static void ask(@NonNull Context context, @NonNull String name, @NonNull Consumer<String> banned) {
        final WaveWindow window = WaveWindow.create(context).title(R.string.exclusion_ask_title)
                .message(context.getString(R.string.exclusion_ask_message, name));
        final EditText reason = window.field(R.string.exclusion_ask_hint, null,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        reason.setFilters(new InputFilter[]{new InputFilter.LengthFilter(ServerLimits.current().exclusionReason())});
        window.action(R.string.exclusion_ask_confirm, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            dialog.dismiss();
            banned.accept(reason.getText() == null ? "" : reason.getText().toString().strip());
        });
        window.action(R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("bannissement");
    }
}
