package com.example.parilo.model;

import java.util.UUID;

public class ShiftLocationEntry {
    private String id;
    private String location;
    private String startTime;
    private String endTime;

    public ShiftLocationEntry(String location, String startTime, String endTime) {
        this.id = UUID.randomUUID().toString();
        this.location = location;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public ShiftLocationEntry(String id, String location, String startTime, String endTime) {
        this.id = id != null ? id : UUID.randomUUID().toString();
        this.location = location;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public double getHours() {
        if (startTime == null || endTime == null || startTime.isEmpty() || endTime.isEmpty()) {
            return 0;
        }
        int[] startParts = parseTime(startTime);
        int[] endParts = parseTime(endTime);
        if (startParts == null || endParts == null) {
            return 0;
        }
        int startMinutes = startParts[0] * 60 + startParts[1];
        int endMinutes = endParts[0] * 60 + endParts[1];
        if (endMinutes <= startMinutes) {
            return 0;
        }
        return (endMinutes - startMinutes) / 60.0;
    }

    private static int[] parseTime(String value) {
        if (value == null || value.length() < 4) {
            return null;
        }
        String normalized = value.length() >= 5 ? value.substring(0, 5) : value;
        String[] parts = normalized.split(":");
        if (parts.length != 2) {
            return null;
        }
        try {
            return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
