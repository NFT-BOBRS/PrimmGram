/* PrimmGram, GPL v2 or later */
package com.primmgram.ui;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;
import android.view.Surface;
import android.view.WindowManager;

import com.primmgram.design.Slosh;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

/**
 * Lets the water feel which way the phone is held. The sensor runs only while water is drawn and flows; it stops
 * by itself when the water rests or the app is left. The readings stay in memory and go nowhere.
 */
final class WaterTilt implements SensorEventListener {
    private static final WaterTilt THIS = new WaterTilt();
    private static final Slosh SLOSH = new Slosh();
    private static boolean listening, missing;

    private WaterTilt() {}

    static float slope() {
        return SLOSH.at(SystemClock.uptimeMillis());
    }

    static void listen() {
        if (listening || missing || ApplicationLoader.applicationContext == null) return;
        try {
            final SensorManager sensors = (SensorManager) ApplicationLoader.applicationContext.getSystemService(Context.SENSOR_SERVICE);
            Sensor sensor = sensors.getDefaultSensor(Sensor.TYPE_GRAVITY);
            if (sensor == null) sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            missing = sensor == null;
            listening = sensor != null && sensors.registerListener(THIS, sensor, SensorManager.SENSOR_DELAY_UI);
        } catch (Exception e) {
            missing = true;
            FileLog.e(e);
        }
    }

    private static void stop() {
        listening = false;
        ((SensorManager) ApplicationLoader.applicationContext.getSystemService(Context.SENSOR_SERVICE)).unregisterListener(THIS);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!Water.awake() || ApplicationLoader.mainInterfacePaused) {
            stop();
            return;
        }
        final float x = event.values[0], y = event.values[1];
        switch (((WindowManager) ApplicationLoader.applicationContext.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRotation()) {
            case Surface.ROTATION_90: SLOSH.gravity(-y, x); break;
            case Surface.ROTATION_180: SLOSH.gravity(-x, -y); break;
            case Surface.ROTATION_270: SLOSH.gravity(y, -x); break;
            default: SLOSH.gravity(x, y);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
