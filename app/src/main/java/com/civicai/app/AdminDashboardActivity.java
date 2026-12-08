
package com.civicai.app;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AdminDashboardActivity extends AppCompatActivity {

    private static final String BASE_URL = ApiConfig.BASE_URL;

    private String token;

    private TextView txtTotalCitizens;
    private TextView txtTotalOfficers;
    private TextView txtTotalComplaints;
    private TextView txtPendingComplaints;

    private LinearLayout departmentContainer;
    private LinearLayout adminComplaintsContainer;
    private LinearLayout adminOfficersContainer;

    private ScrollView adminScrollView;

    private TextView tabOverview;
    private TextView tabDepartments;
    private TextView tabOfficers;
    private TextView tabComplaints;

    private View sectionOverview;
    private View sectionDepartments;
    private View sectionOfficers;
    private View sectionComplaints;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private final int NAVY = Color.rgb(23, 43, 77);
    private final int BLUE = Color.rgb(23, 105, 210);
    private final int DARK = Color.rgb(35, 48, 65);
    private final int GREY = Color.rgb(113, 128, 150);

    private final int CRITICAL_COLOR = Color.rgb(190, 45, 45);
    private final int HIGH_COLOR = Color.rgb(210, 105, 20);
    private final int MEDIUM_COLOR = Color.rgb(190, 145, 25);
    private final int LOW_COLOR = Color.rgb(21, 153, 87);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        SharedPreferences preferences =
                getSharedPreferences(
                        "CivicAIPreferences",
                        MODE_PRIVATE
                );

        token = preferences.getString("JWT_TOKEN", "");

        txtTotalCitizens = findViewById(R.id.txtTotalCitizens);
        txtTotalOfficers = findViewById(R.id.txtTotalOfficers);
        txtTotalComplaints = findViewById(R.id.txtTotalComplaints);
        txtPendingComplaints = findViewById(R.id.txtPendingComplaints);

        departmentContainer =
                findViewById(R.id.departmentContainer);

        adminComplaintsContainer =
                findViewById(R.id.adminComplaintsContainer);

        adminOfficersContainer =
                findViewById(R.id.adminOfficersContainer);

        adminScrollView =
                findViewById(R.id.adminScrollView);

        tabOverview = findViewById(R.id.tabOverview);
        tabDepartments = findViewById(R.id.tabDepartments);
        tabOfficers = findViewById(R.id.tabOfficers);
        tabComplaints = findViewById(R.id.tabComplaints);

        sectionOverview = findViewById(R.id.sectionOverview);
        sectionDepartments = findViewById(R.id.sectionDepartments);
        sectionOfficers = findViewById(R.id.sectionOfficers);
        sectionComplaints = findViewById(R.id.sectionComplaints);

        if (token == null || token.isEmpty()) {
            android.widget.Toast.makeText(
                    this,
                    "Admin login required",
                    android.widget.Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        setupNavigation();
        loadDashboard();
    }

    // NAVIGATION TABS

    private void setupNavigation() {

        tabOverview.setOnClickListener(v ->
                navigateTo(sectionOverview, tabOverview));

        tabDepartments.setOnClickListener(v ->
                navigateTo(sectionDepartments, tabDepartments));

        tabOfficers.setOnClickListener(v ->
                navigateTo(sectionOfficers, tabOfficers));

        tabComplaints.setOnClickListener(v ->
                navigateTo(sectionComplaints, tabComplaints));
    }

    private void navigateTo(View section, TextView selectedTab) {

        int[] location = new int[2];
        section.getLocationOnScreen(location);

        int[] scrollLocation = new int[2];
        adminScrollView.getLocationOnScreen(scrollLocation);

        int targetY =
                adminScrollView.getScrollY()
                        + location[1]
                        - scrollLocation[1]
                        - 20;

        adminScrollView.smoothScrollTo(0, targetY);

        updateTabStyle(selectedTab);
    }

    private void updateTabStyle(TextView selectedTab) {

        TextView[] tabs = {
                tabOverview,
                tabDepartments,
                tabOfficers,
                tabComplaints
        };

        for (TextView tab : tabs) {

            GradientDrawable background =
                    new GradientDrawable();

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

            background.setStroke(
                    dp(1),
                    Color.rgb(220, 230, 243)
            );

            tab.setBackground(background);
        }
    }

    // LOAD DASHBOARD

    private void loadDashboard() {

        executor.execute(() -> {

            try {

                String response = apiRequest(
                        "/api/admin/dashboard/stats"
                );

                JSONObject stats = new JSONObject(response);

                mainHandler.post(() -> {

                    txtTotalCitizens.setText(
                            String.valueOf(stats.optInt("totalCitizens"))
                    );

                    txtTotalOfficers.setText(
                            String.valueOf(stats.optInt("totalOfficers"))
                    );

                    txtTotalComplaints.setText(
                            String.valueOf(stats.optInt("totalComplaints"))
                    );

                    txtPendingComplaints.setText(
                            String.valueOf(stats.optInt("pendingComplaints"))
                    );

                    updateEscalationOverview(stats);
                });

                loadPriorityStats();
                loadDepartments();
                loadAllOfficers();
                loadAllComplaints();

            } catch (Exception e) {

                showError(
                        "Dashboard loading failed: " + e.getMessage()
                );
            }
        });
    }

    // LOAD PRIORITY STATISTICS

    private void loadPriorityStats() {

        try {

            String response =
                    apiRequest("/api/admin/priority-stats");

            JSONObject priorityStats =
                    new JSONObject(response);

            mainHandler.post(() ->
                    updatePriorityOverview(priorityStats)
            );

        } catch (Exception e) {

            showError(
                    "Priority statistics loading failed: "
                            + e.getMessage()
            );
        }
    }

    // PRIORITY OVERVIEW CARD

    private void updatePriorityOverview(JSONObject stats) {

        if (sectionOverview == null ||
                !(sectionOverview.getParent() instanceof ViewGroup)) {
            return;
        }

        ViewGroup parent =
                (ViewGroup) sectionOverview.getParent();

        View existing =
                parent.findViewWithTag("priority_overview");

        if (existing != null) {
            parent.removeView(existing);
        }

        LinearLayout priorityCard = createCard();

        TextView heading = createLabel(
                "Complaint Priority Overview",
                18,
                NAVY,
                true
        );

        TextView subtitle = createLabel(
                "Priority distribution across all departments",
                13,
                GREY,
                false
        );

        priorityCard.addView(heading);
        priorityCard.addView(subtitle);

        int total = stats.optInt("totalComplaints");

        priorityCard.addView(createLabel(
                "Total Assessed Complaints: " + total,
                14,
                DARK,
                true
        ));

        priorityCard.addView(createPriorityRow(
                "CRITICAL Priority",
                stats.optInt("critical"),
                CRITICAL_COLOR,
                Color.rgb(255, 230, 230)
        ));

        priorityCard.addView(createPriorityRow(
                "HIGH Priority",
                stats.optInt("high"),
                HIGH_COLOR,
                Color.rgb(255, 238, 220)
        ));

        priorityCard.addView(createPriorityRow(
                "MEDIUM Priority",
                stats.optInt("medium"),
                MEDIUM_COLOR,
                Color.rgb(255, 248, 220)
        ));

        priorityCard.addView(createPriorityRow(
                "LOW Priority",
                stats.optInt("low"),
                LOW_COLOR,
                Color.rgb(225, 248, 235)
        ));

        priorityCard.addView(createLabel(
                "Department-wise Priority",
                16,
                NAVY,
                true
        ));

        JSONObject departments =
                stats.optJSONObject("departments");

        if (departments != null) {

            Iterator<String> keys = departments.keys();

            while (keys.hasNext()) {

                String departmentName = keys.next();

                JSONObject departmentStats =
                        departments.optJSONObject(departmentName);

                if (departmentStats == null) {
                    continue;
                }

                LinearLayout departmentBox =
                        new LinearLayout(this);

                departmentBox.setOrientation(
                        LinearLayout.VERTICAL
                );

                departmentBox.setPadding(
                        dp(12),
                        dp(10),
                        dp(12),
                        dp(10)
                );

                departmentBox.setBackground(
                        roundBackground(
                                Color.rgb(245, 248, 252),
                                12
                        )
                );

                TextView departmentTitle = createLabel(
                        departmentName,
                        14,
                        NAVY,
                        true
                );

                departmentBox.addView(departmentTitle);

                departmentBox.addView(createLabel(
                        "Total: " +
                                departmentStats.optInt("total"),
                        13,
                        DARK,
                        true
                ));

                departmentBox.addView(createDepartmentPriorityText(
                        "Critical: ",
                        departmentStats.optInt("critical"),
                        CRITICAL_COLOR
                ));

                departmentBox.addView(createDepartmentPriorityText(
                        "High: ",
                        departmentStats.optInt("high"),
                        HIGH_COLOR
                ));

                departmentBox.addView(createDepartmentPriorityText(
                        "Medium: ",
                        departmentStats.optInt("medium"),
                        MEDIUM_COLOR
                ));

                departmentBox.addView(createDepartmentPriorityText(
                        "Low: ",
                        departmentStats.optInt("low"),
                        LOW_COLOR
                ));

                LinearLayout.LayoutParams departmentParams =
                        new LinearLayout.LayoutParams(
                                -1,
                                -2
                        );

                departmentParams.setMargins(
                        0,
                        dp(10),
                        0,
                        0
                );

                priorityCard.addView(
                        departmentBox,
                        departmentParams
                );
            }
        }

        priorityCard.setTag("priority_overview");

        int overviewIndex =
                parent.indexOfChild(sectionOverview);

        View escalationCard =
                parent.findViewWithTag("escalation_overview");

        int insertIndex = overviewIndex + 1;

        if (escalationCard != null) {
            insertIndex = parent.indexOfChild(escalationCard) + 1;
        }

        ViewGroup.MarginLayoutParams params =
                new ViewGroup.MarginLayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(
                dp(16),
                dp(12),
                dp(16),
                dp(16)
        );

        parent.addView(
                priorityCard,
                Math.min(insertIndex, parent.getChildCount()),
                params
        );
    }

    private View createPriorityRow(
            String title,
            int count,
            int textColor,
            int backgroundColor
    ) {

        LinearLayout row = new LinearLayout(this);

        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        row.setPadding(
                dp(12),
                dp(12),
                dp(12),
                dp(12)
        );

        row.setBackground(
                roundBackground(backgroundColor, 12)
        );

        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(-1, -2);

        rowParams.setMargins(0, dp(9), 0, 0);

        TextView name = createLabel(
                title,
                14,
                DARK,
                true
        );

        LinearLayout.LayoutParams nameParams =
                new LinearLayout.LayoutParams(0, -2, 1);

        row.addView(name, nameParams);

        TextView value = createLabel(
                String.valueOf(count),
                19,
                textColor,
                true
        );

        value.setGravity(Gravity.CENTER);

        row.addView(value);

        row.setLayoutParams(rowParams);

        return row;
    }

    private TextView createDepartmentPriorityText(
            String title,
            int count,
            int color
    ) {

        TextView text = createLabel(
                title + count,
                12,
                color,
                true
        );

        return text;
    }

    // ESCALATION OVERVIEW

    private void updateEscalationOverview(JSONObject stats) {

        if (sectionOverview == null) {
            return;
        }

        if (!(sectionOverview.getParent() instanceof ViewGroup)) {
            return;
        }

        ViewGroup parent =
                (ViewGroup) sectionOverview.getParent();

        View existing =
                parent.findViewWithTag("escalation_overview");

        if (existing != null) {
            parent.removeView(existing);
        }

        LinearLayout escalationCard = new LinearLayout(this);

        escalationCard.setOrientation(LinearLayout.VERTICAL);
        escalationCard.setPadding(
                dp(18), dp(18), dp(18), dp(18)
        );

        escalationCard.setBackground(
                roundBackground(Color.WHITE, 18)
        );

        escalationCard.setElevation(dp(2));

        TextView heading = createLabel(
                "Complaint Escalation Overview",
                18,
                NAVY,
                true
        );

        TextView subtitle = createLabel(
                "Monitor complaints based on pending duration",
                13,
                GREY,
                false
        );

        escalationCard.addView(heading);
        escalationCard.addView(subtitle);

        escalationCard.addView(createEscalationRow(
                "Warning (24+ hours)",
                stats.optInt("warningComplaints"),
                Color.rgb(190, 125, 20),
                Color.rgb(255, 245, 220)
        ));

        escalationCard.addView(createEscalationRow(
                "Overdue (48+ hours)",
                stats.optInt("overdueComplaints"),
                Color.rgb(210, 105, 20),
                Color.rgb(255, 235, 220)
        ));

        escalationCard.addView(createEscalationRow(
                "Critical (72+ hours)",
                stats.optInt("criticalComplaints"),
                Color.rgb(190, 45, 45),
                Color.rgb(255, 230, 230)
        ));

        escalationCard.addView(createEscalationRow(
                "Total Escalated",
                stats.optInt("escalatedComplaints"),
                Color.rgb(125, 65, 180),
                Color.rgb(243, 232, 255)
        ));

        escalationCard.setTag("escalation_overview");

        int overviewIndex =
                parent.indexOfChild(sectionOverview);

        View priorityCard =
                parent.findViewWithTag("priority_overview");

        int insertIndex = overviewIndex + 1;

        if (priorityCard != null) {
            insertIndex = parent.indexOfChild(priorityCard);
        }

        ViewGroup.MarginLayoutParams params =
                new ViewGroup.MarginLayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(
                dp(16),
                dp(12),
                dp(16),
                dp(16)
        );

        parent.addView(
                escalationCard,
                Math.min(insertIndex, parent.getChildCount()),
                params
        );
    }

    private View createEscalationRow(
            String title,
            int count,
            int textColor,
            int backgroundColor
    ) {

        LinearLayout row = new LinearLayout(this);

        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        row.setPadding(
                dp(12), dp(12), dp(12), dp(12)
        );

        row.setBackground(
                roundBackground(backgroundColor, 12)
        );

        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(-1, -2);

        rowParams.setMargins(0, dp(12), 0, 0);

        TextView name = new TextView(this);
        name.setText(title);
        name.setTextSize(14);
        name.setTextColor(DARK);
        name.setTypeface(null, Typeface.BOLD);

        LinearLayout.LayoutParams nameParams =
                new LinearLayout.LayoutParams(0, -2, 1);

        row.addView(name, nameParams);

        TextView value = new TextView(this);
        value.setText(String.valueOf(count));
        value.setTextSize(19);
        value.setTextColor(textColor);
        value.setTypeface(null, Typeface.BOLD);
        value.setGravity(Gravity.CENTER);

        row.addView(value);

        row.setLayoutParams(rowParams);

        return row;
    }

    // GET API REQUEST - FIXED URL

    private String apiRequest(String endpoint) throws Exception {

        String cleanBaseUrl = BASE_URL.replaceAll("/+$", "");
        String cleanEndpoint = endpoint.replaceAll("^/+", "");

        URL url = new URL(cleanBaseUrl + "/" + cleanEndpoint);

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        try {

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            connection.setRequestProperty(
                    "Authorization",
                    "Bearer " + token
            );

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            int responseCode = connection.getResponseCode();

            InputStream inputStream;

            if (responseCode >= 200 && responseCode < 300) {
                inputStream = connection.getInputStream();
            } else {
                inputStream = connection.getErrorStream();
            }

            String response = readResponse(inputStream);

            if (responseCode < 200 || responseCode >= 300) {
                throw new Exception(
                        "HTTP " + responseCode + ": " + response
                );
            }

            return response;

        } finally {
            connection.disconnect();
        }
    }

    // POST API REQUEST - FIXED URL

    private String postApiRequest(
            String endpoint,
            JSONObject requestBody
    ) throws Exception {

        String cleanBaseUrl = BASE_URL.replaceAll("/+$", "");
        String cleanEndpoint = endpoint.replaceAll("^/+", "");

        URL url = new URL(cleanBaseUrl + "/" + cleanEndpoint);

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        try {

            connection.setRequestMethod("POST");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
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

            OutputStream outputStream =
                    connection.getOutputStream();

            outputStream.write(
                    requestBody.toString().getBytes(StandardCharsets.UTF_8)
            );

            outputStream.flush();
            outputStream.close();

            int responseCode = connection.getResponseCode();

            InputStream inputStream;

            if (responseCode >= 200 && responseCode < 300) {
                inputStream = connection.getInputStream();
            } else {
                inputStream = connection.getErrorStream();
            }

            String response = readResponse(inputStream);

            if (responseCode < 200 || responseCode >= 300) {
                throw new Exception(
                        "HTTP " + responseCode + ": " + response
                );
            }

            return response;

        } finally {
            connection.disconnect();
        }
    }

    // READ RESPONSE

    private String readResponse(InputStream inputStream)
            throws Exception {

        if (inputStream == null) {
            return "";
        }

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        inputStream,
                        StandardCharsets.UTF_8
                )
        );

        StringBuilder result = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            result.append(line);
        }

        reader.close();

        return result.toString();
    }

    // LOAD DEPARTMENTS

    private void loadDepartments() {

        try {

            String response =
                    apiRequest("/api/admin/departments");

            JSONObject departments =
                    new JSONObject(response);

            mainHandler.post(() -> {

                departmentContainer.removeAllViews();

                Iterator<String> keys = departments.keys();

                while (keys.hasNext()) {

                    String department = keys.next();

                    long count = departments.optLong(
                            department,
                            0
                    );

                    LinearLayout card = createCard();

                    LinearLayout row = new LinearLayout(this);

                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setOrientation(LinearLayout.HORIZONTAL);

                    TextView icon = new TextView(this);
                    icon.setText("🏢");
                    icon.setTextSize(23);
                    icon.setGravity(Gravity.CENTER);

                    icon.setBackground(roundBackground(
                            Color.rgb(229, 240, 255),
                            14
                    ));

                    row.addView(
                            icon,
                            new LinearLayout.LayoutParams(
                                    dp(48),
                                    dp(48)
                            )
                    );

                    TextView name = new TextView(this);
                    name.setText(department);
                    name.setTextSize(15);
                    name.setTextColor(NAVY);
                    name.setTypeface(null, Typeface.BOLD);

                    LinearLayout.LayoutParams nameParams =
                            new LinearLayout.LayoutParams(0, -2, 1);

                    nameParams.setMargins(dp(14), 0, dp(8), 0);

                    row.addView(name, nameParams);

                    TextView countText = new TextView(this);
                    countText.setText(String.valueOf(count));
                    countText.setTextSize(17);
                    countText.setTextColor(BLUE);
                    countText.setTypeface(null, Typeface.BOLD);
                    countText.setGravity(Gravity.CENTER);

                    countText.setBackground(roundBackground(
                            Color.rgb(229, 240, 255),
                            20
                    ));

                    countText.setPadding(
                            dp(16), dp(8), dp(16), dp(8)
                    );

                    row.addView(countText);
                    card.addView(row);

                    addCardToContainer(departmentContainer, card);
                }
            });

        } catch (Exception e) {
            showError("Department loading failed: " + e.getMessage());
        }
    }

    // LOAD OFFICERS

    private void loadAllOfficers() {

        try {

            String response =
                    apiRequest("/api/admin/officers");

            JSONArray officers = new JSONArray(response);

            mainHandler.post(() -> {

                adminOfficersContainer.removeAllViews();

                Button addOfficerButton = new Button(this);
                addOfficerButton.setText("+ Add New Officer");
                addOfficerButton.setTextColor(Color.WHITE);
                addOfficerButton.setTextSize(14);
                addOfficerButton.setAllCaps(false);

                addOfficerButton.setBackground(roundBackground(
                        BLUE,
                        14
                ));

                LinearLayout.LayoutParams buttonParams =
                        new LinearLayout.LayoutParams(-1, dp(52));

                buttonParams.setMargins(0, 0, 0, dp(16));

                adminOfficersContainer.addView(
                        addOfficerButton,
                        buttonParams
                );

                addOfficerButton.setOnClickListener(
                        v -> showAddOfficerDialog()
                );

                if (officers.length() == 0) {
                    adminOfficersContainer.addView(
                            createLabel(
                                    "No officers registered yet.",
                                    14,
                                    GREY,
                                    false
                            )
                    );
                    return;
                }

                for (int i = 0; i < officers.length(); i++) {

                    JSONObject officer = officers.optJSONObject(i);

                    if (officer == null) {
                        continue;
                    }

                    String id = officer.optString("id", "");
                    String name = officer.optString("name", "Unknown");

                    String email = officer.optString(
                            "email",
                            "Not available"
                    );

                    String role = officer.optString("role", "OFFICER");

                    LinearLayout card = createCard();

                    card.addView(createLabel(name, 18, NAVY, true));

                    card.addView(createLabel(
                            "Email: " + email,
                            14,
                            GREY,
                            false
                    ));

                    card.addView(createLabel(
                            "Role: " + role,
                            13,
                            Color.rgb(21, 153, 87),
                            true
                    ));

                    card.addView(createLabel(
                            "Officer ID: " + id,
                            12,
                            GREY,
                            false
                    ));

                    addCardToContainer(adminOfficersContainer, card);
                }
            });

        } catch (Exception e) {
            showError("Officer loading failed: " + e.getMessage());
        }
    }

    // ADD OFFICER DIALOG

    private void showAddOfficerDialog() {

        LinearLayout form = new LinearLayout(this);

        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText nameInput = createInput(
                "Officer Name",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_FLAG_CAP_WORDS
        );

        EditText emailInput = createInput(
                "Email Address",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        EditText phoneInput = createInput(
                "Phone Number (Optional)",
                InputType.TYPE_CLASS_PHONE
        );

        EditText passwordInput = createInput(
                "Temporary Password",
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        TextView departmentLabel = createLabel(
                "Select Department",
                14,
                DARK,
                true
        );

        Spinner departmentSpinner = new Spinner(this);

        String[] departmentList = {
                "Sanitation Department",
                "Road Department",
                "Electrical Department",
                "Water Supply Department",
                "Drainage Department"
        };

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        departmentList
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        departmentSpinner.setAdapter(adapter);

        form.addView(nameInput);
        form.addView(emailInput);
        form.addView(phoneInput);
        form.addView(passwordInput);
        form.addView(departmentLabel);
        form.addView(departmentSpinner);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Add New Officer")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Create Officer", null)
                .create();

        dialog.setOnShowListener(d -> {

            Button createButton =
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE);

            createButton.setOnClickListener(v -> {

                String name = nameInput.getText().toString().trim();
                String email = emailInput.getText().toString().trim();
                String phone = phoneInput.getText().toString().trim();
                String password = passwordInput.getText().toString();

                String department =
                        departmentSpinner.getSelectedItem().toString();

                if (name.isEmpty() ||
                        email.isEmpty() ||
                        password.isEmpty()) {

                    android.widget.Toast.makeText(
                            this,
                            "Please fill all required fields",
                            android.widget.Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                if (password.length() < 8) {

                    android.widget.Toast.makeText(
                            this,
                            "Temporary password must be at least 8 characters",
                            android.widget.Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                createOfficer(
                        name,
                        email,
                        phone,
                        password,
                        department
                );

                dialog.dismiss();
            });
        });

        dialog.show();
    }

    private EditText createInput(String hint, int inputType) {

        EditText input = new EditText(this);
        input.setHint(hint);
        input.setInputType(inputType);
        input.setTextSize(15);
        input.setSingleLine(true);

        return input;
    }

    // CREATE OFFICER

    private void createOfficer(
            String name,
            String email,
            String phone,
            String password,
            String department
    ) {

        executor.execute(() -> {

            try {

                JSONObject requestBody = new JSONObject();

                requestBody.put("name", name);
                requestBody.put("email", email);
                requestBody.put("phone", phone);
                requestBody.put("password", password);
                requestBody.put("department", department);

                String response = postApiRequest(
                        "/api/users/admin/create-officer",
                        requestBody
                );

                JSONObject result = new JSONObject(response);

                String message = result.optString(
                        "message",
                        "Officer account created successfully"
                );

                mainHandler.post(() -> {

                    android.widget.Toast.makeText(
                            AdminDashboardActivity.this,
                            message,
                            android.widget.Toast.LENGTH_LONG
                    ).show();

                    loadDashboard();
                });

            } catch (Exception e) {
                showError("Officer creation failed: " + e.getMessage());
            }
        });
    }

    // LOAD ALL COMPLAINTS

    private void loadAllComplaints() {

        try {

            String response =
                    apiRequest("/api/admin/complaints");

            JSONArray complaints = new JSONArray(response);

            mainHandler.post(() -> {

                adminComplaintsContainer.removeAllViews();

                if (complaints.length() == 0) {

                    adminComplaintsContainer.addView(
                            createLabel(
                                    "No complaints available.",
                                    14,
                                    GREY,
                                    false
                            )
                    );

                    return;
                }

                for (int i = 0; i < complaints.length(); i++) {

                    JSONObject complaint =
                            complaints.optJSONObject(i);

                    if (complaint == null) {
                        continue;
                    }

                    String category = complaint.optString(
                            "category",
                            "Unknown"
                    );

                    String description = complaint.optString(
                            "description",
                            "No description available"
                    );

                    String location = complaint.optString(
                            "location",
                            "Not available"
                    );

                    String department = complaint.optString(
                            "department",
                            "Not assigned"
                    );

                    String status = complaint.optString(
                            "status",
                            "SUBMITTED"
                    );

                    String id = complaint.optString("id", "");

                    double confidence =
                            complaint.optDouble("aiConfidence", 0);

                    int reportCount =
                            complaint.optInt("reportCount", 1);

                    int escalationLevel =
                            complaint.optInt("escalationLevel", 0);

                    long pendingHours =
                            complaint.optLong("pendingHours", 0);

                    double priorityScore =
                            complaint.optDouble("priorityScore", 0);

                    String priorityLevel =
                            complaint.optString("priorityLevel", "LOW");

                    LinearLayout card = createCard();

                    card.addView(createLabel(
                            "COMPLAINT #" + id,
                            12,
                            GREY,
                            true
                    ));

                    card.addView(createLabel(
                            category,
                            19,
                            Color.rgb(20, 30, 48),
                            true
                    ));

                    TextView statusBadge = createLabel(
                            status.replace("_", " "),
                            11,
                            BLUE,
                            true
                    );

                    statusBadge.setBackground(roundBackground(
                            Color.rgb(225, 239, 255),
                            25
                    ));

                    statusBadge.setPadding(
                            dp(14), dp(8), dp(14), dp(8)
                    );

                    LinearLayout.LayoutParams badgeParams =
                            new LinearLayout.LayoutParams(-2, -2);

                    badgeParams.setMargins(0, dp(10), 0, dp(10));

                    card.addView(statusBadge, badgeParams);

                    card.addView(createLabel(
                            "Priority: " + priorityLevel +
                                    " (" + priorityScore + "/100)",
                            14,
                            getPriorityColor(priorityLevel),
                            true
                    ));

                    card.addView(createLabel(
                            "Description: " + description,
                            14,
                            DARK,
                            false
                    ));

                    card.addView(createLabel(
                            "Location: " + location,
                            13,
                            GREY,
                            false
                    ));

                    card.addView(createLabel(
                            "Department: " + department,
                            13,
                            DARK,
                            true
                    ));

                    card.addView(createLabel(
                            "AI Confidence: " + confidence + "%",
                            12,
                            GREY,
                            false
                    ));

                    card.addView(createLabel(
                            "Citizen Reports: " + reportCount,
                            13,
                            BLUE,
                            true
                    ));

                    if ("SUBMITTED".equals(status) ||
                            "IN_PROGRESS".equals(status)) {

                        card.addView(createLabel(
                                "Pending Duration: " +
                                        pendingHours + " hours",
                                13,
                                DARK,
                                true
                        ));
                    }

                    if (escalationLevel > 0) {

                        String escalationText;
                        int escalationColor;

                        if (escalationLevel >= 3) {
                            escalationText = "CRITICAL ESCALATION";
                            escalationColor = Color.rgb(190, 45, 45);
                        } else if (escalationLevel == 2) {
                            escalationText = "OVERDUE ESCALATION";
                            escalationColor = Color.rgb(210, 105, 20);
                        } else {
                            escalationText = "WARNING";
                            escalationColor = Color.rgb(190, 125, 20);
                        }

                        card.addView(createLabel(
                                escalationText,
                                13,
                                escalationColor,
                                true
                        ));
                    }

                    addCardToContainer(
                            adminComplaintsContainer,
                            card
                    );
                }
            });

        } catch (Exception e) {
            showError("Complaints loading failed: " + e.getMessage());
        }
    }

    private int getPriorityColor(String priority) {

        if ("CRITICAL".equalsIgnoreCase(priority)) {
            return CRITICAL_COLOR;
        }

        if ("HIGH".equalsIgnoreCase(priority)) {
            return HIGH_COLOR;
        }

        if ("MEDIUM".equalsIgnoreCase(priority)) {
            return MEDIUM_COLOR;
        }

        return LOW_COLOR;
    }

    // COMMON CARD

    private LinearLayout createCard() {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));

        card.setBackground(roundBackground(
                Color.WHITE,
                18
        ));

        card.setElevation(dp(2));

        return card;
    }

    private void addCardToContainer(
            LinearLayout container,
            View card
    ) {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 0, 0, dp(14));

        container.addView(card, params);
    }

    // TEXT LABEL

    private TextView createLabel(
            String text,
            int size,
            int color,
            boolean bold
    ) {

        TextView label = new TextView(this);

        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);

        if (bold) {
            label.setTypeface(null, Typeface.BOLD);
        }

        label.setPadding(0, dp(4), 0, dp(4));

        return label;
    }

    // ROUNDED BACKGROUND

    private GradientDrawable roundBackground(
            int color,
            int radius
    ) {

        GradientDrawable background =
                new GradientDrawable();

        background.setColor(color);
        background.setCornerRadius(dp(radius));

        return background;
    }

    // DP CONVERSION

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    // ERROR MESSAGE

    private void showError(String message) {

        mainHandler.post(() ->
                android.widget.Toast.makeText(
                        AdminDashboardActivity.this,
                        message,
                        android.widget.Toast.LENGTH_LONG
                ).show()
        );
    }

    @Override
    protected void onDestroy() {

        super.onDestroy();
        executor.shutdownNow();
    }
}
