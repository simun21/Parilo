package com.example.parilo.data;

import com.example.parilo.data.remote.GetWorkDayRequest;
import com.example.parilo.data.remote.GetWorkerDocumentRequest;
import com.example.parilo.data.remote.GetWorkerDocumentResponse;
import com.example.parilo.data.remote.SaveShiftEntryRequest;
import com.example.parilo.data.remote.SaveWorkDayRequest;
import com.example.parilo.data.remote.SaveWorkDayResponse;
import com.example.parilo.data.remote.ShiftEntryDto;
import com.example.parilo.data.remote.SupabaseApi;
import com.example.parilo.data.remote.SupabaseClient;
import com.example.parilo.data.remote.VerifyPinRequest;
import com.example.parilo.data.remote.VerifyPinResponse;
import com.example.parilo.data.remote.WorkDayRpcResponse;
import com.example.parilo.model.ShiftLocationEntry;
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
                    workDay.setDayOff(dto.isDayOff());
                    workDay.setFirstShiftEntries(mapShiftEntries(
                            dto.getFirstShiftEntries(),
                            dto.getFirstShiftLocation(),
                            dto.getFirstShiftStart(),
                            dto.getFirstShiftEnd()
                    ));
                    workDay.setSecondShiftEntries(mapShiftEntries(
                            dto.getSecondShiftEntries(),
                            dto.getSecondShiftLocation(),
                            dto.getSecondShiftStart(),
                            dto.getSecondShiftEnd()
                    ));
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
                List<SaveShiftEntryRequest> firstEntries = workDay.isDayOff()
                        ? new ArrayList<>()
                        : toSaveRequests(workDay.getFirstShiftEntries());
                List<SaveShiftEntryRequest> secondEntries = workDay.isDayOff()
                        ? new ArrayList<>()
                        : toSaveRequests(workDay.getSecondShiftEntries());

                Response<SaveWorkDayResponse> response = api.saveWorkDay(
                        new SaveWorkDayRequest(
                                workDay.getWorkerId(),
                                workDay.getDate(),
                                firstEntries,
                                secondEntries,
                                workDay.isDayOff()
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

    private static List<ShiftLocationEntry> mapShiftEntries(
            List<ShiftEntryDto> entries,
            String legacyLocation,
            String legacyStart,
            String legacyEnd
    ) {
        List<ShiftLocationEntry> result = new ArrayList<>();
        if (entries != null) {
            for (ShiftEntryDto dto : entries) {
                if (dto.getLocation() == null || dto.getLocation().isEmpty()) {
                    continue;
                }
                result.add(new ShiftLocationEntry(
                        dto.getId(),
                        dto.getLocation(),
                        normalizeTime(dto.getStartTime()),
                        normalizeTime(dto.getEndTime())
                ));
            }
        }

        if (result.isEmpty() && legacyLocation != null && !legacyLocation.isEmpty()) {
            result.add(new ShiftLocationEntry(
                    null,
                    legacyLocation,
                    normalizeTime(legacyStart),
                    normalizeTime(legacyEnd)
            ));
        }

        return result;
    }

    private static List<SaveShiftEntryRequest> toSaveRequests(List<ShiftLocationEntry> entries) {
        List<SaveShiftEntryRequest> result = new ArrayList<>();
        for (ShiftLocationEntry entry : entries) {
            if (entry.getLocation() == null || entry.getLocation().isEmpty()) {
                continue;
            }
            if (entry.getStartTime() == null || entry.getEndTime() == null) {
                continue;
            }
            result.add(new SaveShiftEntryRequest(
                    entry.getLocation(),
                    entry.getStartTime(),
                    entry.getEndTime()
            ));
        }
        return result;
    }

    private static String normalizeTime(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        return value.length() >= 5 ? value.substring(0, 5) : value;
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
