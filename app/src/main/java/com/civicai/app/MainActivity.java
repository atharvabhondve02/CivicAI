
package com.civicai.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends AppCompatActivity {

    EditText etEmail, etPassword;
    Button btnLogin;
    TextView tvCreateAccount;

    private static final String BASE_URL =
            ApiConfig.BASE_URL + "api/users/login";
    private Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private String expectedRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        expectedRole = getIntent().getStringExtra("EXPECTED_ROLE");

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvCreateAccount = findViewById(R.id.tvCreateAccount);

        btnLogin.setOnClickListener(v -> loginUser());

        // Registration is available only for Citizen login
        if ("CITIZEN".equalsIgnoreCase(expectedRole)) {

            tvCreateAccount.setOnClickListener(v -> {
                Intent intent = new Intent(
                        MainActivity.this,
                        RegisterActivity.class
                );
                startActivity(intent);
            });

        } else {

            tvCreateAccount.setOnClickListener(v ->
                    Toast.makeText(
                            MainActivity.this,
                            "Only citizens can create an account here.",
                            Toast.LENGTH_SHORT
                    ).show()
            );
        }
    }

    private void loginUser() {

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty() ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            etEmail.setError("Enter a valid email address");
            return;
        }

        if (password.isEmpty()) {
            etPassword.setError("Please enter your password");
            return;
        }

        if (expectedRole == null ||
                (!expectedRole.equals("CITIZEN")
                        && !expectedRole.equals("OFFICER")
                        && !expectedRole.equals("ADMIN"))) {

            Toast.makeText(
                    this,
                    "Please select a login type again.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText("Logging in...");

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(BASE_URL);

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");

                connection.setRequestProperty(
                        "Content-Type", "application/json"
                );

                connection.setRequestProperty(
                        "Accept", "application/json"
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setDoOutput(true);

                JSONObject jsonObject = new JSONObject();

                jsonObject.put("email", email);
                jsonObject.put("password", password);

                OutputStream outputStream =
                        connection.getOutputStream();

                outputStream.write(
                        jsonObject.toString().getBytes("UTF-8")
                );

                outputStream.close();

                int responseCode = connection.getResponseCode();

                InputStream inputStream;

                if (responseCode >= 200 && responseCode < 300) {
                    inputStream = connection.getInputStream();
                } else {
                    inputStream = connection.getErrorStream();
                }

                StringBuilder response = new StringBuilder();

                if (inputStream != null) {

                    BufferedReader reader =
                            new BufferedReader(
                                    new InputStreamReader(inputStream)
                            );

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();
                    inputStream.close();
                }

                if (responseCode == 200) {

                    JSONObject result =
                            new JSONObject(response.toString());

                    String token = result.getString("token");
                    String role = result.getString("role");

                    // Verify the actual backend role
                    if (!expectedRole.equalsIgnoreCase(role)) {

                        mainHandler.post(() -> {

                            Toast.makeText(
                                    MainActivity.this,
                                    "Access denied! This account is not registered as "
                                            + expectedRole + ".",
                                    Toast.LENGTH_LONG
                            ).show();

                            btnLogin.setEnabled(true);
                            btnLogin.setText("Login");
                        });

                        return;
                    }

                    SharedPreferences preferences =
                            getSharedPreferences(
                                    "CivicAIPreferences",
                                    MODE_PRIVATE
                            );

                    preferences.edit()
                            .putString("JWT_TOKEN", token)
                            .putString("USER_EMAIL", email)
                            .putString("USER_ROLE", role)
                            .putBoolean("DEMO_MODE", false)
                            .apply();

                    mainHandler.post(() -> {

                        Toast.makeText(
                                MainActivity.this,
                                "Login successful!",
                                Toast.LENGTH_SHORT
                        ).show();

                        Intent intent;

                        if (role.equalsIgnoreCase("OFFICER")) {

                            intent = new Intent(
                                    MainActivity.this,
                                    OfficerDashboardActivity.class
                            );

                        } else if (role.equalsIgnoreCase("ADMIN")) {

                            // Open Admin Dashboard
                            intent = new Intent(
                                    MainActivity.this,
                                    AdminDashboardActivity.class
                            );

                        } else {

                            // Open Citizen Dashboard
                            intent = new Intent(
                                    MainActivity.this,
                                    DashboardActivity.class
                            );
                        }

                        startActivity(intent);
                        finish();
                    });

                } else {

                    mainHandler.post(() -> {

                        Toast.makeText(
                                MainActivity.this,
                                "Invalid email or password",
                                Toast.LENGTH_LONG
                        ).show();

                        btnLogin.setEnabled(true);
                        btnLogin.setText("Login");
                    });
                }

            } catch (Exception e) {

                mainHandler.post(() -> {

                    Toast.makeText(
                            MainActivity.this,
                            "Connection error. Please check backend connection.",
                            Toast.LENGTH_LONG
                    ).show();

                    btnLogin.setEnabled(true);
                    btnLogin.setText("Login");
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }
}
