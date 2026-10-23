package com.project_t48.t8.fonction;


import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.enumClass.enumUrlBase;
import com.project_t48.t8.model.ModelSetting;
import com.project_t48.t8.model.modelActualVersionModule;
import com.projectt48.T6.model.modelCircle;
import com.project_t48.t8.model.modelCommonWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelIdUniqueGenerate;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T6.model.modelNew;
import com.projectt48.T6.model.modelVersionModule;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Serializable;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;

import androidx.annotation.Nullable;

public class fonctionUserPreferences {

    @SuppressLint("StaticFieldLeak")
    private static final Context context = T8Context.getAppContext();

    public static void removeAllPreferences(Context context) {
        SharedPreferences spreferences = PreferenceManager.getDefaultSharedPreferences(context);
        SharedPreferences.Editor editor = spreferences.edit();
        editor.clear();
        editor.apply();

    }

    private static void writeObjectFormatJSON(@NonNull enumRefKeyCommon key, Serializable object, boolean removeOldData) {

        File file = new File(context.getFilesDir(), key.toString() + ".json");
        try {
            if (removeOldData) {
                file.delete();
            }
            file.createNewFile();
            FileOutputStream fileOutputStream = new FileOutputStream(file);

            OutputStreamWriter outputStreamWriter = new OutputStreamWriter(fileOutputStream);

            BufferedWriter bufferedWriter = new BufferedWriter(outputStreamWriter);

            bufferedWriter.write(new Gson().toJson(object));
            bufferedWriter.close();
            outputStreamWriter.close();
            fileOutputStream.close();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    @androidx.annotation.Nullable
    private static Object readObjectFromModel(@NonNull enumRefKeyCommon key, @NonNull Type model) {
        Object json = null;
        try {
            BufferedReader br = new BufferedReader(new FileReader(context.getFilesDir() + File.separator + key.toString() + ".json"));
            json = new Gson().fromJson(br, model);
        } catch (IOException ignored) {
        }
        return json;
    }

    @androidx.annotation.Nullable
    public static modelUserExtra getUsersExtra(String idUser) {
        HashMap<String, modelUserExtra> hashMap = (HashMap<String, modelUserExtra>)
                readObjectFromModel(enumRefKeyCommon.users, new TypeToken<HashMap<String, modelUserExtra>>() {
                }.getType());
        if (hashMap == null) hashMap = new HashMap<>();

        return hashMap.get(idUser);
    }

    public static void updateUser(String idUser, @NonNull modelUserUpdate modelUserUpdate) {
        HashMap<String, modelUserExtra> hashMap = (HashMap<String, modelUserExtra>)
                readObjectFromModel(enumRefKeyCommon.users, new TypeToken<HashMap<String, modelUserExtra>>() {
                }.getType());
        if (hashMap == null) hashMap = new HashMap<>();
        // le profil en mémoire seulement : appelée depuis un rappel du flux, cette méthode ne doit
        // rien demander au serveur ni attendre
        final modelUserWs known = modelCommonWs.getKnownUser(idUser);
        if (hashMap.containsKey(idUser) && known != null) {

            switch (modelUserUpdate.getRefUpdate()) {
                case name:
                    known.setName(modelUserUpdate.getValueUpdate());
                    break;
                case signature:
                    known.setSignature(modelUserUpdate.getValueUpdate());
                    break;
                case read13Circle:
                    hashMap.get(idUser).setRead13Circle(Boolean.parseBoolean(modelUserUpdate.getValueUpdate()));
                    break;
            }

        }
    }

    public static void setUsersExtra(@NonNull modelUserExtra usersExtra) {
        HashMap<String, modelUserExtra> hashMap = (HashMap<String, modelUserExtra>)
                readObjectFromModel(enumRefKeyCommon.users, new TypeToken<HashMap<String, modelUserExtra>>() {
                }.getType());
        if (hashMap == null) hashMap = new HashMap<>();
        hashMap.remove(usersExtra.getIdUser());
        hashMap.put(usersExtra.getIdUser(), usersExtra);
        writeObjectFormatJSON(enumRefKeyCommon.users, hashMap, true);
    }

    @NonNull
    public static modelActualVersionModule getActualVersionModule() {
        modelActualVersionModule actualVersionModule = (modelActualVersionModule) readObjectFromModel(enumRefKeyCommon.versionActualModule, new TypeToken<modelActualVersionModule>() {
        }.getType());
        if (actualVersionModule == null) actualVersionModule = new modelActualVersionModule();

        return actualVersionModule;
    }

    public static void setActualVersionModule(modelActualVersionModule actualVersionModule) {
        writeObjectFormatJSON(enumRefKeyCommon.versionActualModule, actualVersionModule, true);
    }

    public static void setNewVersionModule(modelVersionModule newVersionModule) {
        writeObjectFormatJSON(enumRefKeyCommon.versionNewModule, newVersionModule, true);
    }

    public static void setCommonKey(@androidx.annotation.Nullable ArrayList<modelKeyGroupUser> keyGroupUsers) {

        if (keyGroupUsers != null)
            writeObjectFormatJSON(enumRefKeyCommon.wsCommon, keyGroupUsers, true);
    }

    @androidx.annotation.Nullable
    public static modelKeyGroupUser getCommonKey(String idGroup) {
        ArrayList<modelKeyGroupUser> oldValue = (ArrayList<modelKeyGroupUser>) readObjectFromModel(enumRefKeyCommon.wsCommon, new TypeToken<ArrayList<modelKeyGroupUser>>() {
        }.getType());
        modelKeyGroupUser value = null;

        if (oldValue != null) {
            for (modelKeyGroupUser modelKeyGroupUser : oldValue) {
                if (modelKeyGroupUser.getIdGroup().equals(idGroup)) {
                    value = modelKeyGroupUser;
                    break;
                }
            }
        }
        return value;
    }

    @NonNull
    public static modelKeyPrivateUser getPrivateKeyUser() {

        modelKeyPrivateUser key = (modelKeyPrivateUser) readObjectFromModel(enumRefKeyCommon.wsPrivate, new TypeToken<modelKeyPrivateUser>() {
        }.getType());
        if (key == null) key = new modelKeyPrivateUser();

        return key;
    }

    @NonNull
    public static String versionCodeT8() {
        return context.getResources().getString(R.string.app_version);
    }

    @NonNull
    public static Float getPoints() {
        Float points = (Float) readObjectFromModel(enumRefKeyCommon.pointsUserCurrent, new TypeToken<Float>() {
        }.getType());
        if (points == null) points = 0F;
        return points;
    }

    public static void setPoints(Float points) {
        writeObjectFormatJSON(enumRefKeyCommon.pointsUserCurrent, points, true);
    }

    @NonNull
    public static ArrayList<modelNew> getNews() {
        ArrayList<modelNew> modelNews = (ArrayList<modelNew>) readObjectFromModel(enumRefKeyCommon.news, new TypeToken<ArrayList<modelNew>>() {
        }.getType());
        if (modelNews == null) modelNews = new ArrayList<modelNew>();
        return modelNews;
    }

    public static void setNews(ArrayList<modelNew> news) {
        writeObjectFormatJSON(enumRefKeyCommon.news, news, true);
    }

    public static void setGroupByType(@androidx.annotation.Nullable ArrayList<modelGroup> groups, @NonNull enumRefKeyCommon key) {
        ArrayList<modelGroup> actualGroup = (ArrayList<modelGroup>) readObjectFromModel(key, new TypeToken<ArrayList<modelGroup>>() {
        }.getType());
        if (actualGroup == null) actualGroup = new ArrayList<modelGroup>();
        if (groups != null) {
            if (key.equals(enumRefKeyCommon.All)) {
                for (int i = 0; i < actualGroup.size(); i++) {
                    for (modelGroup groupList : groups) {
                        if (actualGroup.get(i).getIdGroup().equals(groupList.getIdGroup())) {
                            actualGroup.set(i, groupList);
                            groups.remove(groupList);
                            break;
                        }
                    }
                }
                if (!groups.isEmpty()) actualGroup.addAll(groups);
            }
            writeObjectFormatJSON(key, actualGroup, true);
        }
    }

    public static void updateGroupByType(@androidx.annotation.Nullable modelGroup group) {
        ArrayList<modelGroup> actualGroup = (ArrayList<modelGroup>) readObjectFromModel(enumRefKeyCommon.All, new TypeToken<ArrayList<modelGroup>>() {
        }.getType());
        if (actualGroup == null) actualGroup = new ArrayList<modelGroup>();
        if (group != null) {
            for (int i = 0; i < actualGroup.size(); i++) {
                if (actualGroup.get(i).getIdGroup().equals(group.getIdGroup())) {
                    actualGroup.set(i, group);
                    break;
                }
            }
            writeObjectFormatJSON(enumRefKeyCommon.All, actualGroup, true);
        }
    }

    @NonNull
    public static ArrayList<modelGroup> getGroupByType(@NonNull enumRefKeyCommon key) {
        ArrayList<modelGroup> groups = (ArrayList<modelGroup>) readObjectFromModel(key, new TypeToken<ArrayList<modelGroup>>() {
        }.getType());
        if (groups == null) groups = new ArrayList<modelGroup>();
        return groups;
    }
    @NonNull
    public static ArrayList<modelCircle> getCircleAll() {
        ArrayList<modelCircle> modelCircles = (ArrayList<modelCircle>) readObjectFromModel(enumRefKeyCommon.Circle, new TypeToken<ArrayList<modelCircle>>() {
        }.getType());
        if (modelCircles == null) modelCircles = new ArrayList<>();
        return modelCircles;
    }

    public static void setCircleAll(ArrayList<modelCircle> circles) {
        writeObjectFormatJSON(enumRefKeyCommon.Circle, circles, true);
    }

    public static void setPrivateKey(modelKeyPrivateUser modelPrivateKey) {
        writeObjectFormatJSON(enumRefKeyCommon.wsPrivate, modelPrivateKey, true);
    }

    @NonNull
    public static ArrayList<modelRequestGroup> getRequestGroup(@Nullable enumRefActionGroupSuivi enumRefActionGroup) {
        ArrayList<modelRequestGroup> list = new ArrayList<>();
        ArrayList<modelRequestGroup> actualList = (ArrayList<modelRequestGroup>) readObjectFromModel(enumRefKeyCommon.requestGroupPrivate, new TypeToken<ArrayList<modelRequestGroup>>() {
        }.getType());
        if (actualList != null) {
            for (modelRequestGroup requestGroup : actualList) {
                if (enumRefActionGroup == null || requestGroup.getRefActionGroupSuivi().equals(enumRefActionGroup))
                    list.add(requestGroup);
            }
        }

        return list;
    }

    @androidx.annotation.Nullable
    public static modelGroup getModelGroupByRequest(@NonNull String idGroup, @Nullable enumRefActionGroupSuivi enumRefActionGroup) {
        modelGroup group = null;
        if (!getGroupByType(enumRefKeyCommon.All).isEmpty()) {
            for (modelRequestGroup requestGroup : getRequestGroup(enumRefActionGroup)) {
                if ((enumRefActionGroup == null && idGroup.equals(requestGroup.getIdGroup())) || (requestGroup.getRefActionGroupSuivi().equals(enumRefActionGroup) && idGroup.equals(requestGroup.getIdGroup()))) {
                    for (modelGroup modelGroup : getGroupByType(enumRefKeyCommon.All)) {
                        if (idGroup.equals(modelGroup.getIdGroup())) {
                            group = modelGroup;
                            break;
                        }
                    }
                    break;
                }
            }
        }
        return group;
    }

    @androidx.annotation.Nullable
    public static modelRequestGroup getModelRequest(@NotNull String idGroup, @Nullable String idUser) {
        modelRequestGroup group = null;
        if (!getGroupByType(enumRefKeyCommon.All).isEmpty()) {
            for (modelRequestGroup requestGroup : getRequestGroup(null)) {
                if ((idUser == null && idGroup.equals(requestGroup.getIdGroup()))
                        || (idUser != null && idUser.equals(requestGroup.getIdUserRequest()) && idGroup.equals(requestGroup.getIdGroup()))) {
                    group = requestGroup;
                    break;
                }
            }

        }
        return group;
    }

    @NonNull
    public static ArrayList<modelGroup> getListModelGroupByRequest(enumRefActionGroupSuivi enumRefActionGroup) {
        ArrayList<modelGroup> group = new ArrayList<>();
        ArrayList<String> groupId = new ArrayList<>();
        if (!getGroupByType(enumRefKeyCommon.All).isEmpty()) {
            for (modelRequestGroup requestGroup : getRequestGroup(enumRefActionGroup)) {

                if (requestGroup.getRefActionGroupSuivi().equals(enumRefActionGroup)) {
                    for (modelGroup modelGroup : getGroupByType(enumRefKeyCommon.All)) {
                        if (requestGroup.getIdGroup().equals(modelGroup.getIdGroup()) && !groupId.contains(requestGroup.getIdGroup())) {
                            group.add(modelGroup);
                            groupId.add(requestGroup.getIdGroup());
                        }
                    }
                }
            }
        }

        return group;
    }

    public static void setRequestGroup(ArrayList<modelRequestGroup> groupPrivate) {
        writeObjectFormatJSON(enumRefKeyCommon.requestGroupPrivate, groupPrivate, true);
    }

    public static void updateRequestGroup(@NonNull modelRequestGroup updateRequest) {
        ArrayList<modelRequestGroup> requests = getRequestGroup(null);
        if (!requests.isEmpty()) {
            for (int i = 0; i < requests.size(); i++) {
                if (updateRequest.getIdGroup().equals(requests.get(i).getIdGroup()) && updateRequest.getIdUserRequest().equals(requests.get(i).getIdUserRequest())) {
                    requests.set(i, updateRequest);
                    break;
                }
            }
        } else requests.add(updateRequest);

        writeObjectFormatJSON(enumRefKeyCommon.requestGroupPrivate, requests, true);
    }

    public static void FirstEnregistrement(@androidx.annotation.Nullable Boolean FirstRead) {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting == null) {
            setting = new ModelSetting();
        }
        if (FirstRead == null) {
            FirstRead = false;
        }
        setting.setFirstRead(FirstRead);
        writeObjectFormatJSON(enumRefKeyCommon.setting, setting, true);

    }

    public static void enregistrement(@NonNull Context context, @NonNull enumSetting key, @androidx.annotation.Nullable Object value) {

        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting == null) {
            setting = new ModelSetting();
        }
        switch (key) {
            case design:
                if (value != null && !value.equals(setting.isDesign())) {
                    setting.setDesign((Boolean) value);
                }
                break;
            case modeFriend:
                if (value != null && !value.equals(setting.isModeFriend())) {
                    setting.setModeFriend((Boolean) value);
                }
                break;
            case son:
                if (value != null && !value.equals(setting.isSon())) {
                    setting.setSon((Boolean) value);
                }
                break;
            case notificationExterne:
                if (value != null && !value.equals(setting.isNotificationExterne())) {
                    setting.setNotificationExterne((Boolean) value);
                }
                break;
            case autoTime:
                if (value != null && !value.equals(setting.isAutoTime())) {
                    setting.setAutoTime((Boolean) value);
                }
                break;
            case reselect:
                if (value != null && !value.equals(setting.isReselect())) {
                    setting.setReselect((Boolean) value);
                }
                break;
            case compressImage:
                if (value != null && !value.equals(setting.isCompressImage())) {
                    setting.setCompressImage((Boolean) value);
                }
                break;
            case timeSpinner:
                if (value != null && !value.equals(setting.getTime_Refresh())) {
                    setting.setTime_Refresh((Integer) value);
                }
                break;
            case sizeImport:
                if (value != null && !value.equals(setting.getSizeImport())) {
                    setting.setSizeImport((Integer) value);
                    purgeGroupSuivi(context);
                }
                break;
            case colorTheme:
                if (value != null && !value.equals(setting.getColorTheme())) {
                    setting.setColorTheme((Integer) value);
                }
                break;
            case startAutoWebSocket:
                if (value != null && !value.equals(setting.isStartWebSocket())) {
                    setting.setStartWebSocket((Boolean) value);
                }
                break;
        }
        writeObjectFormatJSON(enumRefKeyCommon.setting, setting, true);
    }

    public static void purgeGroupSuivi(@NonNull Context context) {
        ArrayList<modelRequestGroup> groupSuivis =
                (ArrayList<modelRequestGroup>) readObjectFromModel(enumRefKeyCommon.requestGroupPrivate, new TypeToken<ArrayList<modelRequestGroup>>() {
                }.getType());
        if (groupSuivis != null && !groupSuivis.isEmpty()) {
            for (modelRequestGroup groupSuivi : groupSuivis) {
                deleteDirectory(new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
                        + "/T8/GroupId_" + groupSuivi.getIdGroup()));
                context.deleteFile(groupSuivi.getIdGroup());
            }
        }
    }

    public static void deleteDirectory(@NonNull File directoryToBeDeleted) {
        File[] allContents = directoryToBeDeleted.listFiles();
        if (allContents != null) {
            for (File file : allContents) {
                deleteDirectory(file);
            }
        }
    }

    public static boolean isDarkTheme() {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting != null) {
            return setting.isDesign();
        } else {
            return false;
        }
    }

    public static boolean isStartWebSocket() {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting != null) {
            return setting.isStartWebSocket();
        } else {
            return false;
        }
    }

    public static boolean getFirstRead() {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting != null) {
            return setting.isFirstRead();
        } else {
            return false;
        }
    }

    public static int getColorTheme() {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting != null && setting.getColorTheme() != 0) {
            return setting.getColorTheme();
        } else {
            return context.getResources().getIntArray(R.array.array_color_accent)[0];
        }
    }

    public static int getTimeRefresh() {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting != null) {
            return setting.getTime_Refresh();
        } else {
            return 300;
        }
    }

    public static boolean getAutoTime() {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting != null) {
            return setting.isAutoTime();
        } else {
            return false;
        }
    }

    /**
     * L'adresse HTTPS du serveur choisi dans les réglages. Le flux temps réel en dérive dans T7 :
     * les adresses {@code ws://} tenues ici à part n'étaient plus lues.
     */
    public static String getBaseUrl() {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        return setting != null ? setting.getUrlBase().getValue() : enumUrlBase.release.getValue();
    }

    public static boolean getSon() {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting != null) {
            return setting.isSon();
        } else {
            return false;
        }
    }

    public static boolean getReselect() {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting != null) {
            return setting.isReselect();
        } else {
            return false;
        }
    }

    @NonNull
    public static String getIdUserCurrent() {

        String idUser = (String) readObjectFromModel(enumRefKeyCommon.idUserCurrent, new TypeToken<String>() {
        }.getType());

        if (idUser == null) idUser = "";
        return idUser;

    }

    public static void setIdUserCurrent(String id) {
        writeObjectFormatJSON(enumRefKeyCommon.idUserCurrent, id, true);

    }

    public static int getSizeImport() {

        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());

        if (setting == null || setting.getSizeImport() == 0) {
            return 45;
        } else {
            return setting.getSizeImport();
        }
    }

    @NonNull
    public static Boolean getCompressImage() {
        ModelSetting setting = (ModelSetting) readObjectFromModel(enumRefKeyCommon.setting, new TypeToken<ModelSetting>() {
        }.getType());
        if (setting != null) {
            return setting.isCompressImage();
        } else {
            return false;
        }
    }

    public static int getThemes() {
        int theme;
        if (isDarkTheme()) {
            theme = R.style.theme_dark;
        } else {
            theme = R.style.theme;
        }
        return theme;
    }

    public static void ApplyThemeForView(@NonNull View view, int Style) {
        int color;
        if (Style == -1) {
            if (isDarkTheme()) {
                color = R.color.color_Blue_Grey_var_3;
            } else {
                color = R.color.color_White;
            }
        } else if (Style == 1) {
            color = getColorTheme();
        } else {
            color = Style;
        }
        try {
            view.setBackgroundTintList(context.getResources().getColorStateList(color, null));
        } catch (Exception ignored) {
            view.setBackgroundTintList(ColorStateList.valueOf(color));
        }

    }

    public static void ApplyThemeForCardView(@NonNull CardView cardView, int Style) {
        int color;
        if (Style == -1) {
            if (isDarkTheme()) {
                color = R.color.color_Blue_Grey_var_3;
            } else {
                color = R.color.color_White;
            }
        } else if (Style == 1) {
            color = getColorTheme();
        } else {
            color = Style;
        }
        try {
            cardView.setCardBackgroundColor(context.getResources().getColorStateList(color, null));
        } catch (Exception ignored) {
            cardView.setCardBackgroundColor(ColorStateList.valueOf(color));
        }

    }

    private static void setIdGenerate() {

        ArrayList<enumRefKeyCommon> nameId = new ArrayList<>();
        nameId.add(enumRefKeyCommon.idUniqueGenerate);
        nameId.add(enumRefKeyCommon.idUniqueGenerateToFile);
        nameId.forEach((name) -> {

            modelIdUniqueGenerate generate = (modelIdUniqueGenerate) readObjectFromModel(name, new TypeToken<modelIdUniqueGenerate>() {
            }.getType());
            if (generate == null) {
                generate = new modelIdUniqueGenerate();
                generate.setIdentifier(fonctionIdUtil.generate(enumLength.idLong));
                writeObjectFormatJSON(name, generate, true);
            }
        });

    }

    public static String getIdGenerate() {
        modelIdUniqueGenerate generate = (modelIdUniqueGenerate) readObjectFromModel(enumRefKeyCommon.idUniqueGenerate, new TypeToken<modelIdUniqueGenerate>() {
        }.getType());
        if (generate == null || generate.getIdentifier() == null || !generate.getIdentifier().isEmpty()) {
            setIdGenerate();
            generate = (modelIdUniqueGenerate) readObjectFromModel(enumRefKeyCommon.idUniqueGenerate, new TypeToken<modelIdUniqueGenerate>() {
            }.getType());
        }

        return generate.getIdentifier();
    }
}
