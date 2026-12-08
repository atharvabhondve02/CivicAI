package com.civicai.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

public class IdentityServicesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_identity_services);

        TextView btnBack = findViewById(R.id.btnIdentityBack);

        CardView cardPAN = findViewById(R.id.cardPAN);
        CardView cardAadhaar = findViewById(R.id.cardAadhaar);
        CardView cardPassport = findViewById(R.id.cardPassport);
        CardView cardVoterID = findViewById(R.id.cardVoterID);

        btnBack.setOnClickListener(v -> finish());

        cardPAN.setOnClickListener(v -> {
            Intent intent = new Intent(
                    IdentityServicesActivity.this,
                    PanDetailsActivity.class
            );
            startActivity(intent);
        });

        cardAadhaar.setOnClickListener(v -> {
            Intent intent = new Intent(
                    IdentityServicesActivity.this,
                    AadhaarDetailsActivity.class
            );
            startActivity(intent);
        });

        cardPassport.setOnClickListener(v -> {
            Intent intent = new Intent(
                    IdentityServicesActivity.this,
                    PassportDetailsActivity.class
            );
            startActivity(intent);
        });

        cardVoterID.setOnClickListener(v -> {
            Intent intent = new Intent(
                    IdentityServicesActivity.this,
                    VoterDetailsActivity.class
            );
            startActivity(intent);
        });
    }
}