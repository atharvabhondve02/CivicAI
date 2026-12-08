package com.civicai.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class CertificatesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_certificates);

        TextView btnBack = findViewById(R.id.btnCertificatesBack);
        TextView btnPortal = findViewById(R.id.btnCertificatesPortal);

        btnBack.setOnClickListener(v -> finish());

        btnPortal.setOnClickListener(v ->
                openWebsite("https://aaplesarkar.mahaonline.gov.in/"));
    }

    private void openWebsite(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Unable to open website",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}