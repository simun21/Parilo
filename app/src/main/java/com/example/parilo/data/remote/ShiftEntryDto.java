package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class ShiftEntryDto {
    @SerializedName("id")
    private String id;

    @SerializedName("location")
    private String location;

    @SerializedName("start_time")
    private String startTime;

    @SerializedName("end_time")
    private String endTime;

    @SerializedName("hours_spent")
    private Double hoursSpent;

    public String getId() {
        return id;
    }

    public String getLocation() {
        return location;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public Double getHoursSpent() {
        return hoursSpent;
    }
}
