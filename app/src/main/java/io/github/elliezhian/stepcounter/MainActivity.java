package io.github.elliezhian.stepcounter;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.progressindicator.CircularProgressIndicator;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private static final int GOAL = 6000;

    private SensorManager sensorManager;
    private Sensor stepSensor;
    private SharedPreferences prefs;
    private TextView stepsText, statusText;
    private CircularProgressIndicator progress;
    private float total = -1;
    private int testSteps = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        stepsText = findViewById(R.id.stepsText);
        statusText = findViewById(R.id.statusText);
        progress = findViewById(R.id.progress);
        progress.setMax(GOAL);

        prefs = getSharedPreferences("steps", MODE_PRIVATE);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);

        findViewById(R.id.resetButton).setOnClickListener(v -> {
            testSteps = 0;
            show(0);
            if (total >= 0) prefs.edit().putFloat("baseline", total).apply();
        });

        findViewById(R.id.testButton).setOnClickListener(v -> {
            testSteps += 100;
            show(testSteps);
        });

        if (!hasPermission()) {
            requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, 1);
        }
    }

    private boolean hasPermission() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (stepSensor == null) {
            statusText.setText("This device has no step sensor");
        } else if (!hasPermission()) {
            statusText.setText("Allow physical activity access to count steps");
        } else {
            statusText.setText("Start walking");
            sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        total = event.values[0]; // steps since the phone restarted
        float baseline = prefs.getFloat("baseline", -1);
        if (baseline < 0 || total < baseline) {
            baseline = baseline < 0 ? total : 0;
            prefs.edit().putFloat("baseline", baseline).apply();
        }
        show((int) (total - baseline));
    }

    private void show(int steps) {
        stepsText.setText(String.valueOf(steps));
        progress.setProgressCompat(Math.min(steps, GOAL), true);
    }

    @Override
    public void onAccuracyChanged(@NonNull Sensor sensor, int accuracy) {
    }
}