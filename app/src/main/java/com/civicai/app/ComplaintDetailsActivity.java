
package com.civicai.app;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ComplaintDetailsActivity extends AppCompatActivity {

    TextView tvCategory;
    EditText etDescription, etLocation;
    Button btnContinue, btnGetLocation;

    String category;
    String latitude = "";
    String longitude = "";
    String selectedImagePath = "";

    Float aiConfidence = null;

    private static final String BASE_URL = ApiConfig.BASE_URL + "api/complaints/submit";

    private static final int MAX_IMAGE_SIZE = 5 * 1024 * 1024;
    private static final int LOCATION_PERMISSION_REQUEST = 100;

    private boolean updatingLocationText = false;

    private LocationManager locationManager;
    private LocationListener locationListener;

    private final Handler locationHandler =
            new Handler(Looper.getMainLooper());

    private Runnable locationTimeout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_complaint_details);

        tvCategory = findViewById(R.id.tvSelectedCategory);
        etDescription = findViewById(R.id.etDescription);
        etLocation = findViewById(R.id.etManualLocation);
        btnContinue = findViewById(R.id.btnContinue);
        btnGetLocation = findViewById(R.id.btnGetLocation);

        TextView btnBack = findViewById(R.id.btnBack);

        category = getIntent().getStringExtra("CATEGORY");

        if (category == null) {
            category = "Other";
        }

        selectedImagePath = getIntent().getStringExtra("IMAGE_PATH");

        if (getIntent().hasExtra("AI_CONFIDENCE")) {
            aiConfidence = getIntent().getFloatExtra(
                    "AI_CONFIDENCE", 0f
            );
        }

        tvCategory.setText("Category: " + category);

        btnContinue.setOnClickListener(v -> submitComplaint());

        btnGetLocation.setOnClickListener(v -> getCurrentLocation());

        btnBack.setOnClickListener(v -> finish());

        // Clear old coordinates when the user edits the address.
        etLocation.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                if (!updatingLocationText) {
                    latitude = "";
                    longitude = "";
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // GET CURRENT LOCATION USING GPS AND NETWORK
    private void getCurrentLocation() {

        boolean finePermission =
                ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!finePermission && !coarsePermission) {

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

        locationManager = (LocationManager)
                getSystemService(LOCATION_SERVICE);

        if (locationManager == null) {

            Toast.makeText(
                    this,
                    "Location service unavailable.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        removeLocationUpdates();

        btnGetLocation.setEnabled(false);
        btnGetLocation.setText("GETTING LOCATION...");

        try {

            locationListener = new LocationListener() {

                @Override
                public void onLocationChanged(Location location) {

                    if (location == null) {
                        return;
                    }

                    if (locationTimeout != null) {
                        locationHandler.removeCallbacks(locationTimeout);
                    }

                    removeLocationUpdates();

                    handleLocationResult(location);
                }

                @Override
                public void onProviderDisabled(String provider) {
                    // Other provider may still provide location.
                }

                @Override
                public void onProviderEnabled(String provider) {
                }

                @Override
                public void onStatusChanged(
                        String provider,
                        int status,
                        Bundle extras) {
                }
            };

            boolean requestStarted = false;

            // Request GPS when precise permission is available.
            if (finePermission &&
                    locationManager.isProviderEnabled(
                            LocationManager.GPS_PROVIDER)) {

                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        1000,
                        0,
                        locationListener,
                        Looper.getMainLooper()
                );

                requestStarted = true;
            }

            // Also request network-based location.
            if (locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER)) {

                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        1000,
                        0,
                        locationListener,
                        Looper.getMainLooper()
                );

                requestStarted = true;
            }

            if (!requestStarted) {

                removeLocationUpdates();

                Toast.makeText(
                        this,
                        "Enable Location on your phone.",
                        Toast.LENGTH_LONG
                ).show();

                return;
            }

            // Wait up to 20 seconds.
            locationTimeout = () -> {

                Location lastLocation = getRecentLocation();

                removeLocationUpdates();

                if (lastLocation != null) {

                    Toast.makeText(
                            this,
                            "Using your recent phone location.",
                            Toast.LENGTH_SHORT
                    ).show();

                    handleLocationResult(lastLocation);

                } else {

                    resetLocationButton();

                    Toast.makeText(
                            this,
                            "Location not received. Try outdoors or enter the address manually.",
                            Toast.LENGTH_LONG
                    ).show();
                }
            };

            locationHandler.postDelayed(locationTimeout, 20000);

        } catch (SecurityException e) {

            removeLocationUpdates();

            Toast.makeText(
                    this,
                    "Location permission is required.",
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {

            removeLocationUpdates();

            Toast.makeText(
                    this,
                    "Unable to get location: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // GET THE MOST RECENT CACHED LOCATION
    private Location getRecentLocation() {

        Location bestLocation = null;

        try {

            boolean finePermission =
                    ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED;

            boolean coarsePermission =
                    ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED;

            if (finePermission) {

                bestLocation = locationManager.getLastKnownLocation(
                        LocationManager.GPS_PROVIDER
                );
            }

            if (finePermission || coarsePermission) {

                Location networkLocation =
                        locationManager.getLastKnownLocation(
                                LocationManager.NETWORK_PROVIDER
                        );

                if (networkLocation != null &&
                        (bestLocation == null ||
                                networkLocation.getTime() >
                                        bestLocation.getTime())) {

                    bestLocation = networkLocation;
                }
            }

        } catch (Exception ignored) {
        }

        if (bestLocation != null &&
                System.currentTimeMillis() -
                        bestLocation.getTime() <= 300000) {

            return bestLocation;
        }

        return null;
    }

    // HANDLE RECEIVED LOCATION
    private void handleLocationResult(Location location) {

        latitude = String.valueOf(location.getLatitude());
        longitude = String.valueOf(location.getLongitude());

        if (location.hasAccuracy()) {

            Toast.makeText(
                    this,
                    "Location accuracy: approximately ±"
                            + Math.round(location.getAccuracy())
                            + " metres",
                    Toast.LENGTH_LONG
            ).show();
        }

        getAddressFromCoordinates(location);
    }

    // CONVERT COORDINATES INTO ADDRESS
    private void getAddressFromCoordinates(Location location) {

        new Thread(() -> {

            String addressText = "";

            try {

                Geocoder geocoder = new Geocoder(
                        ComplaintDetailsActivity.this,
                        Locale.getDefault()
                );

                List<Address> addresses = geocoder.getFromLocation(
                        location.getLatitude(),
                        location.getLongitude(),
                        1
                );

                if (addresses != null && !addresses.isEmpty()) {

                    addressText = addresses.get(0).getAddressLine(0);
                }

            } catch (Exception ignored) {
                addressText = "";
            }

            final String finalAddress = addressText;

            runOnUiThread(() -> {

                updatingLocationText = true;

                if (finalAddress != null &&
                        !finalAddress.trim().isEmpty()) {

                    etLocation.setText(finalAddress);

                } else {

                    etLocation.setText(
                            "Latitude: " + latitude +
                                    ", Longitude: " + longitude
                    );
                }

                updatingLocationText = false;

                resetLocationButton();
            });

        }).start();
    }

    // RESET LOCATION BUTTON
    private void resetLocationButton() {

        btnGetLocation.setEnabled(true);

        btnGetLocation.setText(
                "USE MY CURRENT LOCATION"
        );
    }

    // REMOVE LOCATION UPDATES
    private void removeLocationUpdates() {

        if (locationManager != null && locationListener != null) {

            try {

                locationManager.removeUpdates(locationListener);

            } catch (SecurityException ignored) {
            }

            locationListener = null;
        }

        resetLocationButton();
    }

    // LOCATION PERMISSION RESULT
    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == LOCATION_PERMISSION_REQUEST) {

            boolean permissionGranted = false;

            for (int result : grantResults) {

                if (result == PackageManager.PERMISSION_GRANTED) {
                    permissionGranted = true;
                    break;
                }
            }

            if (permissionGranted) {

                getCurrentLocation();

            } else {

                Toast.makeText(
                        this,
                        "Location permission denied. Enter the address manually.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    // SUBMIT COMPLAINT
    private void submitComplaint() {

        String description =
                etDescription.getText().toString().trim();

        String location =
                etLocation.getText().toString().trim();

        if (description.isEmpty()) {

            etDescription.setError(
                    "Enter complaint description"
            );

            return;
        }

        if (location.isEmpty()) {

            etLocation.setError(
                    "Enter complaint location"
            );

            return;
        }

        if (selectedImagePath == null ||
                selectedImagePath.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Please select or capture a complaint photo again.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        File imageFile = new File(selectedImagePath);

        if (!imageFile.exists() || !imageFile.isFile()) {

            Toast.makeText(
                    this,
                    "Complaint photo not found. Please select it again.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (imageFile.length() > MAX_IMAGE_SIZE) {

            Toast.makeText(
                    this,
                    "Image must be smaller than 5 MB.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        final String complaintLatitude = latitude;
        final String complaintLongitude = longitude;

        SharedPreferences preferences = getSharedPreferences(
                "CivicAIPreferences",
                MODE_PRIVATE
        );

        boolean isDemoMode = preferences.getBoolean(
                "DEMO_MODE",
                false
        );

        if (isDemoMode) {

            saveDemoComplaint(
                    description,
                    location,
                    complaintLatitude,
                    complaintLongitude
            );

            return;
        }

        btnContinue.setEnabled(false);

        Toast.makeText(
                this,
                "Uploading complaint and photo...",
                Toast.LENGTH_SHORT
        ).show();

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                String token = preferences.getString(
                        "JWT_TOKEN",
                        ""
                );

                if (token.isEmpty()) {

                    runOnUiThread(() -> {

                        btnContinue.setEnabled(true);

                        Toast.makeText(
                                this,
                                "Please login again",
                                Toast.LENGTH_LONG
                        ).show();
                    });

                    return;
                }

                String boundary = "CivicAI-" + UUID.randomUUID();

                URL url = new URL(BASE_URL);

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(30000);
                connection.setDoOutput(true);
                connection.setDoInput(true);

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                connection.setRequestProperty(
                        "Content-Type",
                        "multipart/form-data; boundary=" + boundary
                );

                try (OutputStream outputStream =
                             connection.getOutputStream()) {

                    writeFormField(
                            outputStream, boundary,
                            "category", category
                    );

                    writeFormField(
                            outputStream, boundary,
                            "description", description
                    );

                    writeFormField(
                            outputStream, boundary,
                            "location", location
                    );

                    if (!complaintLatitude.isEmpty()) {

                        writeFormField(
                                outputStream, boundary,
                                "latitude", complaintLatitude
                        );
                    }

                    if (!complaintLongitude.isEmpty()) {

                        writeFormField(
                                outputStream, boundary,
                                "longitude", complaintLongitude
                        );
                    }

                    if (aiConfidence != null) {

                        writeFormField(
                                outputStream, boundary,
                                "aiConfidence",
                                String.valueOf(aiConfidence)
                        );
                    }

                    writeImageFile(
                            outputStream,
                            boundary,
                            imageFile
                    );

                    String closingBoundary =
                            "--" + boundary + "--\r\n";

                    outputStream.write(
                            closingBoundary.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

                    outputStream.flush();
                }

                int responseCode = connection.getResponseCode();

                InputStream inputStream;

                if (responseCode >= 200 && responseCode < 300) {
                    inputStream = connection.getInputStream();
                } else {
                    inputStream = connection.getErrorStream();
                }

                StringBuilder response = new StringBuilder();

                if (inputStream != null) {

                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(
                                    inputStream,
                                    StandardCharsets.UTF_8
                            )
                    );

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();
                    inputStream.close();
                }

                String responseText = response.toString();

                if (responseCode >= 200 && responseCode < 300) {

                    JSONObject result =
                            new JSONObject(responseText);

                    String complaintId = String.valueOf(
                            result.getLong("id")
                    );

                    String status = result.optString(
                            "status",
                            "SUBMITTED"
                    );

                    runOnUiThread(() -> {

                        btnContinue.setEnabled(true);

                        showSuccessDialog(
                                complaintId,
                                status
                        );
                    });

                } else {

                    runOnUiThread(() -> {

                        btnContinue.setEnabled(true);

                        Toast.makeText(
                                this,
                                "Submission failed: " + responseText,
                                Toast.LENGTH_LONG
                        ).show();
                    });
                }

            } catch (Exception e) {

                runOnUiThread(() -> {

                    btnContinue.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Error: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // WRITE MULTIPART TEXT FIELD
    private void writeFormField(
            OutputStream outputStream,
            String boundary,
            String fieldName,
            String value
    ) throws Exception {

        String field =
                "--" + boundary + "\r\n" +
                        "Content-Disposition: form-data; name=\"" +
                        fieldName + "\"\r\n" +
                        "Content-Type: text/plain; charset=UTF-8\r\n\r\n" +
                        value + "\r\n";

        outputStream.write(
                field.getBytes(StandardCharsets.UTF_8)
        );
    }

    // WRITE IMAGE FILE
    private void writeImageFile(
            OutputStream outputStream,
            String boundary,
            File imageFile
    ) throws Exception {

        String fileName = imageFile.getName().toLowerCase(
                Locale.ROOT
        );

        String mimeType;

        if (fileName.endsWith(".png")) {
            mimeType = "image/png";
        } else if (fileName.endsWith(".webp")) {
            mimeType = "image/webp";
        } else {
            mimeType = "image/jpeg";
        }

        String header =
                "--" + boundary + "\r\n" +
                        "Content-Disposition: form-data; name=\"image\"; filename=\"complaint-image\"\r\n" +
                        "Content-Type: " + mimeType + "\r\n\r\n";

        outputStream.write(
                header.getBytes(StandardCharsets.UTF_8)
        );

        try (FileInputStream fileInputStream =
                     new FileInputStream(imageFile)) {

            byte[] buffer = new byte[4096];

            int bytesRead;

            while ((bytesRead =
                    fileInputStream.read(buffer)) != -1) {

                outputStream.write(
                        buffer, 0, bytesRead
                );
            }
        }

        outputStream.write(
                "\r\n".getBytes(StandardCharsets.UTF_8)
        );
    }

    // SAVE COMPLAINT IN DEMO MODE
    private void saveDemoComplaint(
            String description,
            String location,
            String complaintLatitude,
            String complaintLongitude
    ) {

        try {

            SharedPreferences preferences = getSharedPreferences(
                    "CivicAIPreferences",
                    MODE_PRIVATE
            );

            String existingData = preferences.getString(
                    "DEMO_COMPLAINTS",
                    "[]"
            );

            JSONArray complaints = new JSONArray(existingData);

            long localId = System.currentTimeMillis();

            JSONObject complaint = new JSONObject();

            complaint.put("id", localId);
            complaint.put("category", category);
            complaint.put("description", description);
            complaint.put("location", location);
            complaint.put("latitude", complaintLatitude);
            complaint.put("longitude", complaintLongitude);

            complaint.put(
                    "aiConfidence",
                    aiConfidence == null
                            ? JSONObject.NULL
                            : aiConfidence
            );

            complaint.put("imagePath", selectedImagePath);
            complaint.put("status", "SUBMITTED");
            complaint.put("createdAt", System.currentTimeMillis());
            complaint.put("demo", true);

            complaints.put(complaint);

            preferences.edit()
                    .putString(
                            "DEMO_COMPLAINTS",
                            complaints.toString()
                    )
                    .apply();

            Toast.makeText(
                    this,
                    "Demo complaint saved offline!",
                    Toast.LENGTH_SHORT
            ).show();

            showSuccessDialog(
                    "DEMO-" + localId,
                    "SUBMITTED (DEMO)"
            );

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to save demo complaint: " +
                            e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // SUCCESS DIALOG
    private void showSuccessDialog(
            String complaintId,
            String status
    ) {

        new AlertDialog.Builder(this)
                .setTitle("Complaint Submitted Successfully!")
                .setMessage(
                        "Complaint ID: CIV-" + complaintId +
                                "\nCategory: " + category +
                                "\nStatus: " + status
                )
                .setCancelable(false)
                .setPositiveButton("OK", (dialog, which) -> {

                    Intent intent = new Intent(
                            ComplaintDetailsActivity.this,
                            DashboardActivity.class
                    );

                    intent.addFlags(
                            Intent.FLAG_ACTIVITY_CLEAR_TOP |
                                    Intent.FLAG_ACTIVITY_NEW_TASK
                    );

                    startActivity(intent);
                    finish();
                })
                .show();
    }

    @Override
    protected void onDestroy() {

        if (locationTimeout != null) {
            locationHandler.removeCallbacks(locationTimeout);
        }

        removeLocationUpdates();

        super.onDestroy();
    }
}
