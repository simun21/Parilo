package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class SaveWorkDayRequest {
    @SerializedName("p_worker_id")
    private final String workerId;

    @SerializedName("p_date")
    private final String date;

    @SerializedName("p_first_shift_entries")
    private final List<SaveShiftEntryRequest> firstShiftEntries;

    @SerializedName("p_second_shift_entries")
    private final List<SaveShiftEntryRequest> secondShiftEntries;

    @SerializedName("p_is_day_off")
    private final boolean dayOff;

    public SaveWorkDayRequest(
            String workerId,
            String date,
            List<SaveShiftEntryRequest> firstShiftEntries,
            List<SaveShiftEntryRequest> secondShiftEntries,
            boolean dayOff
    ) {
        this.workerId = workerId;
        this.date = date;
        this.firstShiftEntries = firstShiftEntries;
        this.secondShiftEntries = secondShiftEntries;
        this.dayOff = dayOff;
    }
}
