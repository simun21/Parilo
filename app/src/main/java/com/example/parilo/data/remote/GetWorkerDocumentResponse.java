package com.example.parilo.data.remote;

import com.google.gson.annotations.SerializedName;

public class GetWorkerDocumentResponse {
    @SerializedName("document_path")
    private String documentPath;

    @SerializedName("document_name")
    private String documentName;

    public String getDocumentPath() {
        return documentPath;
    }

    public String getDocumentName() {
        return documentName;
    }
}
