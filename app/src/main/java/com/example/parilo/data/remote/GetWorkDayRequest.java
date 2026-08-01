package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class GetWorkDayRequest {
    @SerializedName("p_worker_id")
    private final String workerId;

    @SerializedName("p_date")
    private final String date;

    public GetWorkDayRequest(String workerId, String date) {
        this.workerId = workerId;
        this.date = date;
    }
}
