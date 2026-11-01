package com.project_t48.t8.interfaces;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelUserUpdate;

/**
 * The interface Interface update activity.
 */
public interface interfaceUpdateActivity extends interfaceNotifyCircleUserChange {

    /**
     * Update user in app.
     *
     * @param userUpdate the user update
     */
    void updateUserInApp(modelUserUpdate userUpdate);

    /**
     * Check service global.
     *
     * @param error the error
     */
    void checkServiceGlobal(enumWs error);
}
