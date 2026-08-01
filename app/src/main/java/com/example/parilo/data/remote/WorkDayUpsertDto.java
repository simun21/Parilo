package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class WorkDayUpsertDto {
    @SerializedName("worker_id")
    private final String workerId;

    @SerializedName("work_date")
    private final String workDate;

    public WorkDayUpsertDto(String workerId, String workDate) {
        this.workerId = workerId;
        this.workDate = workDate;
    }
}
