package com.project_t48.t8.interfaces;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelUserUpdate;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface interfaceNotificationWs {

    void notificationWs(@NotNull enumWs wsEnum, @Nullable modelReportedWsResponse report, @Nullable modelUserUpdate update);

}
