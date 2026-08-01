package com.example.parilo.model;

public class Worker {
    private final String id;
    private final String name;
    private final String pin;

    public Worker(String id, String name, String pin) {
        this.id = id;
        this.name = name;
        this.pin = pin;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPin() {
        return pin;
    }
}
