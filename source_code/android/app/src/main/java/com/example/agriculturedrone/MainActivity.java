package com.example.agriculturedrone;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private static final int LOCATION_PERMISSION_REQUEST = 100;
    // Replace with the address of your backend. Do not use localhost on a phone.
    private static final String API_BASE_URL = "http://192.168.1.10:5000/";

    private TextView statusText;
    private TextView locationText;
    private TextView resultText;
    private Button locationButton;
    private Button medicineButton;

    private LocationManager locationManager;
    private Location latestLocation;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        locationText = findViewById(R.id.locationText);
        resultText = findViewById(R.id.resultText);
        locationButton = findViewById(R.id.locationButton);
        medicineButton = findViewById(R.id.medicineButton);

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        locationButton.setOnClickListener(v -> requestLocation());
        medicineButton.setOnClickListener(v -> requestMedicine());
    }

    private void requestLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST
            );
            return;
        }

        try {
            Location last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (last != null) {
                onLocationChanged(last);
            }
            locationManager.requestSingleUpdate(
                    LocationManager.GPS_PROVIDER,
                    location -> onLocationChanged(location),
                    getMainLooper()
            );
            statusText.setText("Getting GPS location...");
        } catch (SecurityException e) {
            statusText.setText("Location permission is required.");
        } catch (Exception e) {
            statusText.setText("Unable to get GPS location: " + e.getMessage());
        }
    }

    private void onLocationChanged(Location location) {
        latestLocation = location;
        String coordinates = location.getLatitude() + "," + location.getLongitude();
        locationText.setText("Latitude: " + location.getLatitude()
                + "\nLongitude: " + location.getLongitude());
        statusText.setText("Location received.");
        sendLocation(coordinates);
    }

    private void sendLocation(String coordinates) {
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("latitude", latestLocation.getLatitude());
                body.put("longitude", latestLocation.getLongitude());

                String response = postJson("location", body);
                runOnUiThread(() -> resultText.setText("Location server: " + response));
            } catch (Exception e) {
                runOnUiThread(() -> resultText.setText(
                        "Could not send location: " + e.getMessage()));
            }
        });
    }

    // Based on the printed page 55: request the medicine recommendation using
    // the selected disease/type and display "Apply " plus the server response.
    private void requestMedicine() {
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("type", "diseased"); // Replace with the model prediction.
                String response = postJson("get_medicine", body);
                runOnUiThread(() -> resultText.setText("Apply " + response));
            } catch (Exception e) {
                runOnUiThread(() -> resultText.setText(
                        "Medicine request failed: " + e.getMessage()));
            }
        });
    }

    private String postJson(String endpoint, JSONObject body) throws Exception {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(API_BASE_URL + endpoint);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");

            try (OutputStream output = connection.getOutputStream()) {
                output.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }

            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();

            StringBuilder response = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
            }

            if (status < 200 || status >= 300) {
                throw new Exception("HTTP " + status + ": " + response);
            }
            return response.toString();
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                requestLocation();
            } else {
                Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
