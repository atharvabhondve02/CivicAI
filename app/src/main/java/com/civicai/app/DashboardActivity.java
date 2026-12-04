package com.civicai.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class DashboardActivity extends AppCompatActivity {

    View btnScanProblem, btnMyComplaints, btnCivicMap;
    View btnCitizenServices, btnAIAssistant;
    View btnEmergency, btnRewards;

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

        btnScanProblem.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    ScanActivity.class
            );
            startActivity(intent);
        });

        btnMyComplaints.setOnClickListener(v ->
                showMessage("My Complaints screen coming next!"));

        btnCivicMap.setOnClickListener(v ->
                showMessage("Civic Map coming next!"));

        btnCitizenServices.setOnClickListener(v ->
                showMessage("Citizen Services coming next!"));

        btnAIAssistant.setOnClickListener(v ->
                showMessage("AI Assistant coming next!"));

        btnEmergency.setOnClickListener(v ->
                showMessage("Emergency Assistance coming next!"));

        btnRewards.setOnClickListener(v ->
                showMessage("Rewards screen coming next!"));
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
