package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class SaveWorkDayResponse {
    @SerializedName("work_day_id")
    private String workDayId;

    public String getWorkDayId() {
        return workDayId;
    }
}
