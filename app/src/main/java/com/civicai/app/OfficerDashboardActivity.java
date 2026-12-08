
package com.civicai.app;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.NumberPicker;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.DataOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.UUID;

public class OfficerDashboardActivity extends AppCompatActivity {

    private TextView txtOfficerWelcome;
    private TextView txtDepartment;
    private TextView txtTotalComplaints;
    private TextView txtPendingComplaints;
    private TextView txtInProgressComplaints;

    private LinearLayout complaintsContainer;
    private ScrollView officerScrollView;

    private TextView tabOfficerOverview;
    private TextView tabOfficerComplaints;

    private View sectionOfficerOverview;
    private View sectionOfficerComplaints;

    private Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private static final String BASE_URL = ApiConfig.BASE_URL;

    private String token;
    private String email;
    private String pendingResolutionComplaintId;

    private JSONArray currentComplaints = new JSONArray();

    private final int BLUE = Color.rgb(37, 99, 235);
    private final int GREY = Color.rgb(102, 112, 133);

    private ActivityResultLauncher<String> imagePicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        imagePicker = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null &&
                            pendingResolutionComplaintId != null) {

                        uploadResolutionProof(
                                pendingResolutionComplaintId,
                                uri
                        );
                    }
                }
        );

        setContentView(R.layout.activity_officer_dashboard);

        txtOfficerWelcome = findViewById(R.id.txtOfficerWelcome);
        txtDepartment = findViewById(R.id.txtDepartment);

        txtTotalComplaints = findViewById(R.id.txtTotalComplaints);
        txtPendingComplaints = findViewById(R.id.txtPendingComplaints);
        txtInProgressComplaints = findViewById(R.id.txtInProgressComplaints);

        complaintsContainer = findViewById(R.id.complaintsContainer);
        officerScrollView = findViewById(R.id.officerScrollView);

        tabOfficerOverview = findViewById(R.id.tabOfficerOverview);
        tabOfficerComplaints = findViewById(R.id.tabOfficerComplaints);

        sectionOfficerOverview = findViewById(R.id.sectionOfficerOverview);
        sectionOfficerComplaints = findViewById(R.id.sectionOfficerComplaints);

        SharedPreferences preferences =
                getSharedPreferences(
                        "CivicAIPreferences",
                        MODE_PRIVATE
                );

        token = preferences.getString("JWT_TOKEN", "");
        email = preferences.getString("USER_EMAIL", "");

        txtOfficerWelcome.setText("Welcome, " + email);

        if (token == null || token.isEmpty()) {
            Toast.makeText(this,
                    "Please login again",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setupNavigation();
        updateTabStyle(tabOfficerOverview);
        loadOfficerDashboard();
    }

    // NAVIGATION

    private void setupNavigation() {

        tabOfficerOverview.setOnClickListener(v -> {
            scrollToSection(sectionOfficerOverview);
            updateTabStyle(tabOfficerOverview);
        });

        tabOfficerComplaints.setOnClickListener(v -> {
            scrollToSection(sectionOfficerComplaints);
            updateTabStyle(tabOfficerComplaints);
        });
    }

    private void scrollToSection(View section) {

        int[] sectionLocation = new int[2];
        int[] scrollLocation = new int[2];

        section.getLocationOnScreen(sectionLocation);
        officerScrollView.getLocationOnScreen(scrollLocation);

        int targetY =
                officerScrollView.getScrollY()
                        + sectionLocation[1]
                        - scrollLocation[1]
                        - dp(15);

        officerScrollView.smoothScrollTo(0, targetY);
    }

    private void updateTabStyle(TextView selectedTab) {

        TextView[] tabs = {
                tabOfficerOverview,
                tabOfficerComplaints
        };

        for (TextView tab : tabs) {

            GradientDrawable background = new GradientDrawable();
            background.setCornerRadius(dp(25));

            if (tab == selectedTab) {
                background.setColor(Color.rgb(229, 240, 255));
                tab.setTextColor(BLUE);
                tab.setTypeface(null, Typeface.BOLD);
            } else {
                background.setColor(Color.WHITE);
                tab.setTextColor(GREY);
                tab.setTypeface(null, Typeface.NORMAL);
            }

            background.setStroke(dp(1), Color.rgb(220, 230, 243));
            tab.setBackground(background);
        }
    }

    // LOAD DASHBOARD

    private void loadOfficerDashboard() {

        new Thread(() -> {

            try {

                JSONObject departmentResponse =
                        new JSONObject(
                                makeRequest("/api/complaints/officer/department")
                        );

                String department =
                        departmentResponse.optString(
                                "department",
                                "Department"
                        );

                JSONArray complaints =
                        new JSONArray(
                                makeRequest("/api/complaints/officer")
                        );

                int total = complaints.length();
                int pending = 0;
                int inProgress = 0;

                for (int i = 0; i < complaints.length(); i++) {

                    JSONObject complaint = complaints.getJSONObject(i);

                    String status =
                            complaint.optString("status", "SUBMITTED");

                    if (status.equalsIgnoreCase("SUBMITTED")) {
                        pending++;
                    }

                    if (status.equalsIgnoreCase("IN_PROGRESS")) {
                        inProgress++;
                    }
                }

                int finalPending = pending;
                int finalInProgress = inProgress;

                mainHandler.post(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    currentComplaints = complaints;

                    txtDepartment.setText(department);
                    txtTotalComplaints.setText(String.valueOf(total));
                    txtPendingComplaints.setText(String.valueOf(finalPending));
                    txtInProgressComplaints.setText(String.valueOf(finalInProgress));

                    complaintsContainer.removeAllViews();

                    if (total == 0) {

                        TextView emptyMessage = createText(
                                "No complaints assigned yet.",
                                15,
                                "#667085",
                                false
                        );

                        emptyMessage.setGravity(Gravity.CENTER);
                        emptyMessage.setPadding(
                                dp(10), dp(30), dp(10), dp(30)
                        );

                        LinearLayout emptyCard = createCard();
                        emptyCard.addView(emptyMessage);

                        addCardToContainer(complaintsContainer, emptyCard);

                    } else {

                        for (int i = 0; i < complaints.length(); i++) {

                            try {
                                addComplaintCard(
                                        complaints.getJSONObject(i)
                                );
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }
                });

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(
                                this,
                                "Unable to load complaints: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
            }

        }).start();
    }

    // COMPLAINT CARD

    private void addComplaintCard(JSONObject complaint) {

        String id = complaint.optString("id", "N/A");

        String category = complaint.optString(
                "category", "Unknown"
        );

        String description = complaint.optString(
                "description", "No description available"
        );

        String location = complaint.optString(
                "location", "Not available"
        );

        String status = complaint.optString(
                "status", "SUBMITTED"
        );

        String imagePath = complaint.optString(
                "imagePath", ""
        );

        int reportCount = complaint.optInt("reportCount", 1);

        boolean duplicate = complaint.optBoolean(
                "duplicate", false
        );

        String masterId = complaint.optString(
                "masterComplaintId", id
        );

        LinearLayout card = createCard();

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView complaintId = createText(
                "COMPLAINT #" + id,
                12,
                "#667085",
                true
        );

        complaintId.setLayoutParams(
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        topRow.addView(complaintId);
        topRow.addView(createStatusBadge(status));

        card.addView(topRow);

        if (duplicate) {

            addInfoBadge(
                    card,
                    "LINKED REPORT • MASTER #" + masterId,
                    "#FFF4E5",
                    "#B76E00"
            );

        } else {

            addInfoBadge(
                    card,
                    "MASTER COMPLAINT",
                    "#E5F0FF",
                    "#1769D2"
            );
        }

        // CITIZEN REPORT COUNT

        LinearLayout reportBox = new LinearLayout(this);
        reportBox.setOrientation(LinearLayout.VERTICAL);
        reportBox.setPadding(
                dp(14), dp(12), dp(14), dp(12)
        );

        GradientDrawable reportBackground = new GradientDrawable();
        reportBackground.setColor(Color.rgb(240, 249, 255));
        reportBackground.setCornerRadius(dp(12));
        reportBackground.setStroke(
                dp(1), Color.rgb(186, 230, 253)
        );

        reportBox.setBackground(reportBackground);

        TextView reportTitle = createText(
                "CITIZEN REPORTS",
                10,
                "#475467",
                true
        );

        TextView reportValue = createText(
                reportCount + " citizens reported this issue",
                16,
                "#075985",
                true
        );

        LinearLayout.LayoutParams reportValueParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        reportValueParams.topMargin = dp(5);
        reportValue.setLayoutParams(reportValueParams);

        reportBox.addView(reportTitle);
        reportBox.addView(reportValue);

        LinearLayout.LayoutParams reportBoxParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        reportBoxParams.topMargin = dp(12);
        card.addView(reportBox, reportBoxParams);

        TextView categoryText = createText(
                category,
                20,
                "#101D35",
                true
        );

        LinearLayout.LayoutParams categoryParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        categoryParams.topMargin = dp(15);
        categoryText.setLayoutParams(categoryParams);

        card.addView(categoryText);

        // PRIORITY INFORMATION

        addLabel(card, "COMPLAINT PRIORITY", 15);

        String priorityLevel =
                complaint.optString("priorityLevel", "NOT ASSESSED");

        double priorityScore =
                complaint.optDouble("priorityScore", 0);

        String severityValue =
                complaint.isNull("severityScore")
                        ? "Not assessed"
                        : String.valueOf(
                        complaint.optInt("severityScore", 1)
                );

        String affectedAreaValue =
                complaint.isNull("affectedAreaPercentage")
                        ? "Not assessed"
                        : complaint.optString(
                        "affectedAreaPercentage",
                        "Not assessed"
                );

        LinearLayout priorityBox = new LinearLayout(this);
        priorityBox.setOrientation(LinearLayout.VERTICAL);
        priorityBox.setPadding(
                dp(14), dp(12), dp(14), dp(12)
        );

        GradientDrawable priorityBackground = new GradientDrawable();
        priorityBackground.setCornerRadius(dp(12));
        priorityBackground.setColor(
                Color.rgb(248, 250, 252)
        );
        priorityBackground.setStroke(
                dp(1), Color.rgb(226, 232, 240)
        );

        priorityBox.setBackground(priorityBackground);

        // FIXED: convert integer color into a hexadecimal String

        TextView priorityText = createText(
                priorityLevel.toUpperCase()
                        + "  •  "
                        + String.format(java.util.Locale.US, "%.2f", priorityScore)
                        + " / 100",
                16,
                String.format(
                        "#%06X",
                        (0xFFFFFF & getPriorityColor(priorityLevel))
                ),
                true
        );

        priorityBox.addView(priorityText);

        TextView assessmentDetails = createText(
                "Severity: " + severityValue
                        + " / 5\nAffected area: "
                        + affectedAreaValue
                        + (affectedAreaValue.equals("Not assessed")
                        ? ""
                        : "%"),
                13,
                "#344054",
                false
        );

        LinearLayout.LayoutParams assessmentDetailsParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        assessmentDetailsParams.topMargin = dp(8);
        priorityBox.addView(
                assessmentDetails,
                assessmentDetailsParams
        );

        LinearLayout.LayoutParams priorityBoxParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        priorityBoxParams.topMargin = dp(5);
        card.addView(priorityBox, priorityBoxParams);

        // CITIZEN PHOTO

        if (!imagePath.isEmpty() && !imagePath.equals("null")) {

            addLabel(card, "CITIZEN PHOTO", 16);

            ImageView complaintImage = new ImageView(this);

            complaintImage.setBackgroundColor(
                    Color.rgb(241, 245, 249)
            );

            complaintImage.setScaleType(
                    ImageView.ScaleType.CENTER_CROP
            );

            complaintImage.setAdjustViewBounds(true);
            complaintImage.setMinimumHeight(dp(160));

            complaintImage.setLayoutParams(
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(200)
                    )
            );

            card.addView(complaintImage);
            loadComplaintImage(id, complaintImage);
        }

        addLabel(card, "DESCRIPTION", 16);

        card.addView(
                createText(description, 14, "#344054", false)
        );

        addLabel(card, "LOCATION", 14);

        card.addView(
                createText(location, 14, "#344054", false)
        );

        // OFFICER PRIORITY ASSESSMENT

        boolean activeComplaint =
                status.equalsIgnoreCase("SUBMITTED")
                        || status.equalsIgnoreCase("IN_PROGRESS");

        if (!duplicate && activeComplaint) {

            TextView assessButton = createActionButton(
                    "ASSESS COMPLAINT PRIORITY",
                    "#7C3AED"
            );

            card.addView(assessButton);

            assessButton.setOnClickListener(v ->
                    showPriorityAssessmentDialog(id, priorityLevel)
            );
        }

        // EXISTING COMPLAINT ACTIONS

        if (status.equalsIgnoreCase("SUBMITTED")) {

            TextView startButton = createActionButton(
                    "START WORK", "#2563EB"
            );

            card.addView(startButton);

            startButton.setOnClickListener(v -> {
                startButton.setEnabled(false);
                updateComplaintStatus(id, "IN_PROGRESS");
            });

        } else if (status.equalsIgnoreCase("IN_PROGRESS")) {

            TextView resolveButton = createActionButton(
                    "UPLOAD PROOF & RESOLVE", "#16A34A"
            );

            card.addView(resolveButton);

            resolveButton.setOnClickListener(v -> {

                pendingResolutionComplaintId = id;

                imagePicker.launch("image/*");
            });
        }

        addCardToContainer(complaintsContainer, card);
    }

    // PRIORITY ASSESSMENT DIALOG

    private void showPriorityAssessmentDialog(
            String complaintId,
            String currentPriority) {

        LinearLayout dialogLayout = new LinearLayout(this);
        dialogLayout.setOrientation(LinearLayout.VERTICAL);
        dialogLayout.setPadding(
                dp(22), dp(12), dp(22), dp(5)
        );

        TextView description = createText(
                "Assess the seriousness of this complaint and "
                        + "the percentage of area affected.",
                14,
                "#475467",
                false
        );

        dialogLayout.addView(description);

        TextView severityLabel = createText(
                "SEVERITY LEVEL",
                12,
                "#344054",
                true
        );

        LinearLayout.LayoutParams severityLabelParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        severityLabelParams.topMargin = dp(20);
        dialogLayout.addView(
                severityLabel,
                severityLabelParams
        );

        NumberPicker severityPicker = new NumberPicker(this);
        severityPicker.setMinValue(1);
        severityPicker.setMaxValue(5);
        severityPicker.setValue(3);
        severityPicker.setWrapSelectorWheel(false);

        severityPicker.setDisplayedValues(new String[]{
                "1 - Very Low",
                "2 - Low",
                "3 - Moderate",
                "4 - High",
                "5 - Very High"
        });

        dialogLayout.addView(severityPicker);

        TextView areaLabel = createText(
                "AFFECTED AREA PERCENTAGE",
                12,
                "#344054",
                true
        );

        LinearLayout.LayoutParams areaLabelParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        areaLabelParams.topMargin = dp(15);
        dialogLayout.addView(
                areaLabel,
                areaLabelParams
        );

        NumberPicker areaPicker = new NumberPicker(this);
        areaPicker.setMinValue(0);
        areaPicker.setMaxValue(100);
        areaPicker.setValue(20);
        areaPicker.setWrapSelectorWheel(false);

        dialogLayout.addView(areaPicker);

        TextView helpText = createText(
                "Severity: 1 = Very Low, 5 = Very High.\n"
                        + "Affected area: 0% to 100%.",
                12,
                "#667085",
                false
        );

        LinearLayout.LayoutParams helpParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        helpParams.topMargin = dp(12);
        dialogLayout.addView(helpText, helpParams);

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle("Priority Assessment")
                        .setView(dialogLayout)
                        .setPositiveButton(
                                "SUBMIT ASSESSMENT",
                                null
                        )
                        .setNegativeButton(
                                "CANCEL",
                                (d, which) -> d.dismiss()
                        )
                        .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        int severity = severityPicker.getValue();
                        int affectedArea = areaPicker.getValue();

                        dialog.getButton(
                                AlertDialog.BUTTON_POSITIVE
                        ).setEnabled(false);

                        submitPriorityAssessment(
                                complaintId,
                                severity,
                                affectedArea,
                                dialog
                        );
                    });
        });

        dialog.show();
    }

    // SUBMIT PRIORITY ASSESSMENT

    private void submitPriorityAssessment(
            String complaintId,
            int severityScore,
            int affectedAreaPercentage,
            AlertDialog dialog) {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                JSONObject request = new JSONObject();

                request.put("severityScore", severityScore);
                request.put(
                        "affectedAreaPercentage",
                        affectedAreaPercentage
                );

                URL url = buildUrl(
                        "/api/complaints/officer/"
                                + complaintId
                                + "/priority-assessment"
                );

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("PUT");
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                OutputStream outputStream =
                        connection.getOutputStream();

                outputStream.write(
                        request.toString().getBytes("UTF-8")
                );

                outputStream.flush();
                outputStream.close();

                int responseCode = connection.getResponseCode();

                InputStream responseStream;

                if (responseCode >= 200 && responseCode < 300) {
                    responseStream = connection.getInputStream();
                } else {
                    responseStream = connection.getErrorStream();
                }

                StringBuilder response = new StringBuilder();

                if (responseStream != null) {

                    BufferedReader reader =
                            new BufferedReader(
                                    new InputStreamReader(responseStream)
                            );

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();
                    responseStream.close();
                }

                if (responseCode >= 200 && responseCode < 300) {

                    mainHandler.post(() -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        dialog.dismiss();

                        Toast.makeText(
                                this,
                                "Priority assessment submitted successfully!",
                                Toast.LENGTH_LONG
                        ).show();

                        loadOfficerDashboard();
                    });

                } else {

                    String errorMessage =
                            "Assessment failed ("
                                    + responseCode
                                    + "): "
                                    + response;

                    mainHandler.post(() -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        dialog.getButton(
                                AlertDialog.BUTTON_POSITIVE
                        ).setEnabled(true);

                        Toast.makeText(
                                this,
                                errorMessage,
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    dialog.getButton(
                            AlertDialog.BUTTON_POSITIVE
                    ).setEnabled(true);

                    Toast.makeText(
                            this,
                            "Assessment error: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // PRIORITY COLORS

    private int getPriorityColor(String priority) {

        if (priority == null) {
            return Color.rgb(102, 112, 133);
        }

        switch (priority.toUpperCase()) {

            case "CRITICAL":
                return Color.rgb(185, 28, 28);

            case "HIGH":
                return Color.rgb(220, 38, 38);

            case "MEDIUM":
                return Color.rgb(217, 119, 6);

            case "LOW":
                return Color.rgb(22, 128, 61);

            default:
                return Color.rgb(102, 112, 133);
        }
    }

    // RESOLUTION PROOF UPLOAD

    private void uploadResolutionProof(
            String complaintId,
            Uri imageUri) {

        Toast.makeText(
                this,
                "Uploading resolution proof...",
                Toast.LENGTH_SHORT
        ).show();

        new Thread(() -> {

            HttpURLConnection connection = null;
            InputStream inputStream = null;

            try {

                String boundary =
                        "CivicAI-" + UUID.randomUUID();

                URL url = buildUrl(
                        "/api/complaints/officer/"
                                + complaintId
                                + "/resolve"
                );

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setUseCaches(false);

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                connection.setRequestProperty(
                        "Content-Type",
                        "multipart/form-data; boundary=" + boundary
                );

                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);

                DataOutputStream output =
                        new DataOutputStream(
                                connection.getOutputStream()
                        );

                String mimeType =
                        getContentResolver().getType(imageUri);

                if (mimeType == null ||
                        !mimeType.startsWith("image/")) {
                    mimeType = "image/jpeg";
                }

                String fileName = "resolution-proof.jpg";

                output.writeBytes("--" + boundary + "\r\n");
                output.writeBytes(
                        "Content-Disposition: form-data; name=\"image\"; filename=\""
                                + fileName + "\"\r\n"
                );
                output.writeBytes(
                        "Content-Type: " + mimeType + "\r\n\r\n"
                );

                inputStream =
                        getContentResolver().openInputStream(imageUri);

                if (inputStream == null) {
                    throw new Exception("Unable to read selected image");
                }

                byte[] buffer = new byte[4096];
                int bytesRead;

                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    output.write(buffer, 0, bytesRead);
                }

                output.writeBytes("\r\n");
                output.writeBytes("--" + boundary + "--\r\n");

                output.flush();
                output.close();

                int responseCode = connection.getResponseCode();

                InputStream responseStream;

                if (responseCode >= 200 && responseCode < 300) {
                    responseStream = connection.getInputStream();
                } else {
                    responseStream = connection.getErrorStream();
                }

                StringBuilder response = new StringBuilder();

                if (responseStream != null) {

                    BufferedReader reader =
                            new BufferedReader(
                                    new InputStreamReader(responseStream)
                            );

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();
                    responseStream.close();
                }

                if (responseCode >= 200 && responseCode < 300) {

                    mainHandler.post(() -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        pendingResolutionComplaintId = null;

                        Toast.makeText(
                                this,
                                "Resolution proof uploaded. Complaint resolved!",
                                Toast.LENGTH_LONG
                        ).show();

                        loadOfficerDashboard();
                    });

                } else {

                    String errorMessage =
                            "Upload failed (" + responseCode + "): "
                                    + response;

                    mainHandler.post(() -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        pendingResolutionComplaintId = null;

                        Toast.makeText(
                                this,
                                errorMessage,
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isFinishing() && !isDestroyed()) {

                        pendingResolutionComplaintId = null;

                        Toast.makeText(
                                this,
                                "Proof upload failed: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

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

    // INFORMATION BADGE

    private void addInfoBadge(
            LinearLayout card,
            String value,
            String backgroundColor,
            String textColor) {

        TextView badge = createText(
                value, 11, textColor, true
        );

        badge.setPadding(
                dp(12), dp(8), dp(12), dp(8)
        );

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor(backgroundColor));
        background.setCornerRadius(dp(20));

        badge.setBackground(background);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(10);
        badge.setLayoutParams(params);

        card.addView(badge);
    }

    // CARD DESIGN

    private LinearLayout createCard() {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(18), dp(18), dp(18), dp(18)
        );

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(18));
        background.setStroke(
                dp(1), Color.rgb(228, 234, 242)
        );

        card.setBackground(background);
        card.setElevation(dp(2));

        return card;
    }

    private void addCardToContainer(
            LinearLayout container,
            View card) {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, dp(15));
        container.addView(card, params);
    }

    // LABEL

    private void addLabel(
            LinearLayout card,
            String value,
            int topMargin) {

        TextView label = createText(
                value, 11, "#667085", true
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(topMargin);
        params.bottomMargin = dp(5);

        label.setLayoutParams(params);
        card.addView(label);
    }

    // ACTION BUTTON

    private TextView createActionButton(
            String value,
            String backgroundColor) {

        TextView button = createText(
                value, 14, "#FFFFFF", true
        );

        button.setGravity(Gravity.CENTER);

        button.setPadding(
                dp(15), dp(14), dp(15), dp(14)
        );

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor(backgroundColor));
        background.setCornerRadius(dp(12));

        button.setBackground(background);
        button.setClickable(true);
        button.setFocusable(true);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(18);
        button.setLayoutParams(params);

        return button;
    }

    // STATUS BADGE

    private TextView createStatusBadge(String status) {

        TextView badge = createText(
                status.replace("_", " "),
                11,
                "#1769D2",
                true
        );

        badge.setPadding(
                dp(12), dp(8), dp(12), dp(8)
        );

        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(25));

        if (status.equalsIgnoreCase("SUBMITTED")) {
            background.setColor(Color.rgb(229, 240, 255));
            badge.setTextColor(Color.rgb(23, 105, 210));

        } else if (status.equalsIgnoreCase("IN_PROGRESS")) {
            background.setColor(Color.rgb(255, 241, 218));
            badge.setTextColor(Color.rgb(184, 107, 0));

        } else if (status.equalsIgnoreCase("RESOLVED")) {
            background.setColor(Color.rgb(224, 247, 234));
            badge.setTextColor(Color.rgb(21, 128, 61));

        } else if (status.equalsIgnoreCase("REJECTED")) {
            background.setColor(Color.rgb(252, 232, 232));
            badge.setTextColor(Color.rgb(198, 40, 40));

        } else {
            background.setColor(Color.rgb(235, 239, 245));
            badge.setTextColor(GREY);
        }

        badge.setBackground(background);

        return badge;
    }

    // UPDATE STATUS

    private void updateComplaintStatus(
            String complaintId,
            String newStatus) {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = buildUrl(
                        "/api/complaints/officer/"
                                + complaintId
                                + "/status"
                );

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("PUT");
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Authorization", "Bearer " + token
                );

                connection.setRequestProperty(
                        "Content-Type", "application/json"
                );

                connection.setRequestProperty(
                        "Accept", "application/json"
                );

                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                JSONObject request = new JSONObject();
                request.put("status", newStatus);

                OutputStream outputStream =
                        connection.getOutputStream();

                outputStream.write(
                        request.toString().getBytes("UTF-8")
                );

                outputStream.flush();
                outputStream.close();

                int responseCode = connection.getResponseCode();

                if (responseCode >= 200 && responseCode < 300) {

                    mainHandler.post(() -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        Toast.makeText(
                                this,
                                "Complaint status updated to "
                                        + newStatus.replace("_", " "),
                                Toast.LENGTH_LONG
                        ).show();

                        loadOfficerDashboard();
                    });

                } else {

                    InputStream errorStream =
                            connection.getErrorStream();

                    StringBuilder error = new StringBuilder();

                    if (errorStream != null) {

                        BufferedReader reader =
                                new BufferedReader(
                                        new InputStreamReader(errorStream)
                                );

                        String line;

                        while ((line = reader.readLine()) != null) {
                            error.append(line);
                        }

                        reader.close();
                    }

                    String errorMessage =
                            "Update failed (" +
                                    responseCode + "): " + error;

                    mainHandler.post(() -> {

                        if (!isFinishing() && !isDestroyed()) {
                            Toast.makeText(
                                    this,
                                    errorMessage,
                                    Toast.LENGTH_LONG
                            ).show();

                            loadOfficerDashboard();
                        }
                    });
                }

            } catch (Exception e) {

                mainHandler.post(() -> {

                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(
                                this,
                                "Status update failed: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        loadOfficerDashboard();
                    }
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // LOAD COMPLAINT PHOTO

    private void loadComplaintImage(
            String complaintId,
            ImageView imageView) {

        new Thread(() -> {

            HttpURLConnection connection = null;
            InputStream inputStream = null;

            try {

                URL url = buildUrl(
                        "/api/complaints/"
                                + complaintId
                                + "/image"
                );

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");

                connection.setRequestProperty(
                        "Authorization", "Bearer " + token
                );

                connection.setRequestProperty(
                        "Accept", "image/*"
                );

                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);

                int responseCode = connection.getResponseCode();

                if (responseCode == HttpURLConnection.HTTP_OK) {

                    inputStream = connection.getInputStream();

                    Bitmap bitmap =
                            BitmapFactory.decodeStream(inputStream);

                    if (bitmap != null) {

                        mainHandler.post(() -> {

                            if (!isFinishing() && !isDestroyed()) {
                                imageView.setImageBitmap(bitmap);
                            }
                        });
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();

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

    // CREATE TEXT

    private TextView createText(
            String value,
            int size,
            String color,
            boolean bold) {

        TextView textView = new TextView(this);

        textView.setText(value);
        textView.setTextSize(size);

        textView.setTextColor(
                Color.parseColor(color)
        );

        if (bold) {
            textView.setTypeface(null, Typeface.BOLD);
        }

        return textView;
    }

    // DP

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    // BUILD SAFE URL

    private URL buildUrl(String endpoint) throws Exception {

        String cleanBaseUrl =
                BASE_URL.replaceAll("/+$", "");

        String cleanEndpoint =
                endpoint.replaceAll("^/+", "");

        return new URL(
                cleanBaseUrl + "/" + cleanEndpoint
        );
    }

    // GET REQUEST

    private String makeRequest(String endpoint)
            throws Exception {

        URL url = buildUrl(endpoint);

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        try {

            connection.setRequestMethod("GET");

            connection.setRequestProperty(
                    "Authorization", "Bearer " + token
            );

            connection.setRequestProperty(
                    "Accept", "application/json"
            );

            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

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

            if (responseCode < 200 || responseCode >= 300) {

                throw new Exception(
                        "Server error: " +
                                responseCode + " " + response
                );
            }

            return response.toString();

        } finally {
            connection.disconnect();
        }
    }
}
