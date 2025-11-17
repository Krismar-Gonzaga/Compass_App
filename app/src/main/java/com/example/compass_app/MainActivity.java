package com.example.compass_app;

import static androidx.core.content.ContextCompat.getSystemService;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.RotateAnimation;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity implements SensorEventListener, LocationListener {

    private ImageView compassImage;
    private TextView directionText;
    private TextView coordinatesText;
    private TextView degreesText;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor magnetometer;
    private float[] lastAccelerometer = new float[3];
    private float[] lastMagnetometer = new float[3];
    private boolean lastAccelerometerSet = false;
    private boolean lastMagnetometerSet = false;
    private float[] rotationMatrix = new float[9];
    private float[] orientation = new float[3];
    private LocationManager locationManager;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;

    // Variables from first compass code
    private Float azimuth_angle;
    private float current_degree = 0f;
    private float[] accel_read;
    private float[] magnetic_read;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        setupSensors();
        checkLocationPermission();
    }

    private void initializeViews() {
        compassImage = findViewById(R.id.compassImage);
        directionText = findViewById(R.id.directionText);
        coordinatesText = findViewById(R.id.coordinatesText);
        degreesText = findViewById(R.id.degreesText); // Add this TextView in your layout
    }

    private void setupSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);

        if (accelerometer == null || magnetometer == null) {
            Toast.makeText(this, "Compass not supported on this device", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            startLocationUpdates();
        }
    }

    private void startLocationUpdates() {
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {

            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 1, this);

            Location lastLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (lastLocation != null) {
                onLocationChanged(lastLocation);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates();
            } else {
                Toast.makeText(this, "Location permission is required for GPS coordinates", Toast.LENGTH_LONG).show();
                coordinatesText.setText("GPS: Permission denied");
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
        if (locationManager != null) {
            locationManager.removeUpdates(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        // Using the sensor reading approach from first compass code
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            accel_read = event.values.clone();
        }
        if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            magnetic_read = event.values.clone();
        }

        if (accel_read != null && magnetic_read != null) {
            float[] R = new float[9];
            float[] I = new float[9];

            boolean successful_read = SensorManager.getRotationMatrix(R, I, accel_read, magnetic_read);

            if (successful_read) {
                float[] orientation = new float[3];
                SensorManager.getOrientation(R, orientation);

                azimuth_angle = orientation[0];

                float degrees = ((float) Math.toDegrees(azimuth_angle) + 360) % 360;
                float clockwiseDegrees = (360 - degrees) % 360;
                int clockDegreesInt = Math.round(clockwiseDegrees);
                int degreesInt = Math.round(degrees);

                // Get pointer location and adapted degrees
                String locationPoint = pointerLocation(degreesInt);
                int adaptedDegrees = intAdaptor(clockDegreesInt);

                // Update all text views
                degreesText.setText(String.format("%d°", adaptedDegrees));
                directionText.setText(locationPoint);

                // Also show the full direction with degrees for better user experience
                updateDirectionText(degrees);

                // Smooth rotation animation from first compass code
                RotateAnimation rotate = new RotateAnimation(
                        current_degree,
                        -degreesInt,
                        Animation.RELATIVE_TO_SELF, 0.5f,
                        Animation.RELATIVE_TO_SELF, 0.5f
                );

                rotate.setDuration(10);
                rotate.setFillAfter(true);

                compassImage.startAnimation(rotate);
                current_degree = -degreesInt;
            }
        }
    }


    private String pointerLocation(int current_degrees){
        // Normalize degrees to 0-359
        int degrees = current_degrees % 360;
        if (degrees < 0) degrees += 360;

        if(degrees == 0 || degrees == 360){
            return "N";
        } else if (degrees <= 44) {
            return "N";
        } else if (degrees <= 89) {
            return "NE";
        } else if (degrees == 90) {
            return "E";
        } else if (degrees <= 134) {
            return "E";
        } else if (degrees <= 179) {
            return "SE";
        } else if (degrees == 180) {
            return "S";
        } else if (degrees <= 224) {
            return "S";
        } else if (degrees <= 269) {
            return "SW";
        } else if (degrees == 270) {
            return "W";
        } else if (degrees <= 314) {
            return "W";
        } else {
            return "NW";
        }
    }


    private int intAdaptor(int current_degree){
        if (current_degree <= 89){
            return current_degree;
        }
        else if(current_degree <= 179){
            return current_degree - 90;
        } else if (current_degree <= 269) {
            return current_degree - 180;
        }
        else{
            return current_degree - 270;
        }
    }


    private void updateDirectionText(float degrees) {
        String direction;

        // Normalize degrees to 0-360 range
        float normalizedDegrees = degrees < 0 ? degrees + 360 : degrees;

        // Standard direction mapping for additional context
        if (normalizedDegrees >= 337.5 || normalizedDegrees < 22.5) {
            direction = "N";
        } else if (normalizedDegrees >= 22.5 && normalizedDegrees < 67.5) {
            direction = "NE";
        } else if (normalizedDegrees >= 67.5 && normalizedDegrees < 112.5) {
            direction = "E";
        } else if (normalizedDegrees >= 112.5 && normalizedDegrees < 157.5) {
            direction = "SE";
        } else if (normalizedDegrees >= 157.5 && normalizedDegrees < 202.5) {
            direction = "S";
        } else if (normalizedDegrees >= 202.5 && normalizedDegrees < 247.5) {
            direction = "SW";
        } else if (normalizedDegrees >= 247.5 && normalizedDegrees < 292.5) {
            direction = "W";
        } else {
            direction = "NW";
        }

        // You can use this for additional display if needed
        // For example, update a secondary text view
    }

    @Override
    public void onLocationChanged(Location location) {
        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        coordinatesText.setText(String.format("Lat: %.6f, Lon: %.6f", latitude, longitude));
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not used in this implementation
    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {}

    @Override
    public void onProviderEnabled(String provider) {}

    @Override
    public void onProviderDisabled(String provider) {}
}