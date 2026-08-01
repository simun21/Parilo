package com.example.parilo.model;

import java.util.UUID;

public class ApartmentEntry {
    private String id;
    private String apartmentName;
    private double hoursSpent;

    public ApartmentEntry(String apartmentName, double hoursSpent) {
        this.id = UUID.randomUUID().toString();
        this.apartmentName = apartmentName;
        this.hoursSpent = hoursSpent;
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
}
