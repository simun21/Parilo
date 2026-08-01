package com.example.parilo.data;

import com.example.parilo.data.remote.ApartmentEntryDto;
import com.example.parilo.data.remote.GetWorkDayRequest;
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

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class SupabaseRepository {

    private static SupabaseRepository instance;

    private final SupabaseApi api;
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
}
