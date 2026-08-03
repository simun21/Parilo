package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class SaveWorkDayRequest {
    @SerializedName("p_worker_id")
    private final String workerId;

    @SerializedName("p_date")
    private final String date;

    @SerializedName("p_first_shift_start")
    private final String firstShiftStart;

    @SerializedName("p_first_shift_end")
    private final String firstShiftEnd;

    @SerializedName("p_first_shift_location")
    private final String firstShiftLocation;

    @SerializedName("p_second_shift_start")
    private final String secondShiftStart;

    @SerializedName("p_second_shift_end")
    private final String secondShiftEnd;

    @SerializedName("p_second_shift_location")
    private final String secondShiftLocation;

    @SerializedName("p_is_day_off")
    private final boolean dayOff;

    public SaveWorkDayRequest(
            String workerId,
            String date,
            String firstShiftStart,
            String firstShiftEnd,
            String firstShiftLocation,
            String secondShiftStart,
            String secondShiftEnd,
            String secondShiftLocation,
            boolean dayOff
    ) {
        this.workerId = workerId;
        this.date = date;
        this.firstShiftStart = firstShiftStart;
        this.firstShiftEnd = firstShiftEnd;
        this.firstShiftLocation = firstShiftLocation;
        this.secondShiftStart = secondShiftStart;
        this.secondShiftEnd = secondShiftEnd;
        this.secondShiftLocation = secondShiftLocation;
        this.dayOff = dayOff;
    }
}
