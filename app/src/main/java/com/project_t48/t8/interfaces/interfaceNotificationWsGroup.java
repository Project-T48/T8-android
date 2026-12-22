package com.project_t48.t8.interfaces;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelExtraGroupMessage;
import com.projectt48.T6.model.modelExtraGroupUser;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelUserUpdate;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;

public interface interfaceNotificationWsGroup {
    void notificationWsGroup(@NotNull enumWs wsEnum,
                             @Nullable String idUser,
                             @Nullable String idGroup,
                             @Nullable modelExtraGroupMessage extraGroupMessage,
                             @Nullable modelExtraGroupUser extraGroupUser,
                             @Nullable modelMessageGroup message,
                             @Nullable modelUserUpdate userUpdate,
                             @Nullable modelReportedWsResponse report,
                             @Nullable ArrayList<modelGroup> registeredGroups);

    void disconnectFromAllGroup();

    void displayBubble();

    /**
     * The stream is back after a loss: the groups registered on the old stream have to be registered again.
     */
    default void onStreamRestored() {
    }

    /**
     * The bubble waits for its groups since an end of the stream (bug of 2026-12-07): the next established stream gives
     * them back even when T7 announced no restoration ({@link com.project_t48.t8.bubble.StreamReturn}).
     */
    default boolean waitsForStream() {
        return false;
    }

}
