package com.project_t48.t8.alerts;

import androidx.annotation.NonNull;

/**
 * A page of the Alerts section declines its kind, or takes it back ({@code enumSetting.declinedAlert}).
 *
 * @param type     the name of the {@code enumAlertType}
 * @param declined {@code true} when the person no longer wants this kind
 */
public record AlertChoice(@NonNull String type, boolean declined) {
}
