package com.example.parilo.data;

import com.example.parilo.model.WorkDay;
import com.example.parilo.model.Worker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Privremeni repozitorij s test podacima.
 * U produkciji zamijeniti API pozivima prema backendu.
 */
public class MockDataRepository {

    private static MockDataRepository instance;

    private final List<Worker> workers;
    private final Map<String, WorkDay> workDaysByKey;

    private MockDataRepository() {
        workers = new ArrayList<>();
        workers.add(new Worker("1", "Ana Horvat", "1234"));
        workers.add(new Worker("2", "Marko Kovač", "5678"));
        workers.add(new Worker("3", "Petra Babić", "0000"));

        workDaysByKey = new HashMap<>();
    }

    public static synchronized MockDataRepository getInstance() {
        if (instance == null) {
            instance = new MockDataRepository();
        }
        return instance;
    }

    public Worker findWorkerByPin(String pin) {
        for (Worker worker : workers) {
            if (worker.getPin().equals(pin)) {
                return worker;
            }
        }
        return null;
    }

    public WorkDay getOrCreateWorkDay(String workerId, String date) {
        String key = workerId + "_" + date;
        WorkDay workDay = workDaysByKey.get(key);
        if (workDay == null) {
            workDay = new WorkDay(workerId, date);
            workDaysByKey.put(key, workDay);
        }
        return workDay;
    }

    public void saveWorkDay(WorkDay workDay) {
        String key = workDay.getWorkerId() + "_" + workDay.getDate();
        workDaysByKey.put(key, workDay);
    }

    public List<Worker> getAllWorkers() {
        return new ArrayList<>(workers);
    }
}
