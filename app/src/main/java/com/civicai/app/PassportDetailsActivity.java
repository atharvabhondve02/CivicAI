package com.civicai.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class PassportDetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passport_details);

        TextView btnBack = findViewById(R.id.btnPassportBack);
        TextView btnPortal = findViewById(R.id.btnPassportPortal);
        TextView btnDocuments = findViewById(R.id.btnPassportDocuments);

        btnBack.setOnClickListener(v -> finish());

        btnPortal.setOnClickListener(v ->
                openWebsite("https://www.passportindia.gov.in/"));

        btnDocuments.setOnClickListener(v ->
                openWebsite("https://www.passportindia.gov.in/psp/ListDocuments"));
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