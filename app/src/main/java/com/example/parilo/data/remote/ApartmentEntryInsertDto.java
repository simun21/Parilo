package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class ApartmentEntryInsertDto {
    @SerializedName("work_day_id")
    private final String workDayId;

    @SerializedName("apartment_name")
    private final String apartmentName;

    @SerializedName("hours_spent")
    private final double hoursSpent;

    public ApartmentEntryInsertDto(String workDayId, String apartmentName, double hoursSpent) {
        this.workDayId = workDayId;
        this.apartmentName = apartmentName;
        this.hoursSpent = hoursSpent;
    }
}
