package com.project_t48.t8.fonction;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumGroupContent;

import java.util.EnumSet;
import java.util.Set;

/**
 * The contents the HiF switched off for everyone (HiF beta-32, owner 2026-11-14; T7 {@code server().disabledContents()}),
 * read at each start and kept for the next one. The contents of a group already come switched off in its
 * {@code forbiddenContent}; this is for what lives outside a group: the map ({@code location}) and what leads to it.
 * Nothing known yet means everything offered, as on a HiF older than beta-32; HiF refuses anyway what it switched off.
 */
public final class InstanceContents {

    /** HiF's refusal of a map route while the map is switched off. */
    public static final String REASON_DISABLED = "disabled";

    private static final String FILE = "hif_instance";
    private static final String KEY = "disabledContent";

    private static volatile EnumSet<enumGroupContent> disabled;

    private InstanceContents() {
    }

    /** Keeps what the HiF switched off, for this run and the next starts. */
    public static void remember(@NonNull Context context, @NonNull Set<enumGroupContent> off) {
        final EnumSet<enumGroupContent> kept = EnumSet.noneOf(enumGroupContent.class);
        kept.addAll(off);
        disabled = kept;
        prefs(context).edit().putString(KEY, enumGroupContent.join(kept)).apply();
    }

    /** Does the HiF offer this kind of content? */
    public static boolean offers(@NonNull Context context, @NonNull enumGroupContent kind) {
        return !load(context).contains(kind);
    }

    /** Does the HiF offer the map: the places of the groups, « autour de moi », the map itself? */
    public static boolean mapOffered(@NonNull Context context) {
        return offers(context, enumGroupContent.location);
    }

    @NonNull
    private static EnumSet<enumGroupContent> load(@NonNull Context context) {
        EnumSet<enumGroupContent> known = disabled;
        if (known == null) {
            known = parse(prefs(context).getString(KEY, ""));
            disabled = known;
        }
        return known;
    }

    /** The kinds of a comma-separated list; a name this version does not know is skipped. */
    @NonNull
    static EnumSet<enumGroupContent> parse(@Nullable String names) {
        final EnumSet<enumGroupContent> kinds = EnumSet.noneOf(enumGroupContent.class);
        if (names == null) return kinds;
        for (String name : names.split(",")) {
            final enumGroupContent kind = enumGroupContent.of(name);
            if (kind != null) kinds.add(kind);
        }
        return kinds;
    }

    @NonNull
    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
