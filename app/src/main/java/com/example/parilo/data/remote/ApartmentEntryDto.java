package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class ApartmentEntryDto {
    @SerializedName("id")
    private String id;

    @SerializedName("apartment_name")
    private String apartmentName;

    @SerializedName("hours_spent")
    private double hoursSpent;

    public String getId() {
        return id;
    }

    public String getApartmentName() {
        return apartmentName;
    }

    public double getHoursSpent() {
        return hoursSpent;
    }
}
