package com.example.parilo.data;

import com.example.parilo.data.remote.ApartmentEntryDto;
import com.example.parilo.data.remote.GetWorkDayRequest;
import com.example.parilo.data.remote.GetWorkerDocumentRequest;
import com.example.parilo.data.remote.GetWorkerDocumentResponse;
import com.example.parilo.data.remote.SaveWorkDayEntryRequest;
import com.example.parilo.data.remote.SaveWorkDayRequest;
import com.example.parilo.data.remote.SaveWorkDayResponse;
import com.example.parilo.data.remote.SupabaseApi;
import com.example.parilo.data.remote.SupabaseClient;
import com.example.parilo.data.remote.VerifyPinRequest;
import com.example.parilo.data.remote.VerifyPinResponse;
import com.example.parilo.data.remote.WorkDayRpcResponse;
import com.example.parilo.model.ApartmentEntry;
import com.example.parilo.model.WorkDay;
import com.example.parilo.model.Worker;
import com.example.parilo.model.WorkerDocument;

import com.example.parilo.BuildConfig;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Response;

public class SupabaseRepository {

    private static SupabaseRepository instance;

    private final SupabaseApi api;
    private final OkHttpClient httpClient = new OkHttpClient();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private SupabaseRepository() {
        api = SupabaseClient.getApi();
    }

    public static synchronized SupabaseRepository getInstance() {
        if (instance == null) {
            instance = new SupabaseRepository();
        }
        return instance;
    }

    public void findWorkerByPin(String pin, RepositoryCallback<Worker> callback) {
        executor.execute(() -> {
            try {
                Response<List<VerifyPinResponse>> response = api.verifyWorkerPin(
                        new VerifyPinRequest(pin)
                ).execute();

                if (!response.isSuccessful()) {
                    callback.onError("API error: " + response.code());
                    return;
                }

                if (response.body() == null || response.body().isEmpty()) {
                    callback.onSuccess(null);
                    return;
                }

                VerifyPinResponse dto = response.body().get(0);
                callback.onSuccess(new Worker(dto.getWorkerId(), dto.getWorkerName(), pin));
            } catch (IOException e) {
                callback.onError(e.getMessage() != null ? e.getMessage() : "Network error");
            }
        });
    }

    public void loadWorkDay(String workerId, String isoDate, RepositoryCallback<WorkDay> callback) {
        executor.execute(() -> {
            try {
                Response<WorkDayRpcResponse> response = api.getWorkDay(
                        new GetWorkDayRequest(workerId, isoDate)
                ).execute();

                if (!response.isSuccessful()) {
                    callback.onError("API error: " + response.code());
                    return;
                }

                WorkDay workDay = new WorkDay(workerId, isoDate);
                WorkDayRpcResponse dto = response.body();

                if (dto != null && dto.getWorkDayId() != null) {
                    workDay.setServerId(dto.getWorkDayId());

                    if (dto.getEntries() != null) {
                        for (ApartmentEntryDto entryDto : dto.getEntries()) {
                            ApartmentEntry entry = new ApartmentEntry(
                                    entryDto.getApartmentName(),
                                    entryDto.getHoursSpent()
                            );
                            entry.setId(entryDto.getId());
                            workDay.addEntry(entry);
                        }
                    }
                }

                callback.onSuccess(workDay);
            } catch (IOException e) {
                callback.onError(e.getMessage() != null ? e.getMessage() : "Network error");
            }
        });
    }

    public void saveWorkDay(WorkDay workDay, RepositoryCallback<Void> callback) {
        executor.execute(() -> {
            try {
                List<SaveWorkDayEntryRequest> entries = new ArrayList<>();
                for (ApartmentEntry entry : workDay.getEntries()) {
                    entries.add(new SaveWorkDayEntryRequest(
                            entry.getApartmentName(),
                            entry.getHoursSpent()
                    ));
                }

                Response<SaveWorkDayResponse> response = api.saveWorkDay(
                        new SaveWorkDayRequest(
                                workDay.getWorkerId(),
                                workDay.getDate(),
                                entries
                        )
                ).execute();

                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError("API error: " + response.code());
                    return;
                }

                workDay.setServerId(response.body().getWorkDayId());
                callback.onSuccess(null);
            } catch (IOException e) {
                callback.onError(e.getMessage() != null ? e.getMessage() : "Network error");
            }
        });
    }

    public void getWorkerDocuments(String workerId, String pin, RepositoryCallback<List<WorkerDocument>> callback) {
        executor.execute(() -> {
            try {
                Response<List<GetWorkerDocumentResponse>> response = api.getWorkerDocuments(
                        new GetWorkerDocumentRequest(workerId, pin)
                ).execute();

                if (!response.isSuccessful()) {
                    callback.onError("API error: " + response.code());
                    return;
                }

                if (response.body() == null || response.body().isEmpty()) {
                    callback.onSuccess(new ArrayList<>());
                    return;
                }

                String baseUrl = BuildConfig.SUPABASE_URL;
                if (baseUrl.endsWith("/")) {
                    baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
                }

                List<WorkerDocument> documents = new ArrayList<>();
                for (GetWorkerDocumentResponse dto : response.body()) {
                    String path = dto.getDocumentPath();
                    if (path == null || path.isEmpty()) {
                        continue;
                    }
                    String encodedPath = encodeStoragePath(path);
                    String url = baseUrl + "/storage/v1/object/public/worker-documents/" + encodedPath;
                    String name = dto.getDocumentName() != null ? dto.getDocumentName() : "document.pdf";
                    documents.add(new WorkerDocument(url, name));
                }

                callback.onSuccess(documents);
            } catch (IOException e) {
                callback.onError(e.getMessage() != null ? e.getMessage() : "Network error");
            }
        });
    }

    public void downloadDocument(String url, RepositoryCallback<byte[]> callback) {
        executor.execute(() -> {
            try {
                Request request = new Request.Builder().url(url).build();
                okhttp3.Response response = httpClient.newCall(request).execute();

                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError("API error: " + response.code());
                    return;
                }

                callback.onSuccess(response.body().bytes());
            } catch (IOException e) {
                callback.onError(e.getMessage() != null ? e.getMessage() : "Network error");
            }
        });
    }

    private static String encodeStoragePath(String path) {
        String[] segments = path.split("/");
        StringBuilder encoded = new StringBuilder();
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                encoded.append('/');
            }
            encoded.append(URLEncoder.encode(segments[i], StandardCharsets.UTF_8).replace("+", "%20"));
        }
        return encoded.toString();
    }
}

