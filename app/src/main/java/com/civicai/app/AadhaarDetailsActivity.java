package com.civicai.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class AadhaarDetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_aadhaar_details);

        TextView btnBack = findViewById(R.id.btnAadhaarBack);
        TextView btnUIDAI = findViewById(R.id.btnAadhaarUIDAI);
        TextView btnAppointment = findViewById(R.id.btnAadhaarAppointment);

        btnBack.setOnClickListener(v -> finish());

        btnUIDAI.setOnClickListener(v ->
                openWebsite("https://uidai.gov.in/"));

        btnAppointment.setOnClickListener(v ->
                openWebsite("https://bookappointment.uidai.gov.in/"));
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