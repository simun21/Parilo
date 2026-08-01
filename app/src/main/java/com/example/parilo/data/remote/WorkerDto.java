package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class WorkerDto {
    @SerializedName("id")
    private String id;

    @SerializedName("name")
    private String name;

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
