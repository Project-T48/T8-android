package com.project_t48.t8.otp;

import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * A one-time code typed in separate boxes (six digits by default): the focus moves on when a box is full and back
 * on an erase in an empty box, and {@link #onComplete(Consumer)} hears the whole code once. A pasted code, or a
 * character typed into a full box, is spread over this box and the next ones (see {@link OtpSplit}).
 */
public class OtpCodeView extends LinearLayout {

    private final List<EditText> fields = new ArrayList<>();
    private int numberOfFields = 6;
    private int charsPerCase = 1;
    private boolean acceptAllCharacters = false;
    private int totalCapacity = 6;

    private Consumer<String> onCompleteCallback;
    private String lastNotifiedValue = null;
    private boolean isUpdatingProgrammatically = false;

    public OtpCodeView(Context context) {
        super(context);
        init();
    }

    public OtpCodeView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public OtpCodeView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        configure(numberOfFields, charsPerCase, acceptAllCharacters);
    }

    /**
     * Configure le nombre de cases, de caractères par case et le type de caractères acceptés.
     */
    public void configure(int numberOfFields, int charsPerCase, boolean acceptAllCharacters) {
        this.numberOfFields = Math.max(1, numberOfFields);
        this.charsPerCase = Math.max(1, charsPerCase);
        this.acceptAllCharacters = acceptAllCharacters;
        this.totalCapacity = this.numberOfFields * this.charsPerCase;

        removeAllViews();
        fields.clear();

        for (int i = 0; i < this.numberOfFields; i++) {
            EditText editText = createEditText(i);
            fields.add(editText);
            addView(editText);
        }
    }

    private EditText createEditText(int index) {
        EditText editText = new EditText(getContext());
        
        // Paramètres de mise en page (poids égal pour chaque case et marges)
        LayoutParams params = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        params.setMargins(8, 0, 8, 0);
        editText.setLayoutParams(params);

        editText.setGravity(Gravity.CENTER);
        editText.setMaxLines(1);
        // no length filter: it would cut a pasted code down to its first digit; what overflows a box is spread
        // over the next ones by handleValueChange

        if (acceptAllCharacters) {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        } else {
            editText.setInputType(InputType.TYPE_CLASS_NUMBER);
        }

        // Écouteur de changement de texte
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                handleValueChange(s != null ? s.toString() : "", index);
            }
        });

        // Gestion de la touche Retour (Backspace) pour reculer si le champ est vide
        editText.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DEL) {
                if (editText.getText().length() == 0 && index > 0) {
                    fields.get(index - 1).setText("");
                    fields.get(index - 1).requestFocus();
                    fields.get(index - 1).setSelection(fields.get(index - 1).getText().length());
                    return true;
                }
            }
            return false;
        });

        return editText;
    }

    private void handleValueChange(String value, int index) {
        if (isUpdatingProgrammatically) {
            return;
        }

        if (value.length() > charsPerCase) {
            spreadFrom(index, value);
            return;
        }

        if (!value.isEmpty()) {
            if (!acceptAllCharacters && !value.matches("\\d+")) {
                isUpdatingProgrammatically = true;
                fields.get(index).setText("");
                isUpdatingProgrammatically = false;
                return;
            }

            // Avancer au champ suivant si la taille max de la case est atteinte
            if (value.length() >= charsPerCase && index < fields.size() - 1) {
                EditText nextField = fields.get(index + 1);
                nextField.requestFocus();
                nextField.setSelection(nextField.getText().length());
            }
        }

        checkAndTriggerCompletion();
    }

    /** A pasted code, or a character typed into a full box: this box and the next ones take it in turn. */
    private void spreadFrom(int index, String value) {
        final List<String> parts = OtpSplit.spread(OtpSplit.accepted(value, acceptAllCharacters),
                fields.size() - index, charsPerCase);
        isUpdatingProgrammatically = true;
        try {
            fields.get(index).setText(parts.isEmpty() ? "" : parts.get(0));
            for (int i = 1; i < parts.size(); i++) {
                fields.get(index + i).setText(parts.get(i));
            }
        } finally {
            isUpdatingProgrammatically = false;
        }
        // the box after the last one written, or the last box
        final EditText next = fields.get(Math.min(index + parts.size(), fields.size() - 1));
        next.requestFocus();
        next.setSelection(next.getText().length());
        checkAndTriggerCompletion();
    }

    private void checkAndTriggerCompletion() {
        String currentValue = getValue();
        if (currentValue.length() == totalCapacity) {
            if (!Objects.equals(currentValue, lastNotifiedValue)) {
                lastNotifiedValue = currentValue;
                if (onCompleteCallback != null) {
                    onCompleteCallback.accept(currentValue);
                }
            }
        } else {
            lastNotifiedValue = null;
        }
    }

    // --- API Publique ---

    public String getValue() {
        StringBuilder sb = new StringBuilder();
        for (EditText field : fields) {
            Editable text = field.getText();
            if (text != null) {
                sb.append(text.toString());
            }
        }
        return sb.toString();
    }

    public OtpCodeView setValue(String value) {
        isUpdatingProgrammatically = true;
        try {
            clearFieldsOnly();
            if (value != null && !value.isEmpty()) {
                int textIndex = 0;
                int fieldIndex = 0;
                while (textIndex < value.length() && fieldIndex < fields.size()) {
                    int endIndex = Math.min(textIndex + charsPerCase, value.length());
                    String chunk = value.substring(textIndex, endIndex);
                    fields.get(fieldIndex).setText(chunk);
                    textIndex = endIndex;
                    fieldIndex++;
                }
            }
        } finally {
            isUpdatingProgrammatically = false;
        }
        checkAndTriggerCompletion();
        return this;
    }

    public OtpCodeView clear() {
        isUpdatingProgrammatically = true;
        try {
            clearFieldsOnly();
        } finally {
            isUpdatingProgrammatically = false;
        }
        lastNotifiedValue = null;
        if (!fields.isEmpty()) {
            fields.get(0).requestFocus();
        }
        return this;
    }

    private void clearFieldsOnly() {
        for (EditText field : fields) {
            field.getText().clear();
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        for (EditText field : fields) {
            field.setEnabled(enabled);
        }
    }

    public OtpCodeView onComplete(Consumer<String> callback) {
        this.onCompleteCallback = callback;
        return this;
    }

    public OtpCodeView focus() {
        if (!fields.isEmpty()) {
            fields.get(0).requestFocus();
        }
        return this;
    }
}