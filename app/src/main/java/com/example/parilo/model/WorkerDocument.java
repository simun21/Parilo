package com.example.parilo.model;

public class WorkerDocument {
    private final String url;
    private final String name;

    public WorkerDocument(String url, String name) {
        this.url = url;
        this.name = name;
    }

    public String getUrl() {
        return url;
    }

    public String getName() {
        return name;
    }
}
