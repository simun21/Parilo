package com.example.parilo.model;

public class WorkDay {
    private final String workerId;
    private final String date;
    private String serverId;
    private boolean dayOff;
    private String firstShiftStart;
    private String firstShiftEnd;
    private String firstShiftLocation;
    private String secondShiftStart;
    private String secondShiftEnd;
    private String secondShiftLocation;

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

    public String getFirstShiftStart() {
        return firstShiftStart;
    }

    public void setFirstShiftStart(String firstShiftStart) {
        this.firstShiftStart = firstShiftStart;
    }

    public String getFirstShiftEnd() {
        return firstShiftEnd;
    }

    public void setFirstShiftEnd(String firstShiftEnd) {
        this.firstShiftEnd = firstShiftEnd;
    }

    public String getFirstShiftLocation() {
        return firstShiftLocation;
    }

    public void setFirstShiftLocation(String firstShiftLocation) {
        this.firstShiftLocation = firstShiftLocation;
    }

    public String getSecondShiftStart() {
        return secondShiftStart;
    }

    public void setSecondShiftStart(String secondShiftStart) {
        this.secondShiftStart = secondShiftStart;
    }

    public String getSecondShiftEnd() {
        return secondShiftEnd;
    }

    public void setSecondShiftEnd(String secondShiftEnd) {
        this.secondShiftEnd = secondShiftEnd;
    }

    public String getSecondShiftLocation() {
        return secondShiftLocation;
    }

    public void setSecondShiftLocation(String secondShiftLocation) {
        this.secondShiftLocation = secondShiftLocation;
    }

    public boolean hasFirstShift() {
        return hasShiftTimes(firstShiftStart, firstShiftEnd);
    }

    public boolean hasSecondShift() {
        return hasShiftTimes(secondShiftStart, secondShiftEnd);
    }

    public boolean hasAnyShift() {
        return hasFirstShift() || hasSecondShift();
    }

    public double getTotalHours() {
        if (dayOff) {
            return 0;
        }
        return shiftHours(firstShiftStart, firstShiftEnd)
                + shiftHours(secondShiftStart, secondShiftEnd);
    }

    private static boolean hasShiftTimes(String start, String end) {
        return start != null && !start.isEmpty() && end != null && !end.isEmpty();
    }

    private static double shiftHours(String start, String end) {
        if (!hasShiftTimes(start, end)) {
            return 0;
        }
        int[] startParts = parseTime(start);
        int[] endParts = parseTime(end);
        if (startParts == null || endParts == null) {
            return 0;
        }
        int startMinutes = startParts[0] * 60 + startParts[1];
        int endMinutes = endParts[0] * 60 + endParts[1];
        if (endMinutes <= startMinutes) {
            endMinutes += 24 * 60;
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
