/*
 * Decompiled with CFR 0.150.
 *
 * Could not load the following classes:
 *  android.content.Context
 *  android.graphics.Rect
 *  android.text.Spannable
 *  android.text.SpannableString
 *  android.text.Spanned
 *  android.text.TextUtils
 *  android.text.method.TransformationMethod
 *  android.view.View
 *  kotlin.Metadata
 *  kotlin.jvm.internal.Intrinsics
 *  org.jetbrains.annotations.NotNull
 *  org.jetbrains.annotations.Nullable
 */
package com.project_t48.t8.fonction;

import android.content.Context;
import android.graphics.Rect;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.method.TransformationMethod;
import android.view.View;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public final class fonctionCapsSpannedTransformation
        implements TransformationMethod {
    @Nullable
    private final Locale locale;

    public fonctionCapsSpannedTransformation(@NotNull Context context) {
        this.locale = context.getResources().getConfiguration().locale;
    }

    @Nullable
    public CharSequence getTransformation(@Nullable CharSequence source, @NotNull View view) {
        if (source == null) {
            return null;
        }
        String string = ((Object) source).toString();
        Locale locale = this.locale;
        if (locale == null) {
            locale = Locale.getDefault();
        }
        String string2 = string.toUpperCase(locale);
        if (source instanceof Spanned) {
            SpannableString spannable = new SpannableString(string2);
            TextUtils.copySpansFrom((Spanned) source, 0, source.length(), null, spannable, 0);
            return spannable;
        }
        return string2;
    }

    public void onFocusChanged(@NotNull View view, @NotNull CharSequence sourceText, boolean focused, int direction, @Nullable Rect previouslyFocusedRect) {
    }
}
