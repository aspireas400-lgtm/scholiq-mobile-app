package com.scholiq.activity.common.transport;

import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.DriverLocation;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.Route;
import com.scholiq.dto.Vehicle;
import com.scholiq.utils.SharedService;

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

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class TransportActivity extends AppCompatActivity {
    private Spinner vehicleSpinner;
    private TextView locationTextView;
    private List<Vehicle> vehicleList = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private Vehicle selectedVehicle;
    private MapView mapView;
    private HomeUser homeUser;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transport);
        vehicleSpinner = findViewById(R.id.vehicleSpinner);
        locationTextView = findViewById(R.id.locationTextView);
        fetchVehicles();
        mapView = findViewById(R.id.mapView);
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        vehicleSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedVehicle = vehicleList.get(position);
                fetchDriverLocations(selectedVehicle.getId());
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });
    }

    private void fetchDriverLocations(Long vehicleId) {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String token = SharedService.getAuthToken(this);
        Call<List<DriverLocation>> call = apiService.searchDriverLocations(token,
                homeUser.getSchoolId(),    // School ID from user details
                homeUser.getSession(),     // Session from user details
                vehicleId,   // Vehicle ID
                currentDate                // Current date
        );

        // Enqueue the API call
        call.enqueue(new Callback<List<DriverLocation>>() {
            @Override
            public void onResponse(Call<List<DriverLocation>> call, Response<List<DriverLocation>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    displayLocations(response.body(), homeUser);
                    Toast.makeText(TransportActivity.this, "Locations fetched successfully!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(TransportActivity.this, "Error: " + response.message(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<List<DriverLocation>> call, Throwable t) {
                Toast.makeText(TransportActivity.this, "Failed to fetch driver locations. Please try again.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void displayLocations(List<DriverLocation> locations, HomeUser homeUser) {
        if (mapView == null) return;

        // Clear previous markers and overlays
        mapView.getOverlays().clear();

        List<GeoPoint> routePoints = new ArrayList<>();

        // Add driver locations
        for (DriverLocation location : locations) {
            try {
                double lat = Double.parseDouble(location.getLatitude());
                double lng = Double.parseDouble(location.getLongitude());

                GeoPoint point = new GeoPoint(lat, lng);
                routePoints.add(point); // Add driver location to route

                Marker marker = new Marker(mapView);
                marker.setPosition(point);
                marker.setTitle("Driver Location");
                marker.setSnippet("Latitude: " + lat + ", Longitude: " + lng);
                marker.setIcon(getResources().getDrawable(R.drawable.ic_driver_marker)); // Custom icon for driver
                mapView.getOverlays().add(marker);

                // Move camera to the first driver location
                if (locations.indexOf(location) == 0) {
                    mapView.getController().setZoom(15.0);
                    mapView.getController().setCenter(point);
                }
            } catch (Exception e) {
                Log.e("DisplayLocations", "Invalid latitude/longitude for driver location", e);
            }
        }

        // Add pickup location
        if (homeUser.getPickUpLatitude() != null && homeUser.getPickUpLongitude() != null) {
            try {
                GeoPoint pickupPoint = new GeoPoint(homeUser.getPickUpLatitude(), homeUser.getPickUpLongitude());
                routePoints.add(pickupPoint); // Add pickup location to route

                Marker pickupMarker = new Marker(mapView);
                pickupMarker.setPosition(pickupPoint);
                pickupMarker.setTitle("Pickup Location");
                pickupMarker.setSnippet("Location: " + homeUser.getPickUpLocation());
                pickupMarker.setIcon(getResources().getDrawable(R.drawable.ic_pickup_marker)); // Custom icon for pickup
                mapView.getOverlays().add(pickupMarker);
            } catch (Exception e) {
                Log.e("DisplayLocations", "Invalid latitude/longitude for pickup location", e);
            }
        }

        // Add drop location
        if (homeUser.getDropLatitude() != null && homeUser.getDropLongitude() != null) {
            try {
                GeoPoint dropPoint = new GeoPoint(homeUser.getDropLatitude(), homeUser.getDropLongitude());
                routePoints.add(dropPoint); // Add drop location to route

                Marker dropMarker = new Marker(mapView);
                dropMarker.setPosition(dropPoint);
                dropMarker.setTitle("Drop Location");
                dropMarker.setSnippet("Location: " + homeUser.getDropLocation());
                dropMarker.setIcon(getResources().getDrawable(R.drawable.ic_drop_marker)); // Custom icon for drop
                mapView.getOverlays().add(dropMarker);
            } catch (Exception e) {
                Log.e("DisplayLocations", "Invalid latitude/longitude for drop location", e);
            }
        }

        // Draw route using Polyline
        if (routePoints.size() > 1) {
            Polyline routeLine = new Polyline();
            routeLine.setPoints(routePoints);
            routeLine.setColor(getResources().getColor(R.color.secondaryColor)); // Set route line color
            routeLine.setWidth(10f); // Set line width
            mapView.getOverlays().add(routeLine);
        }

        // Refresh the map view
        mapView.invalidate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume(); // Needed for OSMDroid lifecycle
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause(); // Needed for OSMDroid lifecycle
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mapView.onDetach(); // Cleanup resources
    }

    private void fetchVehicles() {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService apiService = retrofit.create(ApiService.class);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String token = SharedService.getAuthToken(this);
        Call<List<Vehicle>> call = apiService.getVehiclesBySchoolAndSession(token, homeUser.getSchoolId(), homeUser.getSession()); // Replace with dynamic values

        call.enqueue(new Callback<List<Vehicle>>() {
            @Override
            public void onResponse(Call<List<Vehicle>> call, Response<List<Vehicle>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    vehicleList.clear();
                    vehicleList.addAll(response.body());

                    List<String> vehicleNames = new ArrayList<>();
                    for (Vehicle vehicle : vehicleList) {
                        String origin = null;
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                            origin = (vehicle.getRoutes() != null && !vehicle.getRoutes().isEmpty()) ?
                                    vehicle.getRoutes().stream()
                                            .filter(route -> "Origin".equals(route.getRouteType()))
                                            .findFirst()
                                            .map(Route::getRouteName)
                                            .orElse(" ! ") :
                                    " ! ";

                        }
                        vehicleNames.add(vehicle.getVehicleName() + "-" + origin);
                    }
                    adapter = new ArrayAdapter<>(TransportActivity.this, android.R.layout.simple_spinner_item, vehicleNames);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    vehicleSpinner.setAdapter(adapter);
                    Toast.makeText(TransportActivity.this, "Vehicles fetched successfully!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(TransportActivity.this, "Error fetching vehicles: " + response.message(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<List<Vehicle>> call, Throwable t) {
                Toast.makeText(TransportActivity.this, "Failed to fetch vehicles. Please try again.", Toast.LENGTH_LONG).show();
            }
        });
    }
}
