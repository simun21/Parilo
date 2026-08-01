package com.example.parilo;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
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
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private String workerId;
    private String workerName;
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
    private FloatingActionButton fabAdd;
    private ApartmentEntryAdapter adapter;

    private final SupabaseRepository repository = SupabaseRepository.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        workerId = getIntent().getStringExtra(LoginActivity.EXTRA_WORKER_ID);
        workerName = getIntent().getStringExtra(LoginActivity.EXTRA_WORKER_NAME);

        if (workerId == null || workerName == null) {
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
    }

    private void bindViews() {
        tvWelcome = findViewById(R.id.tv_welcome);
        tvDate = findViewById(R.id.tv_date);
        tvTotalHours = findViewById(R.id.tv_total_hours);
        tvEmptyState = findViewById(R.id.tv_empty_state);
        rvApartments = findViewById(R.id.rv_apartments);
        progressBar = findViewById(R.id.progress_main);
        btnSave = findViewById(R.id.btn_save);
        fabAdd = findViewById(R.id.fab_add);

        fabAdd.setOnClickListener(v -> showAddApartmentDialog());
        btnSave.setOnClickListener(v -> saveWorkDay());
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
        TextInputEditText etHours = dialogView.findViewById(R.id.et_hours);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        androidx.appcompat.app.AlertDialog dialog = builder.setView(dialogView).setCancelable(true).create();

        dialogView.findViewById(R.id.btn_cancel).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btn_confirm).setOnClickListener(v -> {
            String apartmentName = etApartmentName.getText() != null
                    ? etApartmentName.getText().toString().trim()
                    : "";
            String hoursText = etHours.getText() != null
                    ? etHours.getText().toString().trim().replace(',', '.')
                    : "";

            if (apartmentName.isEmpty()) {
                etApartmentName.setError(getString(R.string.validation_apartment));
                return;
            }

            double hours;
            try {
                hours = Double.parseDouble(hoursText);
                if (hours <= 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                etHours.setError(getString(R.string.validation_hours));
                return;
            }

            currentWorkDay.addEntry(new ApartmentEntry(apartmentName, hours));
            refreshUi();
            dialog.dismiss();
        });
        dialog.show();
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
}
