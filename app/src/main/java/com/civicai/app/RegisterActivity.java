
package com.civicai.app;

import android.content.Intent;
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

public class RegisterActivity extends AppCompatActivity {

    EditText etName, etRegEmail, etMobile;
    EditText etRegPassword, etConfirmPassword;
    Button btnRegister;
    TextView tvBackToLogin;

    private static final String BASE_URL =
            ApiConfig.BASE_URL + "api/users/register";

    Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etName = findViewById(R.id.etName);
        etRegEmail = findViewById(R.id.etRegEmail);
        etMobile = findViewById(R.id.etMobile);
        etRegPassword = findViewById(R.id.etRegPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        btnRegister = findViewById(R.id.btnRegister);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);

        btnRegister.setOnClickListener(v -> registerUser());

        tvBackToLogin.setOnClickListener(v -> {
            Intent intent = new Intent(
                    RegisterActivity.this,
                    MainActivity.class
            );
            startActivity(intent);
            finish();
        });
    }

    private void registerUser() {

        String name = etName.getText().toString().trim();
        String email = etRegEmail.getText().toString().trim();
        String mobile = etMobile.getText().toString().trim();
        String password = etRegPassword.getText().toString();
        String confirmPassword =
                etConfirmPassword.getText().toString();

        if (name.isEmpty()) {
            etName.setError("Please enter your name");
            etName.requestFocus();
            return;
        }

        if (email.isEmpty() ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etRegEmail.setError("Enter a valid email address");
            etRegEmail.requestFocus();
            return;
        }

        if (!mobile.matches("[6-9][0-9]{9}")) {
            etMobile.setError("Enter a valid 10-digit mobile number");
            etMobile.requestFocus();
            return;
        }

        if (password.length() < 6) {
            etRegPassword.setError(
                    "Password must contain at least 6 characters"
            );
            etRegPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Passwords do not match");
            etConfirmPassword.requestFocus();
            return;
        }

        btnRegister.setEnabled(false);
        btnRegister.setText("Registering...");

        new Thread(new Runnable() {
            @Override
            public void run() {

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

                    jsonObject.put("name", name);
                    jsonObject.put("email", email);
                    jsonObject.put("password", password);
                    jsonObject.put("phone", mobile);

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
                        BufferedReader reader = new BufferedReader(
                                new InputStreamReader(inputStream)
                        );

                        String line;

                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }

                        reader.close();
                        inputStream.close();
                    }

                    final String result = response.toString();

                    if (responseCode == 200 || responseCode == 201) {

                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(
                                        RegisterActivity.this,
                                        "Registration successful!",
                                        Toast.LENGTH_LONG
                                ).show();

                                btnRegister.setEnabled(true);
                                btnRegister.setText("Register");
                            }
                        });

                    } else {

                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(
                                        RegisterActivity.this,
                                        result.isEmpty()
                                                ? "Registration failed"
                                                : result,
                                        Toast.LENGTH_LONG
                                ).show();

                                btnRegister.setEnabled(true);
                                btnRegister.setText("Register");
                            }
                        });
                    }

                } catch (Exception e) {

                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(
                                    RegisterActivity.this,
                                    "Connection error: " + e.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();

                            btnRegister.setEnabled(true);
                            btnRegister.setText("Register");
                        }
                    });

                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }
            }
        }).start();
    }
}
