package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class SaveShiftEntryRequest {
    @SerializedName("location")
    private final String location;

    @SerializedName("start_time")
    private final String startTime;

    @SerializedName("end_time")
    private final String endTime;

    public SaveShiftEntryRequest(String location, String startTime, String endTime) {
        this.location = location;
        this.startTime = startTime;
        this.endTime = endTime;
    }
}
