package com.example.vivochargemonitor;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView batteryPercent;
    private TextView chargingStatus;
    private TextView timeRemaining;
    private TextView batteryHealth;

    private int previousLevel = -1;
    private long previousTime = 0;
    private double minutesPerPercent = -1;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateBattery(intent);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        batteryPercent = findViewById(R.id.batteryPercent);
        chargingStatus = findViewById(R.id.chargingStatus);
        timeRemaining = findViewById(R.id.timeRemaining);
        batteryHealth = findViewById(R.id.batteryHealth);

        Intent battery = registerReceiver(
            batteryReceiver,
            new IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        );
        if (battery != null) {
            updateBattery(battery);
        }
    }

    private void updateBattery(Intent intent) {
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1);

        if (level < 0 || scale <= 0) {
            batteryPercent.setText("Battery: --%");
            return;
        }

        int percent = Math.min(100, Math.max(0, (int) (level * 100f / scale)));
        batteryPercent.setText("Battery: " + percent + "%");

        boolean charging =
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL;

        if (status == BatteryManager.BATTERY_STATUS_FULL) {
            chargingStatus.setText("Charging complete");
            timeRemaining.setText("Time until full: 0 minutes");
            previousLevel = -1;
            minutesPerPercent = -1;
        } else if (charging) {
            chargingStatus.setText("Phone is charging");

            long now = System.currentTimeMillis();
            if (previousLevel >= 0 && percent > previousLevel && previousTime > 0) {
                long elapsed = now - previousTime;
                int gained = percent - previousLevel;

                if (elapsed > 0 && gained > 0) {
                    double newRate = (elapsed / 60000.0) / gained;
                    if (minutesPerPercent < 0) {
                        minutesPerPercent = newRate;
                    } else {
                        minutesPerPercent =
                            (minutesPerPercent * 0.6) + (newRate * 0.4);
                    }
                }
            }

            if (minutesPerPercent > 0) {
                int minutes = (int) Math.ceil(
                    (100 - percent) * minutesPerPercent
                );
                timeRemaining.setText(
                    "Estimated time until full: " + minutes + " minutes"
                );
            } else {
                timeRemaining.setText("Estimating charging speed...");
            }

            previousLevel = percent;
            previousTime = now;
        } else {
            chargingStatus.setText("Not charging");
            timeRemaining.setText("Time until full: --");
            previousLevel = -1;
            previousTime = 0;
            minutesPerPercent = -1;
        }

        if (health == BatteryManager.BATTERY_HEALTH_GOOD) {
            batteryHealth.setText("Battery condition: Android reports Good");
        } else if (health == BatteryManager.BATTERY_HEALTH_OVERHEAT) {
            batteryHealth.setText("Battery condition: Overheating");
        } else if (health == BatteryManager.BATTERY_HEALTH_DEAD) {
            batteryHealth.setText("Battery condition: Android reports a problem");
        } else if (health == BatteryManager.BATTERY_HEALTH_COLD) {
            batteryHealth.setText("Battery condition: Too cold");
        } else {
            batteryHealth.setText("Battery condition: Not reported by phone");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException ignored) {
        }
    }
}
