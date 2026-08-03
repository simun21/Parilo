package com.example.parilo.model;

import java.util.ArrayList;
import java.util.List;

public class WorkDay {
    private final String workerId;
    private final String date;
    private String serverId;
    private boolean dayOff;
    private final List<ShiftLocationEntry> firstShiftEntries = new ArrayList<>();
    private final List<ShiftLocationEntry> secondShiftEntries = new ArrayList<>();

    public WorkDay(String workerId, String date) {
        this.workerId = workerId;
        this.date = date;
    }

    public String getWorkerId() {
        return workerId;
    }

    public String getDate() {
        return date;
    }

    public String getServerId() {
        return serverId;
    }

    public void setServerId(String serverId) {
        this.serverId = serverId;
    }

    public boolean isDayOff() {
        return dayOff;
    }

    public void setDayOff(boolean dayOff) {
        this.dayOff = dayOff;
    }

    public List<ShiftLocationEntry> getFirstShiftEntries() {
        return firstShiftEntries;
    }

    public void setFirstShiftEntries(List<ShiftLocationEntry> entries) {
        firstShiftEntries.clear();
        if (entries != null) {
            firstShiftEntries.addAll(entries);
        }
    }

    public List<ShiftLocationEntry> getSecondShiftEntries() {
        return secondShiftEntries;
    }

    public void setSecondShiftEntries(List<ShiftLocationEntry> entries) {
        secondShiftEntries.clear();
        if (entries != null) {
            secondShiftEntries.addAll(entries);
        }
    }

    public void clearShiftEntries() {
        firstShiftEntries.clear();
        secondShiftEntries.clear();
    }

    public boolean hasAnyShift() {
        return !firstShiftEntries.isEmpty() || !secondShiftEntries.isEmpty();
    }

    public double getTotalHours() {
        if (dayOff) {
            return 0;
        }
        double total = 0;
        for (ShiftLocationEntry entry : firstShiftEntries) {
            total += entry.getHours();
        }
        for (ShiftLocationEntry entry : secondShiftEntries) {
            total += entry.getHours();
        }
        return total;
    }
}
