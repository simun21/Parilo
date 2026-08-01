package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class SaveWorkDayEntryRequest {
    @SerializedName("apartment_name")
    private final String apartmentName;

    @SerializedName("hours_spent")
    private final double hoursSpent;

    public SaveWorkDayEntryRequest(String apartmentName, double hoursSpent) {
        this.apartmentName = apartmentName;
        this.hoursSpent = hoursSpent;
    }
}
