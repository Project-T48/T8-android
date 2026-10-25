package com.project_t48.t8.model;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.Serializable;

public class modelPublicInfo implements Serializable {

    public static final int User = 0;
    public static final int Group = 1;
    public static final int Message = 2;
    public static final int UserGroup = 3;
    @NonNull
    private modelUserWs userWs = new modelUserWs(), userInfo = new modelUserWs();
    @Nullable
    private modelMessageGroup messageGroup = new modelMessageGroup();
    @Nullable
    private modelGroup group = new modelGroup();
    private int type;

    public modelPublicInfo(@NonNull modelUserWs userWs, @NonNull modelUserWs userInfo, @Nullable modelMessageGroup messageGroup, @Nullable modelGroup group, int type) {
        this.userWs = userWs;
        this.userInfo = userInfo;
        this.messageGroup = messageGroup;
        this.group = group;
        this.type = type;
    }

    @NonNull
    public modelUserWs getUserWs() {
        return userWs;
    }

    public void setUserWs(@NonNull modelUserWs userWs) {
        this.userWs = userWs;
    }

    @NonNull
    public modelUserWs getUserInfo() {
        return userInfo;
    }

    public void setUserInfo(@NonNull modelUserWs userInfo) {
        this.userInfo = userInfo;
    }

    @Nullable
    public modelMessageGroup getMessageGroup() {
        return messageGroup;
    }

    public void setMessageGroup(@Nullable modelMessageGroup messageGroup) {
        this.messageGroup = messageGroup;
    }

    @Nullable
    public modelGroup getGroup() {
        return group;
    }

    public void setGroup(@Nullable modelGroup group) {
        this.group = group;
    }

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }
}
