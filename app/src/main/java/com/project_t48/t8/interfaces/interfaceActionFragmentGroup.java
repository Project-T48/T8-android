package com.project_t48.t8.interfaces;

import androidx.annotation.NonNull;

import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.projectt48.T6.model.modelGroup;

import java.util.ArrayList;

/**
 * The interface Interface action fragment group.
 */
public interface interfaceActionFragmentGroup {

    /**
     * Add group.
     *
     * @param group the group
     */
    void addGroup(modelGroup group);

    void updateGroup(modelGroup group);

    /**
     * Reported group.
     *
     * @param idGroup      the id group
     * @param listModified the list modified
     */
    void ReportedGroup(String idGroup, @NonNull ArrayList<enumRefKeyCommon> listModified);

}
