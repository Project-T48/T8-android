package com.project_t48.t8.service;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.webkit.MimeTypeMap;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionProgressOkhttp;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;
import com.project_t48.t8.webSocket.webSocketHiF;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * The type Service upload file.
 */
public class serviceUploadFile extends Worker {

    public serviceUploadFile(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    public static Data generateParams(
            int id,
            @NonNull String dir,
            @NonNull ArrayList<modelMediaSend> modelMediaSends,
            @Nullable String idGroup,
            @Nullable String idMessage,
            @Nullable String message) {
        return new Data.Builder()
                .putInt("id", id)
                .putString("dir", dir)
                .putString("idGroup", idGroup)
                .putString("listModel", new Gson().toJson(modelMediaSends))
                .putString("idMessage", idMessage)
                .putString("message", message)
                .build();
    }

    @NonNull
    @Override
    public Result doWork() {

        String dir = getInputData().getString("dir");
        String idGroup = getInputData().getString("idGroup");
        String idMessage = getInputData().getString("idMessage");
        String messageText = getInputData().getString("message");
        ArrayList<modelMediaSend> modelMediaSends = new Gson().fromJson(getInputData().getString("listModel"), new TypeToken<ArrayList<modelMediaSend>>() {
        });
        if (dir != null && modelMediaSends != null)
            uploadFile(dir, modelMediaSends, idGroup, idMessage, messageText);
        return Result.success();
    }

    private void uploadFile(@NonNull String dir, @NonNull ArrayList<modelMediaSend> modelMediaSends,
                            @Nullable String idGroup, @Nullable String idMessage, @Nullable String messageText) {

        for (int i = 0; i < modelMediaSends.size(); i++) {

            modelMediaSend contentSend = modelMediaSends.get(i);
            int finalI = i;
            new Thread(() -> {
                int id = (int) (Math.random() * ((100) + 1));
                NotificationManager notificationManager = (NotificationManager) getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
                String NOTIFICATION_CHANNEL_ID = getApplicationContext().getPackageName() + id;
                @SuppressLint("WrongConstant")
                NotificationChannel notificationChannel =
                        new NotificationChannel(NOTIFICATION_CHANNEL_ID,
                                getApplicationContext().getResources().getStringArray(R.array.value_notification_service_upload)[0],
                                NotificationManager.IMPORTANCE_LOW);
                notificationChannel.setDescription(getApplicationContext().getResources().getStringArray(R.array.value_notification_service_upload)[0]);
                notificationChannel.enableLights(true);
                notificationChannel.setLightColor(Color.RED);
                notificationChannel.setVibrationPattern(new long[]{0, 0, 0, 0});
                notificationChannel.enableVibration(false);
                notificationManager.createNotificationChannel(notificationChannel);
                NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(getApplicationContext(), NOTIFICATION_CHANNEL_ID);
                notificationBuilder.setAutoCancel(true)
                        .setDefaults(Notification.DEFAULT_ALL)
                        .setWhen(System.currentTimeMillis())
                        .setContentTitle(getApplicationContext().getResources().getStringArray(R.array.value_notification_service_upload)[1])
                        .setContentText(getApplicationContext().getResources().getStringArray(R.array.value_notification_service_upload)[2] + " de \n" + contentSend.getMediaSelectedBrut().getName())
                        .setTicker("T8")
                        .setSmallIcon(R.drawable.attach_file);

                final File imageFile = new File(contentSend.getMediaSelectedBrut().getPath());
                Uri uris = Uri.fromFile(imageFile);
                String fileExtension = MimeTypeMap.getFileExtensionFromUrl(uris.toString());
                String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(fileExtension.toLowerCase(Locale.ROOT));
                String imageName = contentSend.getMediaSelectedBrut().getName();

                RequestBody requestBody = new MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("dir", dir)
                        .addFormDataPart("file", imageName, RequestBody.create(imageFile, MediaType.parse(mime)))
                        .build();

                final fonctionProgressOkhttp.Listener progressListener = (bytesRead, contentLength) -> {
                    if (contentLength > 0) {
                        final int progress = (int) (((double) bytesRead / contentLength) * 100);
                        notificationBuilder.setProgress(100, progress, false);
                        notificationManager.notify(id, notificationBuilder.build());
                    }
                    if (bytesRead >= contentLength) {
                        notificationBuilder.setContentText(getApplicationContext().getResources().getStringArray(R.array.value_notification_service_upload)[3]);
                        notificationManager.cancel(id);
                        if (finalI == modelMediaSends.size() - 1) {
                            sendMessage(modelMediaSends, idGroup, idMessage, messageText);
                        }
                    }
                };

                OkHttpClient imageUploadClient = new OkHttpClient.Builder()
                        .connectTimeout(20, TimeUnit.SECONDS)
                        .writeTimeout(20, TimeUnit.SECONDS)
                        .readTimeout(5, TimeUnit.MINUTES)
                        .addNetworkInterceptor(chain -> {
                            Request originalRequest = chain.request();

                            if (originalRequest.body() == null) {
                                return chain.proceed(originalRequest);
                            }
                            Request progressRequest = originalRequest.newBuilder()
                                    .method(originalRequest.method(),
                                            new fonctionProgressOkhttp(originalRequest.body(), progressListener))
                                    .build();

                            return chain.proceed(progressRequest);

                        })
                        .build();
                Request request = new Request.Builder()
                        .url(getApplicationContext().getString(R.string.url_first_contact) + getApplicationContext().getString(R.string.entrySqluploadFileUser))
                        .header("Accept", "application/json")
                        .header("Content-Type", "application/json")
                        .post(requestBody)
                        .build();

                imageUploadClient.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(@NotNull Call call, @NotNull IOException e) {
                        e.printStackTrace();
                        String mMessage = e.getMessage();
                        sendMessage(modelMediaSends, idGroup, idMessage, messageText);
                    }

                    @Override
                    public void onResponse(@NotNull Call call, @NotNull Response response) {
                        // la réponse doit être refermée même quand son contenu n'intéresse
                        // personne, faute de quoi la connexion n'est jamais rendue au pool
                        response.close();
                    }
                });
            }).start();
        }

    }

    /**
     * Send message.
     */
    private void sendMessage(@NonNull ArrayList<modelMediaSend> modelMediaSends, @Nullable String idGroup, @Nullable String idMessage, @Nullable String messageText) {
        new Thread(() -> {
            if (idGroup != null && !idGroup.isEmpty() && idMessage != null && !idMessage.isEmpty() && !modelMediaSends.isEmpty()) {
                String messageKey = null;
                String idUser = null;
                messageKey = fonctionUserPreferences.getCommonKey(idGroup).getMessageKey();
                idUser = fonctionUserPreferences.getIdUserCurrent();
                if (messageKey != null && !messageKey.isEmpty()) {
                    modelMessageGroup message = new modelMessageGroup();
                    message.setIdGroup(idGroup);
                    message.setIdMessage(idMessage);
                    message.setIdUser(idUser);
                    message.setDate(new Timestamp(System.currentTimeMillis()).getTime());
                    message.setMessage(messageText);
                    message.setKeyMessage(messageKey);
                    webSocketHiF.sendMsgMessage(message);
                }

            }
        }).start();
    }

}
