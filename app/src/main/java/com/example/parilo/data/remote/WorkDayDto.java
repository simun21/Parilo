package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class WorkDayDto {
    @SerializedName("id")
    private String id;

    @SerializedName("work_date")
    private String workDate;

    @SerializedName("apartment_entries")
    private List<ApartmentEntryDto> apartmentEntries;

    public String getId() {
        return id;
    }

    public String getWorkDate() {
        return workDate;
    }

    public List<ApartmentEntryDto> getApartmentEntries() {
        return apartmentEntries;
    }
}
