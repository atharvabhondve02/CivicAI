
package com.civicai.app;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MyComplaintsActivity extends AppCompatActivity {

    LinearLayout complaintContainer;

    TextView tvTotal, tvPending, tvResolved, tvLoading;

    String API_URL = ApiConfig.BASE_URL + "api/complaints/my";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_complaints);

        complaintContainer = findViewById(R.id.complaintContainer);

        tvTotal = findViewById(R.id.tvTotal);
        tvPending = findViewById(R.id.tvPending);
        tvResolved = findViewById(R.id.tvResolved);
        tvLoading = findViewById(R.id.tvLoading);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        loadComplaints();
    }

    private void loadComplaints() {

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

                displayComplaints(complaints);

            } catch (Exception e) {
                showError("Unable to load demo complaints.");
            }

            return;
        }

        String token = preferences.getString("JWT_TOKEN", "");

        if (token.isEmpty()) {
            showError("Login session not found. Please login again.");
            return;
        }

        tvLoading.setText("Loading complaints...");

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

                int responseCode =
                        connection.getResponseCode();

                InputStream inputStream;

                if (responseCode >= 200 && responseCode < 300) {
                    inputStream = connection.getInputStream();
                } else {
                    inputStream = connection.getErrorStream();
                }

                if (inputStream == null) {
                    throw new Exception("Server returned an empty response.");
                }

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

                if (responseCode >= 200 && responseCode < 300) {

                    JSONArray complaints =
                            new JSONArray(response.toString());

                    runOnUiThread(() ->
                            displayComplaints(complaints)
                    );

                } else {

                    runOnUiThread(() -> {

                        if (responseCode == 401 ||
                                responseCode == 403) {

                            showError(
                                    "Session expired or access denied. Please login again."
                            );

                        } else {

                            showError(
                                    "Server error: " + responseCode
                            );
                        }
                    });
                }

            } catch (Exception e) {

                runOnUiThread(() ->
                        showError(
                                "Unable to connect. Check your backend and Wi-Fi."
                        )
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void displayComplaints(JSONArray complaints) {

        complaintContainer.removeAllViews();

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

            addComplaintCard(complaint);
        }

        tvTotal.setText(String.valueOf(total));
        tvPending.setText(String.valueOf(pending));
        tvResolved.setText(String.valueOf(resolved));

        if (total == 0) {

            tvLoading.setVisibility(View.VISIBLE);
            tvLoading.setText(
                    "No complaints yet. Submit your first civic report!"
            );

        } else {

            tvLoading.setVisibility(View.GONE);
        }
    }

    private void addComplaintCard(JSONObject complaint) {

        String id = complaint.optString("id", "N/A");

        String category =
                complaint.optString("category", "Unknown");

        String description =
                complaint.optString("description", "No description");

        String location =
                complaint.optString("location", "Not available");

        String department =
                complaint.optString("department", "Not assigned");

        String status =
                complaint.optString("status", "SUBMITTED");

        String createdAt =
                complaint.optString("createdAt", "Not available");

        String confidence = "Not available";

        if (!complaint.isNull("aiConfidence")) {
            confidence =
                    complaint.optString("aiConfidence") + "%";
        }

        if (createdAt.contains("T")) {
            createdAt = createdAt.replace("T", " ");

            if (createdAt.length() > 19) {
                createdAt = createdAt.substring(0, 19);
            }
        }

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 18, 18, 18);
        card.setBackgroundResource(R.drawable.bg_input);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, 15);

        card.setLayoutParams(cardParams);

        addText(card, "CIV-" + id, 17, "#101D35", true);

        addText(card, "Category: " + category,
                15, "#101D35", true);

        addText(card, "Description: " + description,
                13, "#667085", false);

        addText(card, "Location: " + location,
                13, "#667085", false);

        addText(card, "Department: " + department,
                13, "#667085", false);

        addText(card, "Status: " + status,
                14, "#2563A6", true);

        addText(card, "AI Confidence: " + confidence,
                12, "#667085", false);

        addText(card, "Submitted: " + createdAt,
                12, "#667085", false);

        card.setClickable(true);

        card.setOnClickListener(v -> {

            android.content.Intent intent =
                    new android.content.Intent(
                            MyComplaintsActivity.this,
                            ComplaintViewActivity.class
                    );

            intent.putExtra("COMPLAINT_DATA", complaint.toString());

            startActivity(intent);
        });

        complaintContainer.addView(card);
    }

    private void addText(
            LinearLayout parent,
            String value,
            int size,
            String color,
            boolean bold) {

        TextView textView = new TextView(this);

        textView.setText(value);
        textView.setTextSize(size);
        textView.setTextColor(
                android.graphics.Color.parseColor(color)
        );

        if (bold) {
            textView.setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
            );
        }

        textView.setPadding(0, 5, 0, 5);

        parent.addView(textView);
    }

    private void showError(String message) {

        tvLoading.setVisibility(View.VISIBLE);
        tvLoading.setText(message);
        tvLoading.setGravity(Gravity.CENTER);
    }
}
