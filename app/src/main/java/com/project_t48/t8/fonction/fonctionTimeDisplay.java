package com.project_t48.t8.fonction;

import static com.project_t48.t8.fragment.fragment_include_view_recyclerView_service.isObsolete;

import android.os.Handler;

import androidx.annotation.NonNull;

public class fonctionTimeDisplay implements Runnable {
    /**
     * The Adapter message group.
     */
    private final com.project_t48.t8.adapter.adapterMessageGroup adapterMessageGroup;
    /**
     * The Id message.
     */
    private final String idMessage;
    /**
     * The Id user.
     */
    private final String idUser;
    /**
     * The Date.
     */
    private final long date;
    /**
     * The Handler.
     */
    private final Handler handler;

    /**
     * Instantiates a new Time display.
     *
     * @param adapterMessageGroup the adapter message group
     * @param idMessage           the id message
     * @param idUser              the id user
     * @param date                the date
     * @param handler             the handler
     */
    public fonctionTimeDisplay(com.project_t48.t8.adapter.adapterMessageGroup adapterMessageGroup, String idMessage, String idUser, long date, @NonNull Handler handler) {
        this.adapterMessageGroup = adapterMessageGroup;
        this.idMessage = idMessage;
        this.idUser = idUser;
        this.date = date;
        this.handler = handler;
        handler.post(this);
    }

    /**
     * Run.
     */
    @Override
    public void run() {
        if (adapterMessageGroup != null) {
            if (isObsolete(date, idUser)) {
                handler.removeCallbacks(this);
                adapterMessageGroup.obsoleteById(idMessage);
            }
        } else {
            handler.postDelayed(this, 1000);
        }
    }
}
