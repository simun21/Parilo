package com.example.parilo.data.remote;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface SupabaseApi {

    @POST("rest/v1/rpc/verify_worker_pin")
    Call<List<VerifyPinResponse>> verifyWorkerPin(@Body VerifyPinRequest body);

    @POST("rest/v1/rpc/get_work_day")
    Call<WorkDayRpcResponse> getWorkDay(@Body GetWorkDayRequest body);

    @POST("rest/v1/rpc/save_work_day")
    Call<SaveWorkDayResponse> saveWorkDay(@Body SaveWorkDayRequest body);

    @POST("rest/v1/rpc/get_worker_documents")
    Call<java.util.List<GetWorkerDocumentResponse>> getWorkerDocuments(@Body GetWorkerDocumentRequest body);
}
