package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class VerifyPinRequest {
    @SerializedName("input_pin")
    private final String inputPin;

    public VerifyPinRequest(String inputPin) {
        this.inputPin = inputPin;
    }
}
