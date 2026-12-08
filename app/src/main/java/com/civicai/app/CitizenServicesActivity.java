
package com.civicai.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class CitizenServicesActivity extends AppCompatActivity {

    private LinearLayout cardTurning18;
    private LinearLayout cardIdentityServices;
    private LinearLayout cardDrivingServices;
    private LinearLayout cardCertificates;
    private LinearLayout cardEducationSchemes;
    private LinearLayout cardNearbyOffices;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_citizen_services);

        // Search bar
        EditText etServiceSearch = findViewById(R.id.etServiceSearch);

        // Service cards
        cardTurning18 = findViewById(R.id.cardTurning18);
        cardIdentityServices = findViewById(R.id.cardIdentityServices);
        cardDrivingServices = findViewById(R.id.cardDrivingServices);
        cardCertificates = findViewById(R.id.cardCertificates);
        cardEducationSchemes = findViewById(R.id.cardEducationSchemes);
        cardNearbyOffices = findViewById(R.id.cardNearbyOffices);

        // Back button
        TextView btnBack = findViewById(R.id.btnServicesBack);

        btnBack.setOnClickListener(v -> finish());

        // Turning 18 Guide
        cardTurning18.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CitizenServicesActivity.this,
                    Turning18GuideActivity.class
            );
            startActivity(intent);
        });

        // Identity Services
        cardIdentityServices.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CitizenServicesActivity.this,
                    IdentityServicesActivity.class
            );
            startActivity(intent);
        });

        // Driving Services
        cardDrivingServices.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CitizenServicesActivity.this,
                    DrivingServicesActivity.class
            );
            startActivity(intent);
        });

        // Government Certificates
        cardCertificates.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CitizenServicesActivity.this,
                    CertificatesActivity.class
            );
            startActivity(intent);
        });

        // Education and Government Schemes
        cardEducationSchemes.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CitizenServicesActivity.this,
                    EducationSchemesActivity.class
            );
            startActivity(intent);
        });

        // Nearby Government Offices
        cardNearbyOffices.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CitizenServicesActivity.this,
                    NearbyOfficesActivity.class
            );
            startActivity(intent);
        });

        // Search functionality
        etServiceSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
                filterServices(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // Filter service cards
    private void filterServices(String searchText) {

        String query = searchText.trim().toLowerCase();

        setCardVisibility(
                cardTurning18,
                query,
                "turning 18 guide 18 years adult young voter"
        );

        setCardVisibility(
                cardIdentityServices,
                query,
                "identity pan aadhaar aadhar passport voter id documents"
        );

        setCardVisibility(
                cardDrivingServices,
                query,
                "driving licence license learner rto transport vehicle"
        );

        setCardVisibility(
                cardCertificates,
                query,
                "certificate certificates domicile income caste birth non creamy layer"
        );

        setCardVisibility(
                cardEducationSchemes,
                query,
                "education scholarship schemes mahadbt nsp student benefits"
        );

        setCardVisibility(
                cardNearbyOffices,
                query,
                "nearby offices government aadhaar passport rto post aaple sarkar municipal"
        );
    }

    private void setCardVisibility(
            LinearLayout card,
            String query,
            String keywords
    ) {

        if (query.isEmpty() || keywords.contains(query)) {
            card.setVisibility(View.VISIBLE);
        } else {
            card.setVisibility(View.GONE);
        }
    }
}
