package com.example.parilo;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.parilo.adapter.ApartmentEntryAdapter;
import com.example.parilo.data.RepositoryCallback;
import com.example.parilo.data.SupabaseRepository;
import com.example.parilo.model.ApartmentEntry;
import com.example.parilo.model.WorkDay;
import com.example.parilo.model.WorkerDocument;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private String workerId;
    private String workerName;
    private String workerPin;
    private String displayDate;
    private String isoDate;
    private WorkDay currentWorkDay;

    private TextView tvWelcome;
    private TextView tvDate;
    private TextView tvTotalHours;
    private TextView tvEmptyState;
    private RecyclerView rvApartments;
    private ProgressBar progressBar;
    private MaterialButton btnSave;
    private MaterialButton btnDocument;
    private FloatingActionButton fabAdd;
    private ApartmentEntryAdapter adapter;

    private final SupabaseRepository repository = SupabaseRepository.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        workerId = getIntent().getStringExtra(LoginActivity.EXTRA_WORKER_ID);
        workerName = getIntent().getStringExtra(LoginActivity.EXTRA_WORKER_NAME);
        workerPin = getIntent().getStringExtra(LoginActivity.EXTRA_WORKER_PIN);

        if (workerId == null || workerName == null || workerPin == null) {
            navigateToLogin();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Date today = new Date();
        displayDate = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.ENGLISH).format(today);
        isoDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(today);

        bindViews();
        setupRecyclerView();
        loadWorkDay();
        loadWorkerDocument();
    }

    private void bindViews() {
        tvWelcome = findViewById(R.id.tv_welcome);
        tvDate = findViewById(R.id.tv_date);
        tvTotalHours = findViewById(R.id.tv_total_hours);
        tvEmptyState = findViewById(R.id.tv_empty_state);
        rvApartments = findViewById(R.id.rv_apartments);
        progressBar = findViewById(R.id.progress_main);
        btnSave = findViewById(R.id.btn_save);
        btnDocument = findViewById(R.id.btn_document);
        fabAdd = findViewById(R.id.fab_add);

        fabAdd.setOnClickListener(v -> showAddApartmentDialog());
        btnSave.setOnClickListener(v -> saveWorkDay());
        btnDocument.setOnClickListener(v -> openWorkerDocument());
        findViewById(R.id.btn_logout).setOnClickListener(v -> navigateToLogin());

        tvWelcome.setText(getString(R.string.welcome, workerName));
        tvDate.setText(getString(R.string.today_date, displayDate));
    }

    private void setupRecyclerView() {
        adapter = new ApartmentEntryAdapter();
        adapter.setOnEntryDeleteListener(entry -> {
            currentWorkDay.removeEntry(entry.getId());
            refreshUi();
        });
        rvApartments.setLayoutManager(new LinearLayoutManager(this));
        rvApartments.setAdapter(adapter);
    }

    private void loadWorkDay() {
        setLoading(true);
        repository.loadWorkDay(workerId, isoDate, new RepositoryCallback<WorkDay>() {
            @Override
            public void onSuccess(WorkDay workDay) {
                runOnUiThread(() -> {
                    currentWorkDay = workDay;
                    setLoading(false);
                    refreshUi();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    currentWorkDay = new WorkDay(workerId, isoDate);
                    Toast.makeText(MainActivity.this, R.string.error_network, Toast.LENGTH_LONG).show();
                    refreshUi();
                });
            }
        });
    }

    private final List<WorkerDocument> workerDocuments = new ArrayList<>();

    private void loadWorkerDocument() {
        repository.getWorkerDocuments(workerId, workerPin, new RepositoryCallback<List<WorkerDocument>>() {
            @Override
            public void onSuccess(List<WorkerDocument> documents) {
                runOnUiThread(() -> {
                    workerDocuments.clear();
                    if (documents != null) {
                        workerDocuments.addAll(documents);
                    }
                    btnDocument.setVisibility(workerDocuments.isEmpty() ? View.GONE : View.VISIBLE);
                    if (workerDocuments.size() > 1) {
                        btnDocument.setText(getString(R.string.view_documents, workerDocuments.size()));
                    } else {
                        btnDocument.setText(getString(R.string.view_document));
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> btnDocument.setVisibility(View.GONE));
            }
        });
    }

    private void openWorkerDocument() {
        if (workerDocuments.isEmpty()) {
            return;
        }

        if (workerDocuments.size() == 1) {
            openDocument(workerDocuments.get(0));
            return;
        }

        String[] names = new String[workerDocuments.size()];
        for (int i = 0; i < workerDocuments.size(); i++) {
            names[i] = workerDocuments.get(i).getName();
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.choose_document)
                .setItems(names, (dialog, which) -> openDocument(workerDocuments.get(which)))
                .show();
    }

    private void openDocument(WorkerDocument document) {
        Toast.makeText(this, R.string.loading_document, Toast.LENGTH_SHORT).show();
        btnDocument.setEnabled(false);

        repository.downloadDocument(document.getUrl(), new RepositoryCallback<byte[]>() {
            @Override
            public void onSuccess(byte[] data) {
                runOnUiThread(() -> {
                    btnDocument.setEnabled(true);
                    try {
                        File cacheDir = new File(getCacheDir(), "documents");
                        if (!cacheDir.exists() && !cacheDir.mkdirs()) {
                            throw new IOException("Could not create cache directory");
                        }

                        String safeName = document.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
                        if (!safeName.toLowerCase(Locale.US).endsWith(".pdf")) {
                            safeName = safeName + ".pdf";
                        }

                        File file = new File(cacheDir, System.currentTimeMillis() + "_" + safeName);
                        try (FileOutputStream outputStream = new FileOutputStream(file)) {
                            outputStream.write(data);
                        }

                        Uri uri = FileProvider.getUriForFile(
                                MainActivity.this,
                                getPackageName() + ".fileprovider",
                                file
                        );

                        Intent intent = new Intent(Intent.ACTION_VIEW);
                        intent.setDataAndType(uri, "application/pdf");
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(Intent.createChooser(intent, getString(R.string.open_document)));
                    } catch (IOException e) {
                        Toast.makeText(MainActivity.this, R.string.error_document_download, Toast.LENGTH_LONG).show();
                    } catch (android.content.ActivityNotFoundException e) {
                        Toast.makeText(MainActivity.this, R.string.error_open_document, Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    btnDocument.setEnabled(true);
                    Toast.makeText(MainActivity.this, R.string.error_document_download, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void refreshUi() {
        if (currentWorkDay == null) {
            return;
        }

        tvTotalHours.setText(getString(R.string.total_hours, formatHours(currentWorkDay.getTotalHours())));

        boolean hasEntries = !currentWorkDay.getEntries().isEmpty();
        tvEmptyState.setVisibility(hasEntries ? View.GONE : View.VISIBLE);
        rvApartments.setVisibility(hasEntries ? View.VISIBLE : View.GONE);

        adapter.setEntries(currentWorkDay.getEntries());
    }

    private void showAddApartmentDialog() {
        if (currentWorkDay == null) {
            return;
        }

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_apartment, null);
        TextInputEditText etApartmentName = dialogView.findViewById(R.id.et_apartment_name);
        MaterialButton btnStartTime = dialogView.findViewById(R.id.btn_start_time);
        MaterialButton btnEndTime = dialogView.findViewById(R.id.btn_end_time);
        TextView tvCalculatedHours = dialogView.findViewById(R.id.tv_calculated_hours);
        TextView tvTimeError = dialogView.findViewById(R.id.tv_time_error);

        final int[] startHour = {-1};
        final int[] startMinute = {-1};
        final int[] endHour = {-1};
        final int[] endMinute = {-1};

        Runnable updateCalculatedHours = () -> {
            tvTimeError.setVisibility(View.GONE);

            if (startHour[0] < 0 || endHour[0] < 0) {
                tvCalculatedHours.setText(R.string.calculated_hours_placeholder);
                return;
            }

            int startTotalMinutes = startHour[0] * 60 + startMinute[0];
            int endTotalMinutes = endHour[0] * 60 + endMinute[0];
            if (endTotalMinutes <= startTotalMinutes) {
                tvCalculatedHours.setText(R.string.calculated_hours_placeholder);
                tvTimeError.setText(R.string.validation_time_order);
                tvTimeError.setVisibility(View.VISIBLE);
                return;
            }

            double hours = (endTotalMinutes - startTotalMinutes) / 60.0;
            tvCalculatedHours.setText(getString(R.string.calculated_hours, formatHours(hours)));
        };

        btnStartTime.setOnClickListener(v -> showTimePicker(
                R.string.time_picker_start_title,
                startHour[0] >= 0 ? startHour[0] : 8,
                startHour[0] >= 0 ? startMinute[0] : 0,
                (hour, minute) -> {
                    startHour[0] = hour;
                    startMinute[0] = minute;
                    btnStartTime.setText(formatTime(hour, minute));
                    updateCalculatedHours.run();
                }
        ));

        btnEndTime.setOnClickListener(v -> showTimePicker(
                R.string.time_picker_end_title,
                endHour[0] >= 0 ? endHour[0] : 16,
                endHour[0] >= 0 ? endMinute[0] : 0,
                (hour, minute) -> {
                    endHour[0] = hour;
                    endMinute[0] = minute;
                    btnEndTime.setText(formatTime(hour, minute));
                    updateCalculatedHours.run();
                }
        ));

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        androidx.appcompat.app.AlertDialog dialog = builder.setView(dialogView).setCancelable(true).create();

        dialogView.findViewById(R.id.btn_cancel).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btn_confirm).setOnClickListener(v -> {
            String apartmentName = etApartmentName.getText() != null
                    ? etApartmentName.getText().toString().trim()
                    : "";

            if (apartmentName.isEmpty()) {
                etApartmentName.setError(getString(R.string.validation_apartment));
                return;
            }

            if (startHour[0] < 0 || endHour[0] < 0) {
                tvTimeError.setText(R.string.validation_time);
                tvTimeError.setVisibility(View.VISIBLE);
                return;
            }

            int startTotalMinutes = startHour[0] * 60 + startMinute[0];
            int endTotalMinutes = endHour[0] * 60 + endMinute[0];
            if (endTotalMinutes <= startTotalMinutes) {
                tvTimeError.setText(R.string.validation_time_order);
                tvTimeError.setVisibility(View.VISIBLE);
                return;
            }

            double hours = (endTotalMinutes - startTotalMinutes) / 60.0;
            String startTime = formatTime(startHour[0], startMinute[0]);
            String endTime = formatTime(endHour[0], endMinute[0]);
            currentWorkDay.addEntry(new ApartmentEntry(apartmentName, hours, startTime, endTime));
            refreshUi();
            dialog.dismiss();
        });
        dialog.show();
    }

    private interface TimeSelectedListener {
        void onTimeSelected(int hour, int minute);
    }

    private void showTimePicker(int titleResId, int hour, int minute, TimeSelectedListener listener) {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(hour)
                .setMinute(minute)
                .setInputMode(MaterialTimePicker.INPUT_MODE_KEYBOARD)
                .setTitleText(getString(titleResId))
                .build();

        picker.addOnPositiveButtonClickListener(v ->
                listener.onTimeSelected(picker.getHour(), picker.getMinute())
        );
        picker.show(getSupportFragmentManager(), "time_picker_" + titleResId);
    }

    private void saveWorkDay() {
        if (currentWorkDay == null) {
            return;
        }

        setLoading(true);
        repository.saveWorkDay(currentWorkDay, new RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(
                            MainActivity.this,
                            getString(R.string.saved_success) + "\n" + getString(R.string.saved_info),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(MainActivity.this, R.string.error_save, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!loading);
        fabAdd.setEnabled(!loading);
    }

    private void navigateToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private static String formatHours(double hours) {
        if (hours == (long) hours) {
            return String.format(Locale.getDefault(), "%d", (long) hours);
        }
        return String.format(Locale.getDefault(), "%.1f", hours);
    }

    private static String formatTime(int hour, int minute) {
        return String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
    }
}
