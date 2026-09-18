package com.project_t48.t8.interfaces;

import com.project_t48.t8.fonction.fonctionSecureDataForSQL;

import java.util.concurrent.ExecutorService;

public interface javaCall extends fonctionSecureDataForSQL.CancelForProtected {

    void executeOrder(ExecutorService executorService, String... parameter);

    void setBackground(String... strings);
}
