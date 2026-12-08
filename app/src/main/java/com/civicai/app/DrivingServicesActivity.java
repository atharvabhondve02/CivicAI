package com.civicai.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class DrivingServicesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driving_services);

        TextView btnBack = findViewById(R.id.btnDrivingBack);
        TextView btnSarathi = findViewById(R.id.btnDrivingSarathi);
        TextView btnMaharashtra = findViewById(R.id.btnDrivingMaharashtra);

        btnBack.setOnClickListener(v -> finish());

        btnSarathi.setOnClickListener(v ->
                openWebsite("https://sarathi.parivahan.gov.in/"));

        btnMaharashtra.setOnClickListener(v ->
                openWebsite("https://transport.maharashtra.gov.in/"));
    }

    private void openWebsite(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open website",
                    Toast.LENGTH_SHORT).show();
        }
    }
}