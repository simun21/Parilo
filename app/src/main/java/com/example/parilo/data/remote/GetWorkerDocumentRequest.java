package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class GetWorkerDocumentRequest {
    @SerializedName("p_worker_id")
    private final String workerId;

    @SerializedName("p_pin")
    private final String pin;

    public GetWorkerDocumentRequest(String workerId, String pin) {
        this.workerId = workerId;
        this.pin = pin;
    }
}
