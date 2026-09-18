package com.project_t48.t8.model;

import com.projectt48.T6.enums.enumRefReport;

import java.io.Serializable;

/**
 * The type Model reported.
 */
public class modelReportedWsRequest implements Serializable {

    private long date = 0L;
    private String idUserExecuteRequest = "", idUserReported = "", idExtra = "";
    private enumRefReport keyContentReport;

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }

    public String getIdUserExecuteRequest() {
        return idUserExecuteRequest;
    }

    public void setIdUserExecuteRequest(String idUserExecuteRequest) {
        this.idUserExecuteRequest = idUserExecuteRequest;
    }

    public String getIdUserReported() {
        return idUserReported;
    }

    public void setIdUserReported(String idUserReported) {
        this.idUserReported = idUserReported;
    }

    public String getIdExtra() {
        return idExtra;
    }

    public void setIdExtra(String idExtra) {
        this.idExtra = idExtra;
    }

    public enumRefReport getKeyContentReport() {
        return keyContentReport;
    }

    public void setKeyContentReport(enumRefReport keyContentReport) {
        this.keyContentReport = keyContentReport;
    }
}
