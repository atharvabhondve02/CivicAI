
package com.civicai.app;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.Style;
import org.maplibre.android.annotations.Icon;
import org.maplibre.android.annotations.IconFactory;
import org.maplibre.android.annotations.Marker;
import org.maplibre.android.annotations.MarkerOptions;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class CivicMapActivity extends AppCompatActivity {

    private MapView civicMapView;
    private MapLibreMap mapLibreMap;
    private TextView txtMapInfo;

    private TextView btnFilterAll;
    private TextView btnFilterPending;
    private TextView btnFilterProgress;
    private TextView btnFilterResolved;

    private Icon pendingIcon;
    private Icon progressIcon;
    private Icon resolvedIcon;

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private static final String BASE_URL = ApiConfig.BASE_URL ;

    private JSONArray allComplaints = new JSONArray();

    private final List<Marker> complaintMarkers =
            new ArrayList<>();

    private final HashMap<Marker, JSONObject> markerDetails =
            new HashMap<>();

    private String currentFilter = "ALL";

    private final String mapStyle =
            "{"
                    + "\"version\":8,"
                    + "\"sources\":{"
                    + "\"osm\":{"
                    + "\"type\":\"raster\","
                    + "\"tiles\":[\"https://tile.openstreetmap.org/{z}/{x}/{y}.png\"],"
                    + "\"tileSize\":256,"
                    + "\"attribution\":\"© OpenStreetMap contributors\""
                    + "}"
                    + "},"
                    + "\"layers\":[{"
                    + "\"id\":\"osm-layer\","
                    + "\"type\":\"raster\","
                    + "\"source\":\"osm\""
                    + "}]"
                    + "}";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        MapLibre.getInstance(this);

        setContentView(R.layout.activity_civic_map);

        civicMapView = findViewById(R.id.civicMapView);
        txtMapInfo = findViewById(R.id.txtMapInfo);

        btnFilterAll = findViewById(R.id.btnFilterAll);
        btnFilterPending = findViewById(R.id.btnFilterPending);
        btnFilterProgress = findViewById(R.id.btnFilterProgress);
        btnFilterResolved = findViewById(R.id.btnFilterResolved);

        // Create coloured location-pin icons
        pendingIcon = createMarkerIcon(Color.rgb(255, 193, 7));
        progressIcon = createMarkerIcon(Color.rgb(33, 120, 220));
        resolvedIcon = createMarkerIcon(Color.rgb(46, 160, 67));

        civicMapView.onCreate(savedInstanceState);

        TextView btnBack = findViewById(R.id.btnMapBack);
        btnBack.setOnClickListener(v -> finish());

        btnFilterAll.setOnClickListener(v ->
                applyFilter("ALL"));

        btnFilterPending.setOnClickListener(v ->
                applyFilter("PENDING"));

        btnFilterProgress.setOnClickListener(v ->
                applyFilter("IN_PROGRESS"));

        btnFilterResolved.setOnClickListener(v ->
                applyFilter("RESOLVED"));

        updateFilterButtons();

        civicMapView.getMapAsync(map -> {

            mapLibreMap = map;

            map.setStyle(
                    new Style.Builder().fromJson(mapStyle),
                    style -> {

                        CameraPosition cameraPosition =
                                new CameraPosition.Builder()
                                        .target(new LatLng(
                                                18.6298,
                                                73.7997
                                        ))
                                        .zoom(12)
                                        .build();

                        map.setCameraPosition(cameraPosition);

                        map.setOnMarkerClickListener(marker -> {

                            JSONObject complaint =
                                    markerDetails.get(marker);

                            if (complaint != null) {
                                showComplaintDetails(complaint);
                            }

                            return true;
                        });

                        loadComplaints();
                    }
            );
        });
    }

    // Create a small map-location pin icon
    private Icon createMarkerIcon(int color) {

        int size = 64;

        Bitmap bitmap = Bitmap.createBitmap(
                size,
                size,
                Bitmap.Config.ARGB_8888
        );

        Canvas canvas = new Canvas(bitmap);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Draw the location-pin shape
        Path path = new Path();

        path.moveTo(32, 61);

        path.cubicTo(
                26, 52,
                8, 35,
                8, 24
        );

        path.cubicTo(
                8, 12,
                19, 4,
                32, 4
        );

        path.cubicTo(
                45, 4,
                56, 12,
                56, 24
        );

        path.cubicTo(
                56, 35,
                38, 52,
                32, 61
        );

        path.close();

        // Pin fill colour
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);

        canvas.drawPath(path, paint);

        // White pin border
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3);

        canvas.drawPath(path, paint);

        // White centre circle
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(32, 24, 7, paint);

        return IconFactory.getInstance(this).fromBitmap(bitmap);
    }

    private void loadComplaints() {

        SharedPreferences preferences =
                getSharedPreferences(
                        "CivicAIPreferences",
                        MODE_PRIVATE
                );

        String token =
                preferences.getString("JWT_TOKEN", "");

        String role =
                preferences.getString("USER_ROLE", "");

        boolean demoMode =
                preferences.getBoolean("DEMO_MODE", false);

        if (demoMode) {
            txtMapInfo.setText(
                    "Map complaint loading is unavailable in demo mode."
            );
            return;
        }

        if (token.isEmpty()) {
            txtMapInfo.setText("Please login to view complaints.");
            return;
        }

        String endpoint;

        if ("ADMIN".equalsIgnoreCase(role)) {
            endpoint = "/api/admin/complaints";
        } else if ("OFFICER".equalsIgnoreCase(role)) {
            endpoint = "/api/complaints/officer";
        } else if ("CITIZEN".equalsIgnoreCase(role)) {
            endpoint = "/api/complaints/my";
        } else {
            txtMapInfo.setText("Invalid user role.");
            return;
        }

        txtMapInfo.setText("Loading complaints...");

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(BASE_URL + endpoint);

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(15000);

                int responseCode = connection.getResponseCode();

                if (responseCode != 200) {
                    mainHandler.post(() ->
                            txtMapInfo.setText(
                                    "Unable to load complaints. Server error: "
                                            + responseCode
                            )
                    );
                    return;
                }

                InputStream inputStream =
                        connection.getInputStream();

                StringBuilder response = new StringBuilder();

                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(inputStream)
                        );

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();
                inputStream.close();

                JSONArray complaints =
                        new JSONArray(response.toString());

                mainHandler.post(() -> {
                    allComplaints = complaints;
                    displayComplaintMarkers();
                });

            } catch (Exception e) {

                mainHandler.post(() ->
                        txtMapInfo.setText(
                                "Connection error. Check backend connection."
                        )
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void applyFilter(String filter) {

        currentFilter = filter;

        updateFilterButtons();

        displayComplaintMarkers();
    }

    private void updateFilterButtons() {

        setFilterAppearance(btnFilterAll, "ALL");
        setFilterAppearance(btnFilterPending, "PENDING");
        setFilterAppearance(btnFilterProgress, "IN_PROGRESS");
        setFilterAppearance(btnFilterResolved, "RESOLVED");
    }

    private void setFilterAppearance(
            TextView button,
            String filter
    ) {

        boolean selected = currentFilter.equals(filter);

        GradientDrawable background = new GradientDrawable();

        background.setCornerRadius(30f);

        if (selected) {

            background.setColor(Color.rgb(23, 105, 170));

            button.setTextColor(Color.WHITE);

            button.setTypeface(null, Typeface.BOLD);

        } else {

            background.setColor(Color.rgb(232, 238, 245));

            button.setTextColor(Color.rgb(69, 84, 106));

            button.setTypeface(null, Typeface.NORMAL);
        }

        button.setBackground(background);
    }

    private void displayComplaintMarkers() {

        if (mapLibreMap == null) {
            return;
        }

        for (Marker marker : complaintMarkers) {
            mapLibreMap.removeMarker(marker);
        }

        complaintMarkers.clear();
        markerDetails.clear();

        int mappedCount = 0;
        int withoutLocation = 0;
        int matchingCount = 0;

        for (int i = 0; i < allComplaints.length(); i++) {

            try {

                JSONObject complaint =
                        allComplaints.getJSONObject(i);

                String status =
                        complaint.optString("status", "Unknown");

                if (!matchesCurrentFilter(status)) {
                    continue;
                }

                matchingCount++;

                if (complaint.isNull("latitude")
                        || complaint.isNull("longitude")) {

                    withoutLocation++;
                    continue;
                }

                double latitude =
                        complaint.getDouble("latitude");

                double longitude =
                        complaint.getDouble("longitude");

                if (latitude < -90 || latitude > 90
                        || longitude < -180 || longitude > 180
                        || (latitude == 0 && longitude == 0)) {

                    withoutLocation++;
                    continue;
                }

                String category =
                        complaint.optString("category", "Civic Complaint");

                String department =
                        complaint.optString("department", "Not assigned");

                String location =
                        complaint.optString("location", "Location unavailable");

                String complaintId =
                        complaint.optString("id", "N/A");

                String markerTitle = category + " - " + status;

                String markerSnippet =
                        "Complaint ID: " + complaintId
                                + "\nDepartment: " + department
                                + "\nLocation: " + location;

                // Select marker colour according to complaint status
                Icon markerIcon;

                if ("RESOLVED".equalsIgnoreCase(status)) {

                    markerIcon = resolvedIcon;

                } else if ("IN_PROGRESS".equalsIgnoreCase(status)) {

                    markerIcon = progressIcon;

                } else {

                    markerIcon = pendingIcon;
                }

                Marker marker =
                        mapLibreMap.addMarker(
                                new MarkerOptions()
                                        .position(
                                                new LatLng(latitude, longitude)
                                        )
                                        .title(markerTitle)
                                        .snippet(markerSnippet)
                                        .icon(markerIcon)
                        );

                if (marker != null) {

                    complaintMarkers.add(marker);

                    markerDetails.put(marker, complaint);

                    mappedCount++;
                }

            } catch (Exception e) {
                // Ignore invalid complaint records.
            }
        }

        txtMapInfo.setText(
                "Showing " + mappedCount
                        + " mapped complaints"
                        + "\nMatching complaints: " + matchingCount
                        + "\nWithout GPS location: " + withoutLocation
        );

        if (matchingCount == 0) {

            txtMapInfo.append(
                    "\nNo complaints found for this filter."
            );

        } else if (mappedCount == 0) {

            txtMapInfo.append(
                    "\nNo complaints with valid GPS coordinates."
            );
        }
    }

    private boolean matchesCurrentFilter(String status) {

        if ("ALL".equals(currentFilter)) {
            return true;
        }

        if ("PENDING".equals(currentFilter)) {

            return "SUBMITTED".equalsIgnoreCase(status)
                    || "PENDING".equalsIgnoreCase(status);
        }

        if ("IN_PROGRESS".equals(currentFilter)) {
            return "IN_PROGRESS".equalsIgnoreCase(status);
        }

        if ("RESOLVED".equals(currentFilter)) {
            return "RESOLVED".equalsIgnoreCase(status);
        }

        return false;
    }

    private void showComplaintDetails(JSONObject complaint) {

        String details =
                "Complaint ID: "
                        + complaint.optString("id", "N/A")
                        + "\n\nCategory: "
                        + complaint.optString("category", "Not available")
                        + "\n\nDescription: "
                        + complaint.optString("description", "No description available")
                        + "\n\nDepartment: "
                        + complaint.optString("department", "Not assigned")
                        + "\n\nStatus: "
                        + complaint.optString("status", "Unknown")
                        + "\n\nLocation: "
                        + complaint.optString("location", "Location unavailable");

        new AlertDialog.Builder(this)
                .setTitle("Complaint Details")
                .setMessage(details)
                .setPositiveButton("Close", null)
                .show();
    }

    @Override
    protected void onStart() {
        super.onStart();
        civicMapView.onStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        civicMapView.onResume();
    }

    @Override
    protected void onPause() {
        civicMapView.onPause();
        super.onPause();
    }

    @Override
    protected void onStop() {
        civicMapView.onStop();
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        civicMapView.onSaveInstanceState(outState);
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        civicMapView.onLowMemory();
    }

    @Override
    protected void onDestroy() {
        civicMapView.onDestroy();
        super.onDestroy();
    }
}
