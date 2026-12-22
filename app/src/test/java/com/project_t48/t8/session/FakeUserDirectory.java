package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.projectt48.T7.chat.UserDirectory;

/**
 * A test directory: a table, without a network or waiting. It counts the profile requests (what {@code request} and
 * {@code await} asked for) so that the tests of the classes that use it can tell what they requested.
 */
public final class FakeUserDirectory implements UserDirectory {

    private final Map<String, modelUserWs> users = new HashMap<>();
    /**
     * The identifiers asked for, in order, by {@link #request} and {@link #await}.
     */
    public final List<String> requested = new ArrayList<>();
    public int clears = 0;

    /**
     * A test profile, filed at once.
     */
    public modelUserWs add(@NonNull String idUser, @NonNull String name) {
        final modelUserWs user = new modelUserWs();
        user.setIdUser(idUser);
        user.setName(name);
        users.put(idUser, user);
        return user;
    }

    @Nullable
    @Override
    public modelUserWs peek(@Nullable String idUser) {
        return idUser == null ? null : users.get(idUser);
    }

    @Nullable
    @Override
    public modelUserWs await(@Nullable String idUser) {
        if (idUser == null) return null;
        if (!users.containsKey(idUser)) requested.add(idUser);
        return users.get(idUser);
    }

    @Override
    public void request(@NonNull Collection<String> idUsers) {
        for (String id : idUsers) {
            if (id != null && !users.containsKey(id)) requested.add(id);
        }
    }

    @Override
    public void put(@Nullable String idUser, @Nullable modelUserWs user) {
        if (idUser != null && user != null) users.put(idUser, user);
    }

    @Override
    public void putAll(@NonNull Collection<modelUserWs> received) {
        for (modelUserWs user : received) {
            if (user != null && user.getIdUser() != null) users.put(user.getIdUser(), user);
        }
    }

    @Override
    public void setOnSocketThread(boolean on) {
    }

    @Override
    public void clear() {
        users.clear();
        clears++;
    }
}
