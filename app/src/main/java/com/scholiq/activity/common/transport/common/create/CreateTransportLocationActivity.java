package com.scholiq.activity.common.transport.common.create;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.button.MaterialButton;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.ApiResponse;
import com.scholiq.dto.DriverLocation;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class CreateTransportLocationActivity extends AppCompatActivity {
    private static final String TAG = "CreateTransportLocation";
    private static final int LOCATION_UPDATE_INTERVAL = 5000; // 5 seconds
    private TextView longitudeText, latitudeText, statusText, lastUpdateText;
    private MaterialButton startButton, stopButton;
    private LinearLayout statusIndicator;
    private View statusDot;
    private boolean isRunning = false;
    private boolean isLocationUpdatesActive = false; // Track if location updates are actually running
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private LocationRequest locationRequest;
    private double latitude  = 0.0;
    private double longitude = 0.0;
    private LocationManager locationManager;
    private AlertDialog gpsDialog;
    private AlertDialog internetDialog;
    private ConnectivityManager connectivityManager;
    private boolean isInternetAvailable = false;
    private Handler uiUpdateHandler;
    private Runnable statusUpdateRunnable;

    // Permission request launcher
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    initLocationUpdates();
                } else {
                    Toast.makeText(CreateTransportLocationActivity.this,
                            "Location permission is required for this feature.", Toast.LENGTH_LONG).show();
                }
            });

    private final ConnectivityManager.NetworkCallback networkCallback = new ConnectivityManager.NetworkCallback() {
        @Override
        public void onAvailable(Network network) {
            super.onAvailable(network);
            runOnUiThread(() -> {
                isInternetAvailable = true;
                if (internetDialog != null && internetDialog.isShowing()) {
                    internetDialog.dismiss();
                }
                Toast.makeText(CreateTransportLocationActivity.this,
                        "Internet connection restored", Toast.LENGTH_SHORT).show();

                // Resume location updates if they were running
                if (isRunning && hasLocationPermission() && isGPSEnabled()) {
                    startLocationUpdatesInternal();
                }
            });
        }

        @Override
        public void onLost(Network network) {
            super.onLost(network);
            runOnUiThread(() -> {
                isInternetAvailable = false;
                if (isRunning) {
                    // Stop location updates but keep isRunning true so we can resume
                    stopLocationUpdatesInternal();
                    Toast.makeText(CreateTransportLocationActivity.this,
                            "Location updates paused - no internet", Toast.LENGTH_SHORT).show();
                }
                showInternetRequiredDialog();
            });
        }
    };

    private final BroadcastReceiver locationStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (LocationManager.PROVIDERS_CHANGED_ACTION.equals(intent.getAction())) {
                checkAndHandleLocationState();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_transport_location);

        // Initialize UI update handler
        uiUpdateHandler = new Handler(Looper.getMainLooper());

        // Initialize managers
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

        // Register location state receiver
        registerReceiver(locationStateReceiver, new IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION));

        // Register network callback
        NetworkRequest networkRequest = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
        connectivityManager.registerNetworkCallback(networkRequest, networkCallback);

        // Initialize views
        initializeViews();
        // Initialize location providers
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        createLocationRequest();
        createLocationCallback();

        // Check internet and location state immediately
        checkInternetConnectivity();
        checkAndHandleLocationState();

        // Check if location permissions are granted
        if (hasLocationPermission()) {
            initLocationUpdates();
        } else {
            requestPermissions();
        }

        // Set up button click listeners
        setupButtonListeners();

        // Initialize UI
        updateUIForInactiveSharing();
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void createLocationRequest() {
        locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, LOCATION_UPDATE_INTERVAL)
                .setMinUpdateIntervalMillis(LOCATION_UPDATE_INTERVAL)
                .setWaitForAccurateLocation(false)  // Don't wait for first accurate fix
                .setMinUpdateDistanceMeters(0)      // Send updates even for small movements
                .setMaxUpdateDelayMillis(LOCATION_UPDATE_INTERVAL) // Ensure regular updates
                .build();
    }

    private void createLocationCallback() {
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null || !isRunning) {
                    Log.w(TAG, "Location result is null or not running");
                    return;
                }

                Location location = locationResult.getLastLocation();
                if (location != null) {
                    Log.d(TAG, "Received location update: " + location.getLatitude() + ", " + location.getLongitude());

                    // Update coordinates
                    latitude = location.getLatitude();
                    longitude = location.getLongitude();

                    // Update UI with location data
                    updateLocationDisplay();

                    // Send location update to server if we have internet
                    if (isInternetAvailable) {
                        sendLocationUpdate();
                    } else {
                        Log.w(TAG, "Skipping location update - no internet");
                    }

                    // Update last update time
                    updateLastUpdateTime();
                } else {
                    Log.w(TAG, "Location is null in callback");
                }
            }
        };
    }

    private void initLocationUpdates() {
        if (!hasLocationPermission()) {
            Log.e(TAG, "Attempted to initialize location updates without permission");
            return;
        }

        try {
            // Get last known location first
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location != null) {
                            latitude = location.getLatitude();
                            longitude = location.getLongitude();
                            updateLocationDisplay();
                            Log.d(TAG, "Got last known location: " + latitude + ", " + longitude);
                        }
                    })
                    .addOnFailureListener(e -> Log.e(TAG, "Error getting last location", e));
        } catch (SecurityException e) {
            Log.e(TAG, "Error getting last location", e);
        }
    }

    private void initializeViews() {
        longitudeText = findViewById(R.id.longitudeText);
        latitudeText = findViewById(R.id.latitudeText);
        startButton = findViewById(R.id.startButton);
        stopButton = findViewById(R.id.stopButton);
        statusText = findViewById(R.id.statusText);
        lastUpdateText = findViewById(R.id.lastUpdateText);
        statusIndicator = findViewById(R.id.statusIndicator);
        statusDot = findViewById(R.id.statusDot);
    }

    private boolean isGPSEnabled() {
        if (locationManager == null) {
            locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        }

        boolean isGPSEnabled = false;
        boolean isNetworkEnabled = false;

        try {
            isGPSEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        } catch (Exception ex) {
            Log.e(TAG, "Error checking GPS provider", ex);
        }

        try {
            isNetworkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Exception ex) {
            Log.e(TAG, "Error checking Network provider", ex);
        }

        return isGPSEnabled || isNetworkEnabled;
    }

    private void showNonCancelableGPSDialog() {
        if (gpsDialog != null && gpsDialog.isShowing()) {
            return;
        }

        gpsDialog = new AlertDialog.Builder(this)
                .setTitle("Location Services Required")
                .setMessage("This app requires Location Services (GPS or Network location) to be enabled. Please enable at least one location service to continue.")
                .setPositiveButton("Location Settings", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                    startActivity(intent);
                })
                .setCancelable(false)
                .create();

        gpsDialog.show();
    }

    private void showInternetRequiredDialog() {
        if (internetDialog != null && internetDialog.isShowing()) {
            return;
        }

        internetDialog = new AlertDialog.Builder(this)
                .setTitle("Internet Required")
                .setMessage("Internet connection is required for this app. Please enable WiFi or Mobile Data to continue.")
                .setPositiveButton("Open Settings", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_WIRELESS_SETTINGS);
                    startActivity(intent);
                })
                .setCancelable(false)
                .create();

        internetDialog.show();
    }

    private void setupButtonListeners() {
        startButton.setOnClickListener(v -> {
            if (!isRunning) {
                if (!isGPSEnabled()) {
                    showNonCancelableGPSDialog();
                    return;
                }
                if (!isInternetAvailable) {
                    showInternetRequiredDialog();
                    return;
                }
                startSendingLocationUpdates();
            }
        });

        stopButton.setOnClickListener(v -> {
            if (isRunning) {
                stopSendingLocationUpdates();
            }
        });
    }

    private void updateUIForActiveSharing() {
        runOnUiThread(() -> {
            // Update status indicator
            statusText.setText(R.string.status_active);
            statusIndicator.setBackgroundResource(R.drawable.status_background_active);
            statusDot.setBackgroundResource(R.drawable.circle_green);

            // Update buttons
            startButton.setText(R.string.button_sharing_active);
            startButton.setEnabled(false);
            startButton.setAlpha(0.6f);

            stopButton.setEnabled(true);
            stopButton.setAlpha(1.0f);
        });

        // Start status update timer
        startStatusUpdateTimer();
    }

    private void updateUIForInactiveSharing() {
        runOnUiThread(() -> {
            // Update status indicator
            statusText.setText(R.string.status_inactive);
            statusIndicator.setBackgroundResource(R.drawable.status_background_inactive);
            statusDot.setBackgroundResource(R.drawable.circle_red);

            // Update buttons
            startButton.setText(R.string.button_start_sharing);
            startButton.setEnabled(true);
            startButton.setAlpha(1.0f);

            stopButton.setEnabled(true);
            stopButton.setAlpha(1.0f);

            // Update last update time
            updateLastUpdateTime();
        });

        // Stop status update timer
        stopStatusUpdateTimer();
    }

    private void startStatusUpdateTimer() {
        if (statusUpdateRunnable != null) {
            uiUpdateHandler.removeCallbacks(statusUpdateRunnable);
        }

        statusUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                if (isRunning) {
                    updateLastUpdateTime();
                    uiUpdateHandler.postDelayed(this, 1000); // Update every second
                }
            }
        };
        uiUpdateHandler.post(statusUpdateRunnable);
    }

    private void stopStatusUpdateTimer() {
        if (statusUpdateRunnable != null) {
            uiUpdateHandler.removeCallbacks(statusUpdateRunnable);
            statusUpdateRunnable = null;
        }
    }

    private void updateLastUpdateTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        String currentTime = sdf.format(new Date());
        runOnUiThread(() -> {
            if (isRunning) {
                lastUpdateText.setText("Last updated: " + currentTime);
            } else {
                lastUpdateText.setText("Stopped at: " + currentTime);
            }
        });
    }

    private void requestPermissions() {
        requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    private void startSendingLocationUpdates() {
        if (!hasLocationPermission()) {
            requestPermissions();
            return;
        }

        if (!isGPSEnabled()) {
            showNonCancelableGPSDialog();
            return;
        }

        if (!isInternetAvailable) {
            showInternetRequiredDialog();
            return;
        }

        isRunning = true;
        startLocationUpdatesInternal();
        updateUIForActiveSharing();

        Toast.makeText(this, "Location tracking started", Toast.LENGTH_SHORT).show();
        Log.d(TAG, "Location tracking started");
    }

    private void startLocationUpdatesInternal() {
        if (!hasLocationPermission() || !isGPSEnabled() || isLocationUpdatesActive) {
            return;
        }

        try {
            // First get last known location
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location != null && isRunning) {
                            latitude = location.getLatitude();
                            longitude = location.getLongitude();
                            updateLocationDisplay();
                            if (isInternetAvailable) {
                                sendLocationUpdate();
                            }
                        }
                    })
                    .addOnFailureListener(e -> Log.e(TAG, "Error getting last location", e));

            // Start continuous location updates
            fusedLocationClient.requestLocationUpdates(locationRequest,
                    locationCallback,
                    Looper.getMainLooper());

            isLocationUpdatesActive = true;
            Log.d(TAG, "Location updates started internally");

        } catch (SecurityException e) {
            Log.e(TAG, "Error requesting location updates", e);
            isRunning = false;
            updateUIForInactiveSharing();
            Toast.makeText(this, "Failed to start location updates", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopSendingLocationUpdates() {
        isRunning = false;
        stopLocationUpdatesInternal();
        updateUIForInactiveSharing();

        Toast.makeText(this, "Location tracking stopped", Toast.LENGTH_SHORT).show();
        Log.d(TAG, "Location tracking stopped");
    }

    private void stopLocationUpdatesInternal() {
        if (fusedLocationClient != null && isLocationUpdatesActive) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
            isLocationUpdatesActive = false;
            Log.d(TAG, "Location updates stopped internally");
        }
    }

    private void updateLocationDisplay() {
        runOnUiThread(() -> {
            longitudeText.setText(String.format(Locale.getDefault(), "%.6f", longitude));
            latitudeText.setText(String.format(Locale.getDefault(), "%.6f", latitude));
        });
    }

    private void sendLocationUpdate() {
        if (!isRunning || !isInternetAvailable) {
            Log.d(TAG, "Skipping location update - not running or no internet");
            return;
        }

        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);

        if (homeUser == null) {
            Log.e(TAG, "HomeUser is null, cannot send location update");
            return;
        }

        DriverLocation driverLocation = new DriverLocation();
        driverLocation.setLatitude(String.valueOf(latitude));
        driverLocation.setLongitude(String.valueOf(longitude));
        driverLocation.setDriverId(homeUser.getTableId());
        driverLocation.setVehicleId(homeUser.getVehicleId());
        driverLocation.setSchoolId(homeUser.getSchoolId());
        driverLocation.setSession(homeUser.getSession());
        driverLocation.setDriverName(homeUser.getName());
        driverLocation.setTitle("School Transport");
        driverLocation.setVehicleType(homeUser.getVehicleType());
        driverLocation.setDriverPhone(homeUser.getPhone());

        Log.d(TAG, "Sending location update: lat=" + latitude + ", lng=" + longitude);

        Call<ApiResponse> call = apiService.saveDriverLocation(token, driverLocation);
        call.enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Log.i(TAG, "Location update successful: " + response.body().getMessage());
                } else {
                    try {
                        String errorMessage = "Failed: HTTP " + response.code() + " - " + response.message();
                        if (response.errorBody() != null) {
                            errorMessage += "\nError body: " + response.errorBody().string();
                        }
                        Log.e(TAG, errorMessage);
                    } catch (IOException e) {
                        Log.e(TAG, "Failed to read error body", e);
                    }
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                Log.e(TAG, "Location update API call failed: " + t.getMessage(), t);
            }
        });
    }

    private void checkAndHandleLocationState() {
        if (!isGPSEnabled()) {
            if (isRunning) {
                // Pause location updates but keep isRunning true
                stopLocationUpdatesInternal();
                Toast.makeText(this, "Location updates paused - GPS disabled", Toast.LENGTH_SHORT).show();
            }
            showNonCancelableGPSDialog();
        } else {
            if (gpsDialog != null && gpsDialog.isShowing()) {
                gpsDialog.dismiss();
                Toast.makeText(this, "Location services enabled", Toast.LENGTH_SHORT).show();
            }

            // Resume location updates if they should be running
            if (isRunning && hasLocationPermission() && isInternetAvailable) {
                startLocationUpdatesInternal();
            }
        }
    }

    private void checkInternetConnectivity() {
        NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(
                connectivityManager.getActiveNetwork());
        isInternetAvailable = capabilities != null &&
                (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));

        if (!isInternetAvailable && !isRunning) {
            showInternetRequiredDialog();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkInternetConnectivity();
        checkAndHandleLocationState();

        // Resume location updates if they should be running
        if (isRunning && hasLocationPermission() && isGPSEnabled() && isInternetAvailable) {
            if (!isLocationUpdatesActive) {
                startLocationUpdatesInternal();
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Don't stop location updates on pause - let them continue in background
        // This ensures continuous tracking when the app is minimized
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // Clean up all resources
        stopSendingLocationUpdates();

        if (locationStateReceiver != null) {
            unregisterReceiver(locationStateReceiver);
        }
        if (gpsDialog != null && gpsDialog.isShowing()) {
            gpsDialog.dismiss();
        }
        if (internetDialog != null && internetDialog.isShowing()) {
            internetDialog.dismiss();
        }
        if (connectivityManager != null) {
            connectivityManager.unregisterNetworkCallback(networkCallback);
        }

        // Clean up UI update handler
        if (uiUpdateHandler != null && statusUpdateRunnable != null) {
            uiUpdateHandler.removeCallbacks(statusUpdateRunnable);
        }
    }
}