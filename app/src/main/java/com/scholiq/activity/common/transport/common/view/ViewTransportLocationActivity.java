package com.scholiq.activity.common.transport.common.view;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.Gson;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.DriverLocation;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPubSub;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ViewTransportLocationActivity extends AppCompatActivity {
    private MapView mapView;
    private HomeUser homeUser;
    private Jedis jedis;
    private JedisPubSub jedisPubSub;
    private ExecutorService executorService;
    private Handler mainHandler;
    private boolean isSubscribed = false;
    private Gson gson;
    private List<DriverLocation> allDriverLocations;
    private View connectionIndicator;
    private TextView tvConnectionStatus;
    private TextView tvLastUpdate,tvVehicleNumber;
    private View loadingOverlay;
    private static final int MAX_LOCATION_HISTORY = 20;
    private static final String REDIS_HOST = "62.72.56.17"; // Update this with your actual Redis host
    private static final int REDIS_PORT = 6379;
    private Polyline routePolyline;
    private Marker currentLocationMarker;
    private static final double DEFAULT_ZOOM = 15.0;
    private static final long ANIMATION_DURATION = 1000L;
    private boolean isFollowingVehicle = true;
    private String driverName;
    private String driverPhone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().setUserAgentValue(getApplicationContext().getPackageName());
        setContentView(R.layout.activity_view_transport_location);

        // Initialize views
        mapView = findViewById(R.id.mapView);
        connectionIndicator = findViewById(R.id.connectionIndicator);
        tvConnectionStatus = findViewById(R.id.tvConnectionStatus);
        tvLastUpdate = findViewById(R.id.tvLastUpdate);
        loadingOverlay = findViewById(R.id.loadingOverlay);
        tvVehicleNumber=findViewById(R.id.tvVehicleNumber);

        // Configure map
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(DEFAULT_ZOOM);

        // Initialize map buttons
        setupMapControls();

        // Initialize components
        mainHandler = new Handler(Looper.getMainLooper());
        executorService = Executors.newSingleThreadExecutor();
        gson = new Gson();
        allDriverLocations = new ArrayList<>();

        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);

        // Show loading overlay
        loadingOverlay.setVisibility(View.VISIBLE);

        // Fetch initial driver locations via API
        fetchDriverLocations();

        // Start Redis Pub/Sub subscription
        subscribeToDriverLocationUpdates();

        // Setup refresh button
        findViewById(R.id.btnRefresh).setOnClickListener(v -> {
            loadingOverlay.setVisibility(View.VISIBLE);
            fetchDriverLocations();
        });

        // Setup call driver button
        findViewById(R.id.btnCallDriver).setOnClickListener(v -> {
            if (driverPhone != null && !driverPhone.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + driverPhone));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Driver phone number not available", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupMapControls() {
        // Center on vehicle button
        findViewById(R.id.fabCenterOnVehicle).setOnClickListener(v -> {
            isFollowingVehicle = true;
            if (!allDriverLocations.isEmpty()) {
                animateToLocation(allDriverLocations.get(0));
            }
        });

        // Zoom controls
        findViewById(R.id.fabZoomIn).setOnClickListener(v -> {
            double currentZoom = mapView.getZoomLevelDouble();
            mapView.getController().setZoom(currentZoom + 1.0);
        });

        findViewById(R.id.fabZoomOut).setOnClickListener(v -> {
            double currentZoom = mapView.getZoomLevelDouble();
            mapView.getController().setZoom(currentZoom - 1.0);
        });

        // Map touch listener to disable auto-follow
        mapView.setOnTouchListener((v, event) -> {
            isFollowingVehicle = false;
            return false;
        });
    }

    private void updateConnectionStatus(boolean connected) {
        mainHandler.post(() -> {
            connectionIndicator.setBackgroundResource(
                    connected ? R.drawable.status_indicator_online : R.drawable.status_indicator_offline
            );
            tvConnectionStatus.setText(connected ? "Connected" : "Disconnected");
            tvConnectionStatus.setTextColor(getResources().getColor(
                    connected ? R.color.successColor : R.color.errorColor
            ));
        });
    }

    private void updateLastUpdateTime() {
        String currentTime = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        mainHandler.post(() -> {
            tvLastUpdate.setText("Last update: " + currentTime);
        });
    }

    private void subscribeToDriverLocationUpdates() {
        executorService.execute(() -> {
            try {
                // Initialize Redis connection with retry mechanism
                int maxRetries = 3;
                int retryCount = 0;
                boolean connected = false;

                while (!connected && retryCount < maxRetries) {
                    try {
                        jedis = new Jedis(REDIS_HOST, REDIS_PORT);
                        jedis.ping(); // Test connection
                        connected = true;
                    } catch (Exception e) {
                        retryCount++;
                        if (retryCount >= maxRetries) {
                            throw e;
                        }
                        Thread.sleep(2000); // Wait 2 seconds before retrying
                    }
                }

                // Create channel name based on user details
                String channel = String.format("driver:location:updates:vehicleId:%s:schoolId:%s:session:%s",
                        homeUser.getVehicleId(),
                        homeUser.getSchoolId(),
                        homeUser.getSession());

                jedisPubSub = new JedisPubSub() {
                    @Override
                    public void onMessage(String channel, String message) {
                        try {
                            DriverLocation newLocation = gson.fromJson(message, DriverLocation.class);
                            mainHandler.post(() -> {
                                // Add new location to the list
                                allDriverLocations.add(0, newLocation);

                                // Keep only last MAX_LOCATION_HISTORY locations
                                if (allDriverLocations.size() > MAX_LOCATION_HISTORY) {
                                    allDriverLocations = new ArrayList<>(
                                            allDriverLocations.subList(0, MAX_LOCATION_HISTORY)
                                    );
                                }

                                // Update the map and UI
                                displayLocations(allDriverLocations, homeUser);
                                updateLastUpdateTime();
                            });
                        } catch (Exception e) {
                            Log.e("Redis", "Error parsing location update", e);
                        }
                    }

                    @Override
                    public void onSubscribe(String channel, int subscribedChannels) {
                        Log.d("Redis", "Subscribed to channel: " + channel);
                        updateConnectionStatus(true);
                    }

                    @Override
                    public void onUnsubscribe(String channel, int subscribedChannels) {
                        Log.d("Redis", "Unsubscribed from channel: " + channel);
                        updateConnectionStatus(false);
                    }
                };

                // Subscribe to the channel
                jedis.subscribe(jedisPubSub, channel);

            } catch (Exception e) {
                Log.e("Redis", "Error connecting to Redis", e);
                updateConnectionStatus(false);
                mainHandler.post(() -> {
                    Toast.makeText(ViewTransportLocationActivity.this,
                            "Failed to connect to live updates: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void fetchDriverLocations() {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String token = SharedService.getAuthToken(this);

        Call<List<DriverLocation>> call = apiService.searchDriverLocations(token,
                homeUser.getSchoolId(),
                homeUser.getSession(),
                homeUser.getVehicleId(),
                currentDate);

        call.enqueue(new Callback<List<DriverLocation>>() {
            @Override
            public void onResponse(Call<List<DriverLocation>> call, Response<List<DriverLocation>> response) {
                loadingOverlay.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    allDriverLocations.clear();
                    allDriverLocations.addAll(response.body());
                    if (allDriverLocations.size() > MAX_LOCATION_HISTORY) {
                        allDriverLocations = new ArrayList<>(
                                allDriverLocations.subList(0, MAX_LOCATION_HISTORY)
                        );
                    }
                    displayLocations(allDriverLocations, homeUser);
                    updateLastUpdateTime();
                } else {
                    Toast.makeText(ViewTransportLocationActivity.this,
                            "Failed to fetch locations: " + response.message(),
                            Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<DriverLocation>> call, Throwable t) {
                loadingOverlay.setVisibility(View.GONE);
                Toast.makeText(ViewTransportLocationActivity.this,
                        "API call failed: " + t.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void displayLocations(List<DriverLocation> locations, HomeUser homeUser) {
        if (mapView == null || locations == null) return;

        // Clear previous overlays except the current location marker
        mapView.getOverlays().clear();
        if (currentLocationMarker != null) {
            mapView.getOverlays().add(currentLocationMarker);
        }

        List<GeoPoint> routePoints = new ArrayList<>();

        // Process driver locations
        for (int i = 0; i < locations.size(); i++) {
            DriverLocation location = locations.get(i);
            try {
                tvVehicleNumber.setText(location.getVehicleType()+"-"+location.getVehicleNumber());
                
                // Update driver info
                driverName = location.getDriverName();
                driverPhone = location.getDriverPhone();
                
                double lat = Double.parseDouble(location.getLatitude());
                double lng = Double.parseDouble(location.getLongitude());
                GeoPoint point = new GeoPoint(lat, lng);
                routePoints.add(point);

                // Create marker for current location
                if (i == 0) {
                    if (currentLocationMarker == null) {
                        currentLocationMarker = new Marker(mapView);
                    }
                    currentLocationMarker.setPosition(point);
                    currentLocationMarker.setTitle("Current Location");
                    String snippet = String.format("Driver: %s\nPhone: %s\nLast Update: %s",
                            driverName != null ? driverName : "N/A",
                            driverPhone != null ? driverPhone : "N/A",
                            location.getCurrentDateTime());
                    currentLocationMarker.setSnippet(snippet);
                    currentLocationMarker.setIcon(getResources().getDrawable(R.drawable.ic_driver_current_marker));

                    // Animate to current location if following
                    if (isFollowingVehicle) {
                        animateToLocation(location);
                    }
                } else {
                    // History markers
                    Marker historyMarker = new Marker(mapView);
                    historyMarker.setPosition(point);
                    historyMarker.setTitle("Previous Location");
                    historyMarker.setSnippet("Time: " + location.getCurrentDateTime());
                    historyMarker.setIcon(getResources().getDrawable(R.drawable.ic_driver_marker));
                    mapView.getOverlays().add(historyMarker);
                }
            } catch (Exception e) {
                Log.e("DisplayLocations", "Invalid location data", e);
            }
        }

        // Draw route line
        if (routePoints.size() > 1) {
            if (routePolyline == null) {
                routePolyline = new Polyline(mapView);
            }
            routePolyline.setPoints(routePoints);
            routePolyline.setColor(getResources().getColor(R.color.primaryColor));
            routePolyline.setWidth(5f);
            mapView.getOverlays().add(routePolyline);
        }

        // Add pickup and drop locations
        addPickupLocation(homeUser);
        addDropLocation(homeUser);

        // Calculate and display distance
        if (!locations.isEmpty() && homeUser.getPickUpLatitude() != null) {
            updateDistanceToPickup(locations.get(0), homeUser);
        }

        mapView.invalidate();
    }

    private void addPickupLocation(HomeUser homeUser) {
        if (homeUser.getPickUpLatitude() != null && homeUser.getPickUpLongitude() != null) {
            try {
                GeoPoint pickupPoint = new GeoPoint(
                        homeUser.getPickUpLatitude(),
                        homeUser.getPickUpLongitude()
                );
                Marker pickupMarker = new Marker(mapView);
                pickupMarker.setPosition(pickupPoint);
                pickupMarker.setTitle("Pickup Location");
                pickupMarker.setSnippet(homeUser.getPickUpLocation());
                pickupMarker.setIcon(getResources().getDrawable(R.drawable.ic_pickup_marker));
                mapView.getOverlays().add(pickupMarker);

                // Update pickup location text
                TextView tvPickupLocation = findViewById(R.id.tvPickupLocation);
                tvPickupLocation.setText(homeUser.getPickUpLocation());
            } catch (Exception e) {
                Log.e("Map", "Error adding pickup location", e);
            }
        }
    }

    private void addDropLocation(HomeUser homeUser) {
        if (homeUser.getDropLatitude() != null && homeUser.getDropLongitude() != null) {
            try {
                GeoPoint dropPoint = new GeoPoint(
                        homeUser.getDropLatitude(),
                        homeUser.getDropLongitude()
                );
                Marker dropMarker = new Marker(mapView);
                dropMarker.setPosition(dropPoint);
                dropMarker.setTitle("Drop Location");
                dropMarker.setSnippet(homeUser.getDropLocation());
                dropMarker.setIcon(getResources().getDrawable(R.drawable.ic_drop_location));
                mapView.getOverlays().add(dropMarker);

                // Update drop location text
                TextView tvDropLocation = findViewById(R.id.tvDropLocation);
                tvDropLocation.setText(homeUser.getDropLocation());
            } catch (Exception e) {
                Log.e("Map", "Error adding drop location", e);
            }
        }
    }

    private void animateToLocation(DriverLocation location) {
        try {
            double lat = Double.parseDouble(location.getLatitude());
            double lng = Double.parseDouble(location.getLongitude());
            GeoPoint point = new GeoPoint(lat, lng);

            mapView.getController().animateTo(point, DEFAULT_ZOOM, ANIMATION_DURATION);
        } catch (Exception e) {
            Log.e("Map", "Error animating to location", e);
        }
    }

    private void updateDistanceToPickup(DriverLocation currentLocation, HomeUser homeUser) {
        if (homeUser.getPickUpLatitude() == null || homeUser.getPickUpLongitude() == null) return;

        try {
            double vehicleLat = Double.parseDouble(currentLocation.getLatitude());
            double vehicleLng = Double.parseDouble(currentLocation.getLongitude());

            // Calculate distance using the Haversine formula
            double distance = calculateDistance(
                    vehicleLat, vehicleLng,
                    homeUser.getPickUpLatitude(),
                    homeUser.getPickUpLongitude()
            );

            // Update distance display
            TextView tvDistance = findViewById(R.id.tvDistance);
            tvDistance.setText(String.format("%.1f", distance));

            // Set a fixed ETA of 15 minutes
            TextView tvETA = findViewById(R.id.tvETA);
            tvETA.setText("~15 min");
        } catch (Exception e) {
            Log.e("Map", "Error calculating distance", e);
        }
    }

    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371; // Earth's radius in kilometers

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return R * c; // Distance in kilometers
    }

    private void disconnectRedis() {
        if (jedisPubSub != null && isSubscribed) {
            try {
                jedisPubSub.unsubscribe();
            } catch (Exception e) {
                Log.e("Redis", "Error unsubscribing", e);
            }
        }

        if (jedis != null) {
            try {
                jedis.close();
            } catch (Exception e) {
                Log.e("Redis", "Error closing Redis connection", e);
            }
        }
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
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mapView.onDetach();

        // Clean up Redis connection
        disconnectRedis();

        if (executorService != null) {
            executorService.shutdown();
        }
    }
}