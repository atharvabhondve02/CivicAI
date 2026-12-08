package com.civicai.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class VoterDetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voter_details);

        TextView btnBack = findViewById(R.id.btnVoterBack);
        TextView btnPortal = findViewById(R.id.btnVoterPortal);
        TextView btnSearch = findViewById(R.id.btnVoterSearch);

        btnBack.setOnClickListener(v -> finish());

        btnPortal.setOnClickListener(v ->
                openWebsite("https://voters.eci.gov.in/"));

        btnSearch.setOnClickListener(v ->
                openWebsite("https://electoralsearch.eci.gov.in/"));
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