
package com.civicai.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import org.maplibre.android.MapLibre;
import org.maplibre.android.annotations.Icon;
import org.maplibre.android.annotations.IconFactory;
import org.maplibre.android.annotations.Marker;
import org.maplibre.android.annotations.MarkerOptions;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NearbyOfficesActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST = 501;

    private static final double DEFAULT_LATITUDE = 18.6298;
    private static final double DEFAULT_LONGITUDE = 73.7997;

    // Multiple Overpass servers for better reliability.
    private static final String[] OVERPASS_SERVERS = {
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
            "https://overpass.nchc.org.tw/api/interpreter"
    };

    private MapView mapView;
    private MapLibreMap map;

    private TextView txtOfficeInfo;

    private TextView btnOfficeAll;
    private TextView btnOfficeAadhaar;
    private TextView btnOfficePassport;
    private TextView btnOfficeRTO;
    private TextView btnOfficePost;
    private TextView btnOfficeAaple;
    private TextView btnOfficeMunicipal;
    private TextView btnFindMyLocation;

    private LocationManager locationManager;

    private double currentLatitude = DEFAULT_LATITUDE;
    private double currentLongitude = DEFAULT_LONGITUDE;

    private String selectedCategory = "ALL";

    private final List<Office> allOffices = new ArrayList<>();
    private final List<Marker> officeMarkers = new ArrayList<>();
    private final Map<Marker, Office> markerDetails = new HashMap<>();

    private final ExecutorService executorService =
            Executors.newSingleThreadExecutor();

    private LocationListener locationListener =
            new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location location) {

                    currentLatitude = location.getLatitude();
                    currentLongitude = location.getLongitude();

                    moveCameraToCurrentLocation();
                    loadNearbyOffices();

                    if (locationManager != null) {
                        locationManager.removeUpdates(this);
                    }
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        MapLibre.getInstance(this);

        setContentView(R.layout.activity_nearby_offices);

        initializeViews();
        initializeMap(savedInstanceState);
        initializeLocation();

        setupClickListeners();
    }

    private void initializeViews() {

        mapView = findViewById(R.id.officesMapView);
        txtOfficeInfo = findViewById(R.id.txtOfficeInfo);

        btnOfficeAll = findViewById(R.id.btnOfficeAll);
        btnOfficeAadhaar = findViewById(R.id.btnOfficeAadhaar);
        btnOfficePassport = findViewById(R.id.btnOfficePassport);
        btnOfficeRTO = findViewById(R.id.btnOfficeRTO);
        btnOfficePost = findViewById(R.id.btnOfficePost);
        btnOfficeAaple = findViewById(R.id.btnOfficeAaple);
        btnOfficeMunicipal = findViewById(R.id.btnOfficeMunicipal);
        btnFindMyLocation = findViewById(R.id.btnFindMyLocation);

        locationManager =
                (LocationManager) getSystemService(LOCATION_SERVICE);
    }

    private void initializeMap(Bundle savedInstanceState) {

        mapView.onCreate(savedInstanceState);

        mapView.getMapAsync(mapLibreMap -> {

            map = mapLibreMap;

            String styleJson =
                    "{"
                            + "\"version\":8,"
                            + "\"sources\":{"
                            + "\"osm\":{"
                            + "\"type\":\"raster\","
                            + "\"tiles\":["
                            + "\"https://tile.openstreetmap.org/{z}/{x}/{y}.png\""
                            + "],"
                            + "\"tileSize\":256,"
                            + "\"attribution\":\"© OpenStreetMap contributors\""
                            + "}"
                            + "},"
                            + "\"layers\":["
                            + "{"
                            + "\"id\":\"osm-layer\","
                            + "\"type\":\"raster\","
                            + "\"source\":\"osm\""
                            + "}"
                            + "]"
                            + "}";

            map.setStyle(new Style.Builder().fromJson(styleJson));

            CameraPosition cameraPosition =
                    new CameraPosition.Builder()
                            .target(new LatLng(
                                    DEFAULT_LATITUDE,
                                    DEFAULT_LONGITUDE
                            ))
                            .zoom(12)
                            .build();

            map.animateCamera(
                    CameraUpdateFactory.newCameraPosition(cameraPosition)
            );

            map.setOnMarkerClickListener(marker -> {

                Office office = markerDetails.get(marker);

                if (office != null) {
                    showOfficeDetails(office);
                }

                return true;
            });

            loadNearbyOffices();
        });
    }

    private void setupClickListeners() {

        findViewById(R.id.btnOfficesBack).setOnClickListener(
                view -> finish()
        );

        btnOfficeAll.setOnClickListener(
                view -> filterOffices("ALL")
        );

        btnOfficeAadhaar.setOnClickListener(
                view -> filterOffices("AADHAAR")
        );

        btnOfficePassport.setOnClickListener(
                view -> filterOffices("PASSPORT")
        );

        btnOfficeRTO.setOnClickListener(
                view -> filterOffices("RTO")
        );

        btnOfficePost.setOnClickListener(
                view -> filterOffices("POST")
        );

        btnOfficeAaple.setOnClickListener(
                view -> filterOffices("AAPLE")
        );

        btnOfficeMunicipal.setOnClickListener(
                view -> filterOffices("MUNICIPAL")
        );

        btnFindMyLocation.setOnClickListener(
                view -> findMyLocation()
        );
    }

    private void initializeLocation() {

        if (hasLocationPermission()) {
            findMyLocation();
        } else {
            requestLocationPermission();
        }
    }

    private boolean hasLocationPermission() {

        boolean finePermission =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        return finePermission || coarsePermission;
    }

    private void requestLocationPermission() {

        ActivityCompat.requestPermissions(
                this,
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                },
                LOCATION_PERMISSION_REQUEST
        );
    }

    private void findMyLocation() {

        if (!hasLocationPermission()) {
            requestLocationPermission();
            return;
        }

        try {

            Location lastLocation = null;

            if (locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER)) {

                lastLocation = locationManager.getLastKnownLocation(
                        LocationManager.GPS_PROVIDER
                );
            }

            if (lastLocation == null &&
                    locationManager.isProviderEnabled(
                            LocationManager.NETWORK_PROVIDER)) {

                lastLocation = locationManager.getLastKnownLocation(
                        LocationManager.NETWORK_PROVIDER
                );
            }

            if (lastLocation != null) {

                currentLatitude = lastLocation.getLatitude();
                currentLongitude = lastLocation.getLongitude();

                moveCameraToCurrentLocation();
                loadNearbyOffices();

            } else {

                requestCurrentLocation();
            }

        } catch (SecurityException e) {

            Toast.makeText(
                    this,
                    "Location permission is required.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void requestCurrentLocation() {

        if (!hasLocationPermission()) {
            requestLocationPermission();
            return;
        }

        try {

            boolean gpsEnabled =
                    locationManager.isProviderEnabled(
                            LocationManager.GPS_PROVIDER
                    );

            boolean networkEnabled =
                    locationManager.isProviderEnabled(
                            LocationManager.NETWORK_PROVIDER
                    );

            if (gpsEnabled) {

                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        0,
                        0,
                        locationListener,
                        Looper.getMainLooper()
                );

            } else if (networkEnabled) {

                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        0,
                        0,
                        locationListener,
                        Looper.getMainLooper()
                );

            } else {

                Toast.makeText(
                        this,
                        "Please enable your device location.",
                        Toast.LENGTH_LONG
                ).show();
            }

        } catch (SecurityException e) {

            Toast.makeText(
                    this,
                    "Location permission is required.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void moveCameraToCurrentLocation() {

        if (map == null) {
            return;
        }

        CameraPosition position =
                new CameraPosition.Builder()
                        .target(new LatLng(
                                currentLatitude,
                                currentLongitude
                        ))
                        .zoom(14)
                        .build();

        map.animateCamera(
                CameraUpdateFactory.newCameraPosition(position)
        );
    }

    // ---------------------------------------------------------
    // IMPROVED NEARBY OFFICE SEARCH
    // ---------------------------------------------------------

    private void loadNearbyOffices() {

        if (map == null || isFinishing()) {
            return;
        }

        txtOfficeInfo.setText(
                "Searching for nearby government offices..."
        );

        final double searchLatitude = currentLatitude;
        final double searchLongitude = currentLongitude;

        executorService.execute(() -> {

            String response = null;
            String lastError = "No response from office servers.";

            for (String server : OVERPASS_SERVERS) {

                HttpURLConnection connection = null;

                try {

                    String query =
                            "[out:json][timeout:30];"
                                    + "("
                                    + "nwr(around:8000,"
                                    + searchLatitude + ","
                                    + searchLongitude
                                    + ")[\"office\"=\"government\"];"

                                    + "nwr(around:8000,"
                                    + searchLatitude + ","
                                    + searchLongitude
                                    + ")[\"amenity\"=\"post_office\"];"
                                    + ");"
                                    + "out center tags;";

                    String encodedQuery = URLEncoder.encode(
                            query,
                            StandardCharsets.UTF_8.name()
                    );

                    URL url = new URL(server);

                    connection =
                            (HttpURLConnection) url.openConnection();

                    connection.setRequestMethod("POST");
                    connection.setConnectTimeout(20000);
                    connection.setReadTimeout(40000);
                    connection.setDoOutput(true);

                    connection.setRequestProperty(
                            "User-Agent",
                            "CivicAI Android Application"
                    );

                    connection.setRequestProperty(
                            "Content-Type",
                            "application/x-www-form-urlencoded; charset=UTF-8"
                    );

                    connection.setRequestProperty(
                            "Accept",
                            "application/json"
                    );

                    byte[] postData =
                            ("data=" + encodedQuery).getBytes(
                                    StandardCharsets.UTF_8
                            );

                    try (OutputStream outputStream =
                                 connection.getOutputStream()) {

                        outputStream.write(postData);
                        outputStream.flush();
                    }

                    int responseCode = connection.getResponseCode();

                    InputStream inputStream;

                    if (responseCode >= 200 && responseCode < 300) {
                        inputStream = connection.getInputStream();
                    } else {
                        inputStream = connection.getErrorStream();

                        String errorText = readStream(inputStream);

                        lastError = "Server returned HTTP "
                                + responseCode
                                + ": "
                                + errorText;

                        continue;
                    }

                    response = readStream(inputStream);

                    if (response != null && !response.trim().isEmpty()) {
                        break;
                    }

                    lastError = "The office server returned an empty response.";

                } catch (Exception e) {

                    lastError = e.getMessage() == null
                            ? "Connection failed."
                            : e.getMessage();

                } finally {

                    if (connection != null) {
                        connection.disconnect();
                    }
                }
            }

            if (response != null && !response.trim().isEmpty()) {

                parseOfficeResponse(response);

            } else {

                final String errorMessage = lastError;

                runOnUiThread(() -> {

                    if (!isFinishing()) {
                        txtOfficeInfo.setText(
                                "Unable to load nearby offices. "
                                        + "Please check your internet connection and try again."
                        );
                    }
                });

                android.util.Log.e(
                        "CivicAI_Offices",
                        "All office servers failed: " + errorMessage
                );
            }
        });
    }

    private String readStream(InputStream inputStream) throws Exception {

        if (inputStream == null) {
            return "";
        }

        StringBuilder response = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        inputStream,
                        StandardCharsets.UTF_8
                ))) {

            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }

        return response.toString();
    }

    // ---------------------------------------------------------
    // PARSE OFFICE INFORMATION
    // ---------------------------------------------------------

    private void parseOfficeResponse(String response) {

        try {

            JSONObject jsonObject = new JSONObject(response);
            JSONArray elements = jsonObject.getJSONArray("elements");

            List<Office> loadedOffices = new ArrayList<>();

            for (int i = 0; i < elements.length(); i++) {

                JSONObject element = elements.getJSONObject(i);

                JSONObject tags = element.optJSONObject("tags");

                if (tags == null) {
                    continue;
                }

                String name = tags.optString(
                        "name",
                        "Government Office"
                );

                double latitude = element.optDouble("lat", 0);
                double longitude = element.optDouble("lon", 0);

                if (element.has("center")) {

                    JSONObject center = element.getJSONObject("center");

                    latitude = center.optDouble("lat", latitude);
                    longitude = center.optDouble("lon", longitude);
                }

                if (latitude == 0 || longitude == 0) {
                    continue;
                }

                String address = getOfficeAddress(tags);

                String phone = tags.optString(
                        "phone",
                        tags.optString(
                                "contact:phone",
                                "Not available"
                        )
                );

                String category = classifyOffice(name, tags);

                Office office = new Office(
                        name,
                        category,
                        address,
                        phone,
                        latitude,
                        longitude
                );

                loadedOffices.add(office);
            }

            runOnUiThread(() -> {

                if (isFinishing()) {
                    return;
                }

                allOffices.clear();
                allOffices.addAll(loadedOffices);

                displayFilteredOffices();
            });

        } catch (Exception e) {

            android.util.Log.e(
                    "CivicAI_Offices",
                    "Office response parsing failed",
                    e
            );

            runOnUiThread(() -> {

                if (!isFinishing()) {
                    txtOfficeInfo.setText(
                            "Unable to read office information. Please try again."
                    );
                }
            });
        }
    }

    private String getOfficeAddress(JSONObject tags) {

        String fullAddress = tags.optString("addr:full", "");

        if (!fullAddress.isEmpty()) {
            return fullAddress;
        }

        StringBuilder address = new StringBuilder();

        String street = tags.optString("addr:street", "");
        String houseNumber = tags.optString("addr:housenumber", "");
        String city = tags.optString("addr:city", "");
        String postcode = tags.optString("addr:postcode", "");

        if (!houseNumber.isEmpty()) {
            address.append(houseNumber).append(" ");
        }

        if (!street.isEmpty()) {
            address.append(street);
        }

        if (!city.isEmpty()) {

            if (address.length() > 0) {
                address.append(", ");
            }

            address.append(city);
        }

        if (!postcode.isEmpty()) {

            if (address.length() > 0) {
                address.append(" - ");
            }

            address.append(postcode);
        }

        if (address.length() == 0) {
            return "Address not available";
        }

        return address.toString();
    }

    private String classifyOffice(String name, JSONObject tags) {

        String lowerName = name.toLowerCase(Locale.ROOT);

        String amenity = tags.optString("amenity", "");
        String officeType = tags.optString("office", "");

        if (lowerName.contains("aadhaar")
                || lowerName.contains("uidai")
                || lowerName.contains("aadhar")) {

            return "AADHAAR";
        }

        if (lowerName.contains("passport")
                || lowerName.contains("popsk")
                || lowerName.contains("psk")) {

            return "PASSPORT";
        }

        if (lowerName.contains("rto")
                || lowerName.contains("transport office")
                || lowerName.contains("regional transport")) {

            return "RTO";
        }

        if ("post_office".equals(amenity)
                || lowerName.contains("post office")) {

            return "POST";
        }

        if (lowerName.contains("aaple")
                || lowerName.contains("maha e-seva")
                || lowerName.contains("setu")
                || lowerName.contains("seva kendra")) {

            return "AAPLE";
        }

        if (lowerName.contains("municipal")
                || lowerName.contains("pimpri-chinchwad")) {

            return "MUNICIPAL";
        }

        if ("government".equals(officeType)) {
            return "GOVERNMENT";
        }

        return "GOVERNMENT";
    }

    // ---------------------------------------------------------
    // FILTER AND DISPLAY OFFICES
    // ---------------------------------------------------------

    private void filterOffices(String category) {

        selectedCategory = category;
        displayFilteredOffices();
    }

    private void displayFilteredOffices() {

        if (map == null) {
            return;
        }

        clearOfficeMarkers();

        int displayedCount = 0;

        for (Office office : allOffices) {

            if (!"ALL".equals(selectedCategory)
                    && !selectedCategory.equals(office.category)) {
                continue;
            }

            addOfficeMarker(office);
            displayedCount++;
        }

        if (displayedCount == 0) {

            if (allOffices.isEmpty()) {
                txtOfficeInfo.setText(
                        "No offices found in the nearby map data. "
                                + "Try again later or select another area."
                );
            } else {
                txtOfficeInfo.setText(
                        "No offices found in this category nearby. "
                                + "Try All Offices."
                );
            }

        } else {

            txtOfficeInfo.setText(
                    displayedCount
                            + " government office(s) found nearby."
            );
        }
    }

    private void clearOfficeMarkers() {

        for (Marker marker : officeMarkers) {
            map.removeMarker(marker);
        }

        officeMarkers.clear();
        markerDetails.clear();
    }

    private void addOfficeMarker(Office office) {

        Icon icon =
                IconFactory.getInstance(this).defaultMarker();

        Marker marker = map.addMarker(
                new MarkerOptions()
                        .position(new LatLng(
                                office.latitude,
                                office.longitude
                        ))
                        .title(office.name)
                        .snippet(office.category)
                        .icon(icon)
        );

        officeMarkers.add(marker);
        markerDetails.put(marker, office);
    }

    // ---------------------------------------------------------
    // OFFICE DETAILS AND DIRECTIONS
    // ---------------------------------------------------------

    private void showOfficeDetails(Office office) {

        String categoryName =
                getCategoryDisplayName(office.category);

        String details =
                "Category: " + categoryName
                        + "\n\nAddress: " + office.address
                        + "\n\nPhone: " + office.phone
                        + "\n\nCoordinates: "
                        + String.format(
                        Locale.US,
                        "%.5f, %.5f",
                        office.latitude,
                        office.longitude
                );

        new AlertDialog.Builder(this)
                .setTitle(office.name)
                .setMessage(details)
                .setPositiveButton(
                        "Get Directions",
                        (dialog, which) -> openDirections(office)
                )
                .setNegativeButton("Close", null)
                .show();
    }

    private String getCategoryDisplayName(String category) {

        switch (category) {

            case "AADHAAR":
                return "Aadhaar Services";

            case "PASSPORT":
                return "Passport Office";

            case "RTO":
                return "Regional Transport Office";

            case "POST":
                return "Post Office";

            case "AAPLE":
                return "Aaple Sarkar / Seva Kendra";

            case "MUNICIPAL":
                return "Municipal Office";

            default:
                return "Government Office";
        }
    }

    private void openDirections(Office office) {

        String url =
                "https://www.google.com/maps/dir/?api=1"
                        + "&destination="
                        + office.latitude
                        + ","
                        + office.longitude;

        try {

            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(url)
            );

            startActivity(intent);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to open directions.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // ---------------------------------------------------------
    // PERMISSIONS
    // ---------------------------------------------------------

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == LOCATION_PERMISSION_REQUEST) {

            if (hasLocationPermission()) {

                findMyLocation();

            } else {

                Toast.makeText(
                        this,
                        "Location permission denied. Showing default area.",
                        Toast.LENGTH_LONG
                ).show();

                loadNearbyOffices();
            }
        }
    }

    // ---------------------------------------------------------
    // MAPVIEW LIFECYCLE
    // ---------------------------------------------------------

    @Override
    protected void onStart() {
        super.onStart();
        mapView.onStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();

        if (locationManager != null) {
            locationManager.removeUpdates(locationListener);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        mapView.onStop();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        mapView.onSaveInstanceState(outState);
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        mapView.onLowMemory();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (locationManager != null) {
            locationManager.removeUpdates(locationListener);
        }

        executorService.shutdownNow();
        mapView.onDestroy();
    }

    // ---------------------------------------------------------
    // OFFICE MODEL
    // ---------------------------------------------------------

    private static class Office {

        String name;
        String category;
        String address;
        String phone;

        double latitude;
        double longitude;

        Office(
                String name,
                String category,
                String address,
                String phone,
                double latitude,
                double longitude
        ) {

            this.name = name;
            this.category = category;
            this.address = address;
            this.phone = phone;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }
}
