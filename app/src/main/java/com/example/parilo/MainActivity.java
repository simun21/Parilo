package com.example.parilo;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.parilo.data.RepositoryCallback;
import com.example.parilo.data.SupabaseRepository;
import com.example.parilo.model.ShiftLocationEntry;
import com.example.parilo.model.WorkDay;
import com.example.parilo.model.WorkerDocument;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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
    private ProgressBar progressBar;
    private MaterialButton btnSave;
    private MaterialButton btnDocument;
    private MaterialCheckBox cbDayOff;

    private ShiftUi firstShiftUi;
    private ShiftUi secondShiftUi;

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
        loadWorkDay();
        loadWorkerDocument();
    }

    private void bindViews() {
        tvWelcome = findViewById(R.id.tv_welcome);
        tvDate = findViewById(R.id.tv_date);
        tvTotalHours = findViewById(R.id.tv_total_hours);
        progressBar = findViewById(R.id.progress_main);
        btnSave = findViewById(R.id.btn_save);
        btnDocument = findViewById(R.id.btn_document);
        cbDayOff = findViewById(R.id.cb_day_off);

        firstShiftUi = new ShiftUi(findViewById(R.id.shift_first), getString(R.string.first_shift));
        secondShiftUi = new ShiftUi(findViewById(R.id.shift_second), getString(R.string.second_shift));

        btnSave.setOnClickListener(v -> saveWorkDay());
        btnDocument.setOnClickListener(v -> openWorkerDocument());
        findViewById(R.id.btn_logout).setOnClickListener(v -> navigateToLogin());

        cbDayOff.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (currentWorkDay != null) {
                currentWorkDay.setDayOff(isChecked);
            }
            updateShiftSectionsEnabled();
            refreshUi();
        });

        tvWelcome.setText(getString(R.string.welcome, workerName));
        tvDate.setText(getString(R.string.today_date, displayDate));
    }

    private void loadWorkDay() {
        setLoading(true);
        repository.loadWorkDay(workerId, isoDate, new RepositoryCallback<WorkDay>() {
            @Override
            public void onSuccess(WorkDay workDay) {
                runOnUiThread(() -> {
                    currentWorkDay = workDay;
                    populateShiftFields();
                    setLoading(false);
                    refreshUi();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    currentWorkDay = new WorkDay(workerId, isoDate);
                    populateShiftFields();
                    Toast.makeText(MainActivity.this, R.string.error_network, Toast.LENGTH_LONG).show();
                    refreshUi();
                });
            }
        });
    }

    private void populateShiftFields() {
        if (currentWorkDay == null) {
            return;
        }

        cbDayOff.setChecked(currentWorkDay.isDayOff());
        firstShiftUi.populate(currentWorkDay.getFirstShiftEntries());
        secondShiftUi.populate(currentWorkDay.getSecondShiftEntries());
        updateShiftSectionsEnabled();
    }

    private void updateShiftSectionsEnabled() {
        boolean enabled = !cbDayOff.isChecked();
        firstShiftUi.setEnabled(enabled);
        secondShiftUi.setEnabled(enabled);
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

        tvTotalHours.setText(getString(R.string.total_hours, formatHours(calculateDisplayTotalHours())));
    }

    private double calculateDisplayTotalHours() {
        if (cbDayOff.isChecked()) {
            return 0;
        }
        return firstShiftUi.getCalculatedHours() + secondShiftUi.getCalculatedHours();
    }

    private void applyFieldsToWorkDay() {
        if (currentWorkDay == null) {
            return;
        }

        currentWorkDay.setDayOff(cbDayOff.isChecked());

        if (currentWorkDay.isDayOff()) {
            currentWorkDay.clearShiftEntries();
            return;
        }

        firstShiftUi.applyToWorkDay(currentWorkDay, true);
        secondShiftUi.applyToWorkDay(currentWorkDay, false);
    }

    private boolean validateBeforeSave() {
        if (cbDayOff.isChecked()) {
            return true;
        }

        boolean firstValid = firstShiftUi.validate(true);
        boolean secondValid = secondShiftUi.validate(false);

        if (!firstValid || !secondValid) {
            return false;
        }

        if (!firstShiftUi.hasData() && !secondShiftUi.hasData()) {
            Toast.makeText(this, R.string.validation_at_least_one_shift, Toast.LENGTH_LONG).show();
            return false;
        }

        return true;
    }

    private void saveWorkDay() {
        if (currentWorkDay == null) {
            return;
        }

        if (!validateBeforeSave()) {
            return;
        }

        applyFieldsToWorkDay();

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
        cbDayOff.setEnabled(!loading);
        firstShiftUi.setEnabled(!loading && !cbDayOff.isChecked());
        secondShiftUi.setEnabled(!loading && !cbDayOff.isChecked());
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

    private class ShiftUi {
        private final View root;
        private final TextView title;
        private final LinearLayout locationsContainer;
        private final MaterialButton btnAddLocation;
        private final TextView tvHours;
        private final TextView tvError;
        private final List<LocationRowUi> rows = new ArrayList<>();

        ShiftUi(View root, String titleText) {
            this.root = root;
            title = root.findViewById(R.id.tv_shift_title);
            locationsContainer = root.findViewById(R.id.locations_container);
            btnAddLocation = root.findViewById(R.id.btn_add_location);
            tvHours = root.findViewById(R.id.tv_shift_hours);
            tvError = root.findViewById(R.id.tv_shift_error);

            title.setText(titleText);
            btnAddLocation.setOnClickListener(v -> {
                addRow(null);
                refreshUi();
            });
            addRow(null);
        }

        void populate(List<ShiftLocationEntry> entries) {
            clearRows();
            if (entries == null || entries.isEmpty()) {
                addRow(null);
            } else {
                for (ShiftLocationEntry entry : entries) {
                    addRow(entry);
                }
            }
            updateHoursLabel();
        }

        void clearRows() {
            for (LocationRowUi row : rows) {
                row.remove();
            }
            rows.clear();
        }

        void addRow(ShiftLocationEntry entry) {
            LocationRowUi row = new LocationRowUi(this, locationsContainer, this::onRowChanged);
            if (entry != null) {
                row.populate(entry);
            }
            rows.add(row);
            updateRemoveButtons();
        }

        void removeRow(LocationRowUi row) {
            if (rows.size() <= 1) {
                row.reset();
                onRowChanged();
                return;
            }
            row.remove();
            rows.remove(row);
            updateRemoveButtons();
            onRowChanged();
        }

        void onRowChanged() {
            tvError.setVisibility(View.GONE);
            updateHoursLabel();
            refreshUi();
        }

        void updateRemoveButtons() {
            boolean canRemove = rows.size() > 1;
            for (LocationRowUi row : rows) {
                row.setRemoveVisible(canRemove);
            }
        }

        void resetTimes() {
            for (LocationRowUi row : rows) {
                row.reset();
            }
            tvError.setVisibility(View.GONE);
            updateHoursLabel();
        }

        void setEnabled(boolean enabled) {
            root.setAlpha(enabled ? 1f : 0.5f);
            btnAddLocation.setEnabled(enabled);
            for (LocationRowUi row : rows) {
                row.setEnabled(enabled);
            }
        }

        boolean hasData() {
            for (LocationRowUi row : rows) {
                if (row.hasData()) {
                    return true;
                }
            }
            return false;
        }

        boolean validate(boolean requiredIfPartial) {
            tvError.setVisibility(View.GONE);

            for (LocationRowUi row : rows) {
                int errorRes = row.validateAndGetError();
                if (errorRes != 0) {
                    tvError.setText(errorRes);
                    tvError.setVisibility(View.VISIBLE);
                    return false;
                }
            }

            return true;
        }

        void applyToWorkDay(WorkDay workDay, boolean first) {
            List<ShiftLocationEntry> entries = new ArrayList<>();
            for (LocationRowUi row : rows) {
                ShiftLocationEntry entry = row.toEntry();
                if (entry != null) {
                    entries.add(entry);
                }
            }

            if (first) {
                workDay.setFirstShiftEntries(entries);
            } else {
                workDay.setSecondShiftEntries(entries);
            }
        }

        void updateHoursLabel() {
            tvError.setVisibility(View.GONE);
            double total = getCalculatedHours();
            if (total <= 0) {
                tvHours.setText(R.string.shift_total_placeholder);
                return;
            }
            tvHours.setText(getString(R.string.shift_total_hours, formatHours(total)));
        }

        double getCalculatedHours() {
            double total = 0;
            for (LocationRowUi row : rows) {
                total += row.getCalculatedHours();
            }
            return total;
        }
    }

    private class LocationRowUi {
        private final View rowView;
        private final TextInputEditText locationInput;
        private final MaterialButton btnStart;
        private final MaterialButton btnEnd;
        private final ImageButton btnRemove;
        private final Runnable onChanged;

        private int startHour = -1;
        private int startMinute = -1;
        private int endHour = -1;
        private int endMinute = -1;

        LocationRowUi(ShiftUi owner, ViewGroup container, Runnable onChanged) {
            this.onChanged = onChanged;
            rowView = LayoutInflater.from(container.getContext())
                    .inflate(R.layout.layout_shift_location_row, container, false);
            locationInput = rowView.findViewById(R.id.et_location);
            btnStart = rowView.findViewById(R.id.btn_start_time);
            btnEnd = rowView.findViewById(R.id.btn_end_time);
            btnRemove = rowView.findViewById(R.id.btn_remove_location);

            btnStart.setOnClickListener(v -> showTimePicker(
                    R.string.time_picker_start_title,
                    startHour >= 0 ? startHour : 8,
                    startHour >= 0 ? startMinute : 0,
                    (hour, minute) -> {
                        startHour = hour;
                        startMinute = minute;
                        btnStart.setText(formatTime(hour, minute));
                        onChanged.run();
                    }
            ));

            btnEnd.setOnClickListener(v -> showTimePicker(
                    R.string.time_picker_end_title,
                    endHour >= 0 ? endHour : 16,
                    endHour >= 0 ? endMinute : 0,
                    (hour, minute) -> {
                        endHour = hour;
                        endMinute = minute;
                        btnEnd.setText(formatTime(hour, minute));
                        onChanged.run();
                    }
            ));

            btnRemove.setOnClickListener(v -> owner.removeRow(this));

            container.addView(rowView);
        }

        void populate(ShiftLocationEntry entry) {
            locationInput.setText(entry.getLocation() != null ? entry.getLocation() : "");
            reset();
            if (entry.getStartTime() != null && !entry.getStartTime().isEmpty()) {
                int[] startParts = parseTimeParts(entry.getStartTime());
                if (startParts != null) {
                    startHour = startParts[0];
                    startMinute = startParts[1];
                    btnStart.setText(formatTime(startHour, startMinute));
                }
            }
            if (entry.getEndTime() != null && !entry.getEndTime().isEmpty()) {
                int[] endParts = parseTimeParts(entry.getEndTime());
                if (endParts != null) {
                    endHour = endParts[0];
                    endMinute = endParts[1];
                    btnEnd.setText(formatTime(endHour, endMinute));
                }
            }
        }

        void reset() {
            locationInput.setText("");
            locationInput.setError(null);
            startHour = -1;
            startMinute = -1;
            endHour = -1;
            endMinute = -1;
            btnStart.setText(R.string.start_time);
            btnEnd.setText(R.string.end_time);
        }

        void remove() {
            ViewGroup parent = (ViewGroup) rowView.getParent();
            if (parent != null) {
                parent.removeView(rowView);
            }
        }

        void setEnabled(boolean enabled) {
            locationInput.setEnabled(enabled);
            btnStart.setEnabled(enabled);
            btnEnd.setEnabled(enabled);
            btnRemove.setEnabled(enabled);
        }

        void setRemoveVisible(boolean visible) {
            btnRemove.setVisibility(visible ? View.VISIBLE : View.GONE);
        }

        boolean hasData() {
            return !getLocationText().isEmpty() || startHour >= 0 || endHour >= 0;
        }

        boolean isComplete() {
            return !getLocationText().isEmpty() && startHour >= 0 && endHour >= 0;
        }

        int validateAndGetError() {
            locationInput.setError(null);
            String location = getLocationText();
            boolean hasLocation = !location.isEmpty();
            boolean hasTimes = startHour >= 0 && endHour >= 0;
            boolean hasPartialTimes = startHour >= 0 || endHour >= 0;

            if (!hasLocation && !hasPartialTimes) {
                return 0;
            }

            if (hasPartialTimes && !hasTimes) {
                return R.string.validation_time;
            }

            if (hasTimes && !hasLocation) {
                locationInput.setError(getString(R.string.validation_apartment));
                return R.string.validation_apartment;
            }

            if (hasLocation && !hasTimes) {
                return R.string.validation_shift_incomplete;
            }

            if (hasTimes) {
                int startTotal = startHour * 60 + startMinute;
                int endTotal = endHour * 60 + endMinute;
                if (endTotal <= startTotal) {
                    return R.string.validation_time_order;
                }
            }

            return 0;
        }

        ShiftLocationEntry toEntry() {
            String location = getLocationText();
            if (location.isEmpty() || startHour < 0 || endHour < 0) {
                return null;
            }
            return new ShiftLocationEntry(
                    location,
                    formatTime(startHour, startMinute),
                    formatTime(endHour, endMinute)
            );
        }

        double getCalculatedHours() {
            if (startHour < 0 || endHour < 0) {
                return 0;
            }
            int startTotal = startHour * 60 + startMinute;
            int endTotal = endHour * 60 + endMinute;
            if (endTotal <= startTotal) {
                return 0;
            }
            return (endTotal - startTotal) / 60.0;
        }

        private String getLocationText() {
            return locationInput.getText() != null
                    ? locationInput.getText().toString().trim()
                    : "";
        }
    }

    private static String formatTime(int hour, int minute) {
        return String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
    }

    private static int[] parseTimeParts(String value) {
        if (value == null || value.length() < 4) {
            return null;
        }
        String normalized = value.length() >= 5 ? value.substring(0, 5) : value;
        String[] parts = normalized.split(":");
        if (parts.length != 2) {
            return null;
        }
        try {
            return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
