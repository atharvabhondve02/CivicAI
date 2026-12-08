
package com.civicai.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class EmergencyServicesActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST = 501;

    private TextView btnEmergencyBack;
    private TextView btnCallPolice;
    private TextView btnCallAmbulance;
    private TextView btnCallFire;
    private TextView btnNearbyHospitals;
    private TextView btnNearbyPoliceStations;
    private TextView btnShareEmergencyLocation;

    private LocationManager locationManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emergency_services);

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        btnEmergencyBack = findViewById(R.id.btnEmergencyBack);
        btnCallPolice = findViewById(R.id.btnCallPolice);
        btnCallAmbulance = findViewById(R.id.btnCallAmbulance);
        btnCallFire = findViewById(R.id.btnCallFire);
        btnNearbyHospitals = findViewById(R.id.btnNearbyHospitals);
        btnNearbyPoliceStations = findViewById(R.id.btnNearbyPoliceStations);
        btnShareEmergencyLocation = findViewById(R.id.btnShareEmergencyLocation);

        btnEmergencyBack.setOnClickListener(v -> finish());

        btnCallPolice.setOnClickListener(v -> openDialer("112"));
        btnCallAmbulance.setOnClickListener(v -> openDialer("108"));
        btnCallFire.setOnClickListener(v -> openDialer("101"));

        btnNearbyHospitals.setOnClickListener(v ->
                openNearbyPlaces("hospital"));

        btnNearbyPoliceStations.setOnClickListener(v ->
                openNearbyPlaces("police station"));

        btnShareEmergencyLocation.setOnClickListener(v ->
                shareLocation());
    }

    private void openDialer(String number) {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + number));

        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this,
                    "Unable to open phone dialer",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void openNearbyPlaces(String place) {
        String query = Uri.encode(place + " near me");
        Uri uri = Uri.parse(
                "https://www.google.com/maps/search/?api=1&query=" + query
        );

        Intent intent = new Intent(Intent.ACTION_VIEW, uri);

        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this,
                    "Unable to open map",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void shareLocation() {

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST
            );
            return;
        }

        sendCurrentLocation();
    }

    private void sendCurrentLocation() {

        try {
            Location location = null;

            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED) {

                location = locationManager.getLastKnownLocation(
                        LocationManager.GPS_PROVIDER
                );
            }

            if (location == null &&
                    ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED) {

                location = locationManager.getLastKnownLocation(
                        LocationManager.NETWORK_PROVIDER
                );
            }

            if (location == null) {
                Toast.makeText(this,
                        "Location unavailable. Please enable GPS and try again.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            String mapsLink = "https://www.google.com/maps?q="
                    + location.getLatitude() + ","
                    + location.getLongitude();

            String message = "My current location:\n" + mapsLink;

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, message);

            startActivity(Intent.createChooser(
                    shareIntent,
                    "Share Emergency Location"
            ));

        } catch (Exception e) {
            Toast.makeText(this,
                    "Unable to get location",
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults
        );

        if (requestCode == LOCATION_PERMISSION_REQUEST) {

            boolean granted = false;

            for (int result : grantResults) {
                if (result == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                    break;
                }
            }

            if (granted) {
                sendCurrentLocation();
            } else {
                Toast.makeText(this,
                        "Location permission is required to share your location",
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}
