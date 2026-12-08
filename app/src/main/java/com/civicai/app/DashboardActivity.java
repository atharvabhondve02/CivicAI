
package com.civicai.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class DashboardActivity extends AppCompatActivity {

    View btnScanProblem, btnMyComplaints, btnCivicMap;
    View btnCitizenServices, btnAIAssistant;
    View btnEmergency, btnRewards;

    TextView txtCitizenTotal;
    TextView txtCitizenPending;
    TextView txtCitizenResolved;

    TextView btnNotifications;
    TextView txtNotificationBadge;

    private static final String API_URL =
            ApiConfig.BASE_URL + "api/complaints/my";

    private static final String NOTIFICATION_COUNT_URL =
            ApiConfig.BASE_URL + "api/notifications/unread-count";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        btnScanProblem = findViewById(R.id.btnScanProblem);
        btnMyComplaints = findViewById(R.id.btnMyComplaints);
        btnCivicMap = findViewById(R.id.btnCivicMap);
        btnCitizenServices = findViewById(R.id.btnCitizenServices);
        btnAIAssistant = findViewById(R.id.btnAIAssistant);
        btnEmergency = findViewById(R.id.btnEmergency);
        btnRewards = findViewById(R.id.btnRewards);

        txtCitizenTotal = findViewById(R.id.txtCitizenTotal);
        txtCitizenPending = findViewById(R.id.txtCitizenPending);
        txtCitizenResolved = findViewById(R.id.txtCitizenResolved);

        btnNotifications = findViewById(R.id.btnNotifications);
        txtNotificationBadge = findViewById(R.id.txtNotificationBadge);

        btnNotifications.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    NotificationsActivity.class
            );
            startActivity(intent);
        });

        btnScanProblem.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    ScanActivity.class
            );
            startActivity(intent);
        });

        btnMyComplaints.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    MyComplaintsActivity.class
            );
            startActivity(intent);
        });

        btnCivicMap.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    CivicMapActivity.class
            );
            startActivity(intent);
        });

        btnCitizenServices.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    CitizenServicesActivity.class
            );
            startActivity(intent);
        });

        LinearLayout btnAIAssistant = findViewById(R.id.btnAIAssistant);

        btnAIAssistant.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    AIAssistantActivity.class
            );
            startActivity(intent);
        });


        btnEmergency.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    EmergencyServicesActivity.class
            );
            startActivity(intent);
        });


        btnRewards.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    RewardsActivity.class
            );
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        loadCitizenStatistics();
        loadUnreadNotificationCount();
    }

    private void loadUnreadNotificationCount() {

        SharedPreferences preferences =
                getSharedPreferences(
                        "CivicAIPreferences",
                        MODE_PRIVATE
                );

        boolean demoMode =
                preferences.getBoolean("DEMO_MODE", false);

        if (demoMode) {
            txtNotificationBadge.setVisibility(View.GONE);
            return;
        }

        String token = preferences.getString("JWT_TOKEN", "");

        if (token.isEmpty()) {
            txtNotificationBadge.setVisibility(View.GONE);
            return;
        }

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(NOTIFICATION_COUNT_URL);

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();

                if (responseCode >= 200 && responseCode < 300) {

                    InputStream inputStream =
                            connection.getInputStream();

                    BufferedReader reader =
                            new BufferedReader(
                                    new InputStreamReader(inputStream)
                            );

                    StringBuilder response = new StringBuilder();

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();

                    String result = response.toString().trim();

                    int unreadCount = 0;

                    if (result.startsWith("{")) {

                        JSONObject object = new JSONObject(result);

                        unreadCount = object.optInt(
                                "unreadCount",
                                object.optInt("count", 0)
                        );

                    } else if (!result.isEmpty()) {

                        unreadCount = Integer.parseInt(result);
                    }

                    final int count = unreadCount;

                    runOnUiThread(() ->
                            updateNotificationBadge(count)
                    );

                } else {
                    runOnUiThread(() ->
                            txtNotificationBadge.setVisibility(View.GONE)
                    );
                }

            } catch (Exception e) {

                runOnUiThread(() ->
                        txtNotificationBadge.setVisibility(View.GONE)
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void updateNotificationBadge(int count) {

        if (count > 0) {

            txtNotificationBadge.setText(
                    count > 9 ? "9+" : String.valueOf(count)
            );

            txtNotificationBadge.setVisibility(View.VISIBLE);

        } else {

            txtNotificationBadge.setVisibility(View.GONE);
        }
    }

    private void loadCitizenStatistics() {

        SharedPreferences preferences =
                getSharedPreferences(
                        "CivicAIPreferences",
                        MODE_PRIVATE
                );

        boolean demoMode =
                preferences.getBoolean("DEMO_MODE", false);

        if (demoMode) {
            try {
                String savedData =
                        preferences.getString("DEMO_COMPLAINTS", "[]");

                JSONArray complaints = new JSONArray(savedData);

                displayStatistics(complaints);

            } catch (Exception e) {
                setStatisticsError();
            }

            return;
        }

        String token = preferences.getString("JWT_TOKEN", "");

        if (token.isEmpty()) {
            setStatisticsError();
            return;
        }

        txtCitizenTotal.setText("...");
        txtCitizenPending.setText("...");
        txtCitizenResolved.setText("...");

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(API_URL);

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();

                if (responseCode >= 200 && responseCode < 300) {

                    InputStream inputStream =
                            connection.getInputStream();

                    BufferedReader reader =
                            new BufferedReader(
                                    new InputStreamReader(inputStream)
                            );

                    StringBuilder response = new StringBuilder();

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();

                    JSONArray complaints =
                            new JSONArray(response.toString());

                    runOnUiThread(() ->
                            displayStatistics(complaints)
                    );

                } else {
                    runOnUiThread(this::setStatisticsError);
                }

            } catch (Exception e) {

                runOnUiThread(this::setStatisticsError);

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void displayStatistics(JSONArray complaints) {

        int total = complaints.length();
        int pending = 0;
        int resolved = 0;

        for (int i = 0; i < complaints.length(); i++) {

            JSONObject complaint =
                    complaints.optJSONObject(i);

            if (complaint == null) {
                continue;
            }

            String status =
                    complaint.optString("status", "SUBMITTED");

            if (status.equalsIgnoreCase("RESOLVED") ||
                    status.equalsIgnoreCase("CLOSED")) {

                resolved++;

            } else {
                pending++;
            }
        }

        txtCitizenTotal.setText(String.valueOf(total));
        txtCitizenPending.setText(String.valueOf(pending));
        txtCitizenResolved.setText(String.valueOf(resolved));
    }

    private void setStatisticsError() {

        runOnUiThread(() -> {
            txtCitizenTotal.setText("--");
            txtCitizenPending.setText("--");
            txtCitizenResolved.setText("--");
        });
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}
