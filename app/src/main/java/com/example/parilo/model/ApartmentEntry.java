package com.example.parilo.model;

import java.util.UUID;

public class ApartmentEntry {
    private String id;
    private String apartmentName;
    private double hoursSpent;
    private String startTime;
    private String endTime;

    public ApartmentEntry(String apartmentName, double hoursSpent) {
        this(apartmentName, hoursSpent, null, null);
    }

    public ApartmentEntry(String apartmentName, double hoursSpent, String startTime, String endTime) {
        this.id = UUID.randomUUID().toString();
        this.apartmentName = apartmentName;
        this.hoursSpent = hoursSpent;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getApartmentName() {
        return apartmentName;
    }

    public void setApartmentName(String apartmentName) {
        this.apartmentName = apartmentName;
    }

    public double getHoursSpent() {
        return hoursSpent;
    }

    public void setHoursSpent(double hoursSpent) {
        this.hoursSpent = hoursSpent;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }
}
