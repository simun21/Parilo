package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class WorkDayRpcResponse {
    @SerializedName("work_day_id")
    private String workDayId;

    @SerializedName("work_date")
    private String workDate;

    @SerializedName("is_day_off")
    private boolean dayOff;

    @SerializedName("first_shift_start")
    private String firstShiftStart;

    @SerializedName("first_shift_end")
    private String firstShiftEnd;

    @SerializedName("first_shift_location")
    private String firstShiftLocation;

    @SerializedName("second_shift_start")
    private String secondShiftStart;

    @SerializedName("second_shift_end")
    private String secondShiftEnd;

    @SerializedName("second_shift_location")
    private String secondShiftLocation;

    @SerializedName("first_shift_entries")
    private List<ShiftEntryDto> firstShiftEntries;

    @SerializedName("second_shift_entries")
    private List<ShiftEntryDto> secondShiftEntries;

    public String getWorkDayId() {
        return workDayId;
    }

    public String getWorkDate() {
        return workDate;
    }

    public boolean isDayOff() {
        return dayOff;
    }

    public String getFirstShiftStart() {
        return firstShiftStart;
    }

    public String getFirstShiftEnd() {
        return firstShiftEnd;
    }

    public String getFirstShiftLocation() {
        return firstShiftLocation;
    }

    public String getSecondShiftStart() {
        return secondShiftStart;
    }

    public String getSecondShiftEnd() {
        return secondShiftEnd;
    }

    public String getSecondShiftLocation() {
        return secondShiftLocation;
    }

    public List<ShiftEntryDto> getFirstShiftEntries() {
        return firstShiftEntries;
    }

    public List<ShiftEntryDto> getSecondShiftEntries() {
        return secondShiftEntries;
    }
}
