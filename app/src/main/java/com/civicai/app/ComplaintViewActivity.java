
package com.civicai.app;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class ComplaintViewActivity extends AppCompatActivity {

    LinearLayout detailsContainer;
    LinearLayout progressContainer;
    LinearLayout resolutionPhotoContainer;

    TextView txtProgressStatus;
    TextView txtImageLoading;
    TextView txtResolutionLoading;

    ImageView imgComplaint;
    ImageView imgResolution;

    String API_BASE_URL = ApiConfig.BASE_URL + "api/complaints/";

    String token = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_complaint_view);

        detailsContainer = findViewById(R.id.detailsContainer);
        progressContainer = findViewById(R.id.progressContainer);
        resolutionPhotoContainer =
                findViewById(R.id.resolutionPhotoContainer);

        txtProgressStatus = findViewById(R.id.txtProgressStatus);
        txtImageLoading = findViewById(R.id.txtImageLoading);
        txtResolutionLoading =
                findViewById(R.id.txtResolutionLoading);

        imgComplaint = findViewById(R.id.imgComplaint);
        imgResolution = findViewById(R.id.imgResolution);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        SharedPreferences preferences =
                getSharedPreferences(
                        "CivicAIPreferences",
                        MODE_PRIVATE
                );

        token = preferences.getString("JWT_TOKEN", "");

        String data = getIntent().getStringExtra("COMPLAINT_DATA");

        if (data == null) {
            finish();
            return;
        }

        try {
            JSONObject complaint = new JSONObject(data);

            String status =
                    complaint.optString("status", "SUBMITTED");

            String complaintId =
                    complaint.optString("id", "");

            showProgress(status);
            showDetails(complaint);

            loadComplaintImage(complaintId);

            if (status.equalsIgnoreCase("RESOLVED") ||
                    status.equalsIgnoreCase("CLOSED")) {

                resolutionPhotoContainer.setVisibility(View.VISIBLE);
                loadResolutionImage(complaintId);

            } else {

                resolutionPhotoContainer.setVisibility(View.GONE);
            }

        } catch (Exception e) {
            finish();
        }
    }

    // COMPLAINT PROGRESS

    private void showProgress(String status) {

        progressContainer.removeAllViews();

        String[] stages = {
                "Submitted",
                "Assigned",
                "In Progress",
                "Resolved"
        };

        int currentStage;

        if (status.equalsIgnoreCase("RESOLVED") ||
                status.equalsIgnoreCase("CLOSED")) {

            currentStage = 3;

        } else if (status.equalsIgnoreCase("IN_PROGRESS")) {

            currentStage = 2;

        } else if (status.equalsIgnoreCase("ASSIGNED")) {

            currentStage = 1;

        } else {

            currentStage = 0;
        }

        for (int i = 0; i < stages.length; i++) {

            LinearLayout stageRow = new LinearLayout(this);

            stageRow.setOrientation(LinearLayout.HORIZONTAL);
            stageRow.setGravity(Gravity.CENTER_VERTICAL);

            LinearLayout.LayoutParams rowParams =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    );

            rowParams.setMargins(0, 0, 0, 5);
            stageRow.setLayoutParams(rowParams);

            TextView indicator = new TextView(this);

            indicator.setText(
                    i <= currentStage ? "✓" : String.valueOf(i + 1)
            );

            indicator.setTextSize(15);
            indicator.setTypeface(null, Typeface.BOLD);
            indicator.setGravity(Gravity.CENTER);
            indicator.setTextColor(Color.WHITE);

            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);

            circle.setColor(
                    i <= currentStage
                            ? Color.parseColor("#2563A6")
                            : Color.parseColor("#D0D5DD")
            );

            indicator.setBackground(circle);

            LinearLayout.LayoutParams indicatorParams =
                    new LinearLayout.LayoutParams(42, 42);

            indicator.setLayoutParams(indicatorParams);

            stageRow.addView(indicator);

            TextView stageName = new TextView(this);

            stageName.setText(stages[i]);
            stageName.setTextSize(15);
            stageName.setPadding(15, 8, 0, 8);

            if (i <= currentStage) {
                stageName.setTextColor(Color.parseColor("#101D35"));
                stageName.setTypeface(null, Typeface.BOLD);
            } else {
                stageName.setTextColor(Color.parseColor("#98A2B3"));
            }

            stageRow.addView(stageName);
            progressContainer.addView(stageRow);

            if (i < stages.length - 1) {

                View line = new View(this);

                line.setBackgroundColor(
                        i < currentStage
                                ? Color.parseColor("#2563A6")
                                : Color.parseColor("#D0D5DD")
                );

                LinearLayout.LayoutParams lineParams =
                        new LinearLayout.LayoutParams(3, 22);

                lineParams.setMargins(19, 0, 0, 0);
                line.setLayoutParams(lineParams);

                progressContainer.addView(line);
            }
        }

        txtProgressStatus.setText(
                "Current Status: " + status.replace("_", " ")
        );
    }

    // ORIGINAL COMPLAINT PHOTO

    private void loadComplaintImage(String complaintId) {

        loadImage(
                complaintId + "/image",
                imgComplaint,
                txtImageLoading,
                "Original complaint photo unavailable."
        );
    }

    // OFFICER RESOLUTION PROOF PHOTO

    private void loadResolutionImage(String complaintId) {

        loadImage(
                complaintId + "/resolution-image",
                imgResolution,
                txtResolutionLoading,
                "Resolution proof photo is not available."
        );
    }

    // COMMON IMAGE LOADER

    private void loadImage(
            String endpoint,
            ImageView imageView,
            TextView loadingText,
            String unavailableMessage) {

        if (token == null || token.isEmpty()) {
            loadingText.setText("Login session not found.");
            return;
        }

        new Thread(() -> {

            HttpURLConnection connection = null;
            InputStream inputStream = null;

            try {

                URL url = new URL(API_BASE_URL + endpoint);

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);

                int responseCode = connection.getResponseCode();

                if (responseCode >= 200 && responseCode < 300) {

                    inputStream = connection.getInputStream();

                    Bitmap bitmap =
                            BitmapFactory.decodeStream(inputStream);

                    if (bitmap != null) {

                        runOnUiThread(() -> {

                            imageView.setImageBitmap(bitmap);
                            imageView.setVisibility(View.VISIBLE);
                            loadingText.setVisibility(View.GONE);
                        });

                    } else {

                        runOnUiThread(() ->
                                loadingText.setText(
                                        "Unable to display photo."
                                )
                        );
                    }

                } else if (responseCode == 404) {

                    runOnUiThread(() ->
                            loadingText.setText(unavailableMessage)
                    );

                } else {

                    runOnUiThread(() ->
                            loadingText.setText(
                                    "Unable to load photo. Error: "
                                            + responseCode
                            )
                    );
                }

            } catch (Exception e) {

                runOnUiThread(() ->
                        loadingText.setText(
                                "Unable to connect to image server."
                        )
                );

            } finally {

                try {
                    if (inputStream != null) {
                        inputStream.close();
                    }
                } catch (Exception ignored) {
                }

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // COMPLAINT DETAILS

    private void showDetails(JSONObject complaint) {

        addDetail("Complaint ID",
                "CIV-" + complaint.optString("id", "N/A"));

        addDetail("Category",
                complaint.optString("category", "Unknown"));

        addDetail("Description",
                complaint.optString("description", "Not available"));

        addDetail("Location",
                complaint.optString("location", "Not available"));

        addDetail("Assigned Department",
                complaint.optString("department", "Not assigned"));

        addDetail("Current Status",
                complaint.optString("status", "SUBMITTED"));

        String confidence = "Not available";

        if (!complaint.isNull("aiConfidence")) {
            confidence = complaint.optString("aiConfidence") + "%";
        }

        addDetail("AI Confidence", confidence);

        String date = complaint.optString(
                "createdAt", "Not available"
        );

        if (date.contains("T")) {
            date = date.replace("T", " ");

            if (date.length() > 19) {
                date = date.substring(0, 19);
            }
        }

        addDetail("Submission Date", date);

        addDetail("Latitude",
                complaint.optString("latitude", "Not available"));

        addDetail("Longitude",
                complaint.optString("longitude", "Not available"));
    }

    private void addDetail(String heading, String value) {

        TextView title = new TextView(this);

        title.setText(heading);
        title.setTextSize(13);
        title.setTextColor(0xFF667085);
        title.setPadding(0, 12, 0, 2);

        TextView content = new TextView(this);

        content.setText(value);
        content.setTextSize(16);
        content.setTextColor(0xFF101D35);
        content.setTypeface(null, Typeface.BOLD);
        content.setPadding(0, 2, 0, 8);

        detailsContainer.addView(title);
        detailsContainer.addView(content);

        View divider = new View(this);

        divider.setBackgroundColor(0xFFE5EAF1);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1
                );

        divider.setLayoutParams(params);
        detailsContainer.addView(divider);
    }
}
