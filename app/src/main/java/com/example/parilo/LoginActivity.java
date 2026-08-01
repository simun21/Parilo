package com.example.parilo;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.parilo.data.RepositoryCallback;
import com.example.parilo.data.SupabaseRepository;
import com.example.parilo.data.remote.SupabaseClient;
import com.example.parilo.model.Worker;
import com.google.android.material.button.MaterialButton;

public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_WORKER_ID = "extra_worker_id";
    public static final String EXTRA_WORKER_NAME = "extra_worker_name";
    public static final String EXTRA_WORKER_PIN = "extra_worker_pin";
    private static final int PIN_LENGTH = 4;

    private final StringBuilder pinBuilder = new StringBuilder();
    private final View[] pinDots = new View[PIN_LENGTH];

    private TextView tvLoginError;
    private ProgressBar progressBar;
    private View pinKeypad;
    private boolean isLoading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        View root = findViewById(R.id.login_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvLoginError = findViewById(R.id.tv_login_error);
        progressBar = findViewById(R.id.progress_login);
        pinKeypad = findViewById(R.id.pin_keypad);
        pinDots[0] = findViewById(R.id.dot1);
        pinDots[1] = findViewById(R.id.dot2);
        pinDots[2] = findViewById(R.id.dot3);
        pinDots[3] = findViewById(R.id.dot4);

        setupPinButton(R.id.btn_pin_0, "0");
        setupPinButton(R.id.btn_pin_1, "1");
        setupPinButton(R.id.btn_pin_2, "2");
        setupPinButton(R.id.btn_pin_3, "3");
        setupPinButton(R.id.btn_pin_4, "4");
        setupPinButton(R.id.btn_pin_5, "5");
        setupPinButton(R.id.btn_pin_6, "6");
        setupPinButton(R.id.btn_pin_7, "7");
        setupPinButton(R.id.btn_pin_8, "8");
        setupPinButton(R.id.btn_pin_9, "9");

        findViewById(R.id.btn_pin_delete).setOnClickListener(v -> deleteLastDigit());
        findViewById(R.id.btn_pin_enter).setOnClickListener(v -> attemptLogin());
    }

    private void setupPinButton(int buttonId, String digit) {
        MaterialButton button = findViewById(buttonId);
        button.setOnClickListener(v -> appendDigit(digit));
    }

    private void appendDigit(String digit) {
        if (isLoading || pinBuilder.length() >= PIN_LENGTH) {
            return;
        }
        pinBuilder.append(digit);
        updatePinDots();
        tvLoginError.setVisibility(View.GONE);

        if (pinBuilder.length() == PIN_LENGTH) {
            attemptLogin();
        }
    }

    private void deleteLastDigit() {
        if (isLoading || pinBuilder.length() == 0) {
            return;
        }
        pinBuilder.deleteCharAt(pinBuilder.length() - 1);
        updatePinDots();
        tvLoginError.setVisibility(View.GONE);
    }

    private void updatePinDots() {
        for (int i = 0; i < PIN_LENGTH; i++) {
            pinDots[i].setBackgroundResource(
                    i < pinBuilder.length()
                            ? R.drawable.pin_dot_filled
                            : R.drawable.pin_dot_empty
            );
        }
    }

    private void attemptLogin() {
        if (isLoading || pinBuilder.length() != PIN_LENGTH) {
            return;
        }

        if (!SupabaseClient.isConfigured()) {
            tvLoginError.setText(R.string.error_config);
            tvLoginError.setVisibility(View.VISIBLE);
            pinBuilder.setLength(0);
            updatePinDots();
            return;
        }

        setLoading(true);
        String pin = pinBuilder.toString();

        SupabaseRepository.getInstance().findWorkerByPin(pin, new RepositoryCallback<Worker>() {
            @Override
            public void onSuccess(Worker worker) {
                runOnUiThread(() -> {
                    setLoading(false);
                    if (worker != null) {
                        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                        intent.putExtra(EXTRA_WORKER_ID, worker.getId());
                        intent.putExtra(EXTRA_WORKER_NAME, worker.getName());
                        intent.putExtra(EXTRA_WORKER_PIN, pin);
                        startActivity(intent);
                        finish();
                    } else {
                        tvLoginError.setText(R.string.login_error);
                        tvLoginError.setVisibility(View.VISIBLE);
                        pinBuilder.setLength(0);
                        updatePinDots();
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    if (message != null && message.startsWith("API error:")) {
                        String code = message.replace("API error: ", "").trim();
                        tvLoginError.setText(getString(R.string.error_api, code));
                    } else {
                        tvLoginError.setText(R.string.error_network);
                    }
                    tvLoginError.setVisibility(View.VISIBLE);
                    pinBuilder.setLength(0);
                    updatePinDots();
                });
            }
        });
    }

    private void setLoading(boolean loading) {
        isLoading = loading;
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        pinKeypad.setAlpha(loading ? 0.5f : 1f);
    }
}
