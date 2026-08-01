package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class VerifyPinResponse {
    @SerializedName("worker_id")
    private String workerId;

    @SerializedName("worker_name")
    private String workerName;

    public String getWorkerId() {
        return workerId;
    }

    public String getWorkerName() {
        return workerName;
    }
}
