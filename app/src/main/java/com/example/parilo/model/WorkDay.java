package com.example.parilo.model;

import java.util.ArrayList;
import java.util.List;

public class WorkDay {
    private final String workerId;
    private final String date;
    private String serverId;
    private final List<ApartmentEntry> entries;

    public WorkDay(String workerId, String date) {
        this.workerId = workerId;
        this.date = date;
        this.entries = new ArrayList<>();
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

    public List<ApartmentEntry> getEntries() {
        return entries;
    }

    public void addEntry(ApartmentEntry entry) {
        entries.add(entry);
    }

    public void removeEntry(String entryId) {
        entries.removeIf(e -> e.getId().equals(entryId));
    }

    public double getTotalHours() {
        double total = 0;
        for (ApartmentEntry entry : entries) {
            total += entry.getHoursSpent();
        }
        return total;
    }
}
