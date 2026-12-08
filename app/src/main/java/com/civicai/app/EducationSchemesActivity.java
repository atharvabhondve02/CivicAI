package com.civicai.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class EducationSchemesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_education_schemes);

        TextView btnBack = findViewById(R.id.btnEducationBack);
        TextView btnMahaDBT = findViewById(R.id.btnMahaDBT);
        TextView btnNSP = findViewById(R.id.btnNSP);

        btnBack.setOnClickListener(v -> finish());

        btnMahaDBT.setOnClickListener(v ->
                openWebsite("https://mahadbt2.maharashtra.gov.in/"));

        btnNSP.setOnClickListener(v ->
                openWebsite("https://scholarships.gov.in/Students"));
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