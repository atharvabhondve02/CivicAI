
package com.civicai.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class Turning18GuideActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_turning18_guide);

        TextView btnBack = findViewById(R.id.btnTurning18Back);

        TextView btnVoter = findViewById(R.id.btnTurning18Voter);
        TextView btnDriving = findViewById(R.id.btnTurning18Driving);
        TextView btnPan = findViewById(R.id.btnTurning18Pan);
        TextView btnAadhaar = findViewById(R.id.btnTurning18Aadhaar);
        TextView btnPassport = findViewById(R.id.btnTurning18Passport);

        btnBack.setOnClickListener(v -> finish());

        btnVoter.setOnClickListener(v ->
                openWebsite("https://voters.eci.gov.in/"));

        btnDriving.setOnClickListener(v ->
                openWebsite("https://sarathi.parivahan.gov.in/"));

        btnPan.setOnClickListener(v ->
                openWebsite("https://www.incometax.gov.in/"));

        btnAadhaar.setOnClickListener(v ->
                openWebsite("https://uidai.gov.in/"));

        btnPassport.setOnClickListener(v ->
                openWebsite("https://www.passportindia.gov.in/"));
    }

    private void openWebsite(String url) {
        try {
            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(url)
            );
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
