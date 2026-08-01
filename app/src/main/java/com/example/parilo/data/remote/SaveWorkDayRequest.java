package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class SaveWorkDayRequest {
    @SerializedName("p_worker_id")
    private final String workerId;

    @SerializedName("p_date")
    private final String date;

    @SerializedName("p_entries")
    private final List<SaveWorkDayEntryRequest> entries;

    public SaveWorkDayRequest(String workerId, String date, List<SaveWorkDayEntryRequest> entries) {
        this.workerId = workerId;
        this.date = date;
        this.entries = entries;
    }
}
