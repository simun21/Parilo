package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class WorkDayRpcResponse {
    @SerializedName("work_day_id")
    private String workDayId;

    @SerializedName("work_date")
    private String workDate;

    @SerializedName("entries")
    private List<ApartmentEntryDto> entries;

    public String getWorkDayId() {
        return workDayId;
    }

    public String getWorkDate() {
        return workDate;
    }

    public List<ApartmentEntryDto> getEntries() {
        return entries;
    }
}
