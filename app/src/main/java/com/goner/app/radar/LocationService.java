package com.goner.app.radar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.goner.app.R;
import com.goner.app.ApiClient;
import com.goner.app.data.repo.RadarRepo;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class LocationService extends Service {

    public static final String EXTRA_APPOINTMENT_ID = "appointment_id";
    public static final String EXTRA_DEST_LAT = "dest_lat";
    public static final String EXTRA_DEST_LNG = "dest_lng";
    public static final String EXTRA_END_TIME = "end_time"; // 약속 끝나는 시각 (millis). 이때 알아서 꺼짐

    private static final String CHANNEL_ID = "location";
    private static final float ARRIVE_DISTANCE = 100;
    private static final float MAX_ACCURACY = 50;
    private static final long INTERVAL = 10 * 1000;

    private FusedLocationProviderClient locationClient;
    private String appointmentId;
    private double destLat;
    private double destLng;
    private boolean tracking = false;
    private boolean arriving = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable stopAtEnd = this::stopSelf;

    private final LocationCallback locationCallback = new LocationCallback() {
        @Override
        public void onLocationResult(LocationResult result) {
            Location location = result.getLastLocation();
            if (location != null) {
                uploadLocation(location);
            }
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            return START_NOT_STICKY;
        }
        // 미루기로 끝나는 시각이 바뀔 수 있어서 이미 돌고 있어도 매번 다시 잡음
        long endTime = intent.getLongExtra(EXTRA_END_TIME, 0);
        if (endTime > 0) {
            handler.removeCallbacks(stopAtEnd);
            handler.postDelayed(stopAtEnd, Math.max(endTime - System.currentTimeMillis(), 0));
        }
        if (tracking) {
            return START_NOT_STICKY;
        }
        appointmentId = intent.getStringExtra(EXTRA_APPOINTMENT_ID);
        destLat = intent.getDoubleExtra(EXTRA_DEST_LAT, 0);
        destLng = intent.getDoubleExtra(EXTRA_DEST_LNG, 0);

        ServiceCompat.startForeground(this, 1, createNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);

        try {
            locationClient = LocationServices.getFusedLocationProviderClient(this);
            LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVAL).build();
            locationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper());
            tracking = true;
        } catch (SecurityException e) {
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private Notification createNotification() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "위치 공유",
                    NotificationManager.IMPORTANCE_LOW);
            manager.createNotificationChannel(channel);
        }
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_clock_radar)
                .setContentTitle("위치 공유 중")
                .setContentText("약속 장소에 도착하면 자동으로 끝나요")
                .setOngoing(true)
                .build();
    }

    private void uploadLocation(Location location) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            stopSelf();
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("lat", location.getLatitude());
        data.put("lng", location.getLongitude());
        data.put("accuracy", location.getAccuracy());
        data.put("updatedAt", ServerValue.TIMESTAMP);

        FirebaseDatabase.getInstance().getReference("locations")
                .child(appointmentId).child(uid).setValue(data)
                .addOnSuccessListener(unused -> {
                    if (isNearDestination(location)) {
                        arrive();
                    }
                })
                .addOnFailureListener(e -> {
                    // 출발 안 했거나 공유 시한 지나면 서버 규칙이 막음 → 더 보낼 수 없어서 멈춤
                    Log.w("LocationService", "위치 업로드 실패", e);
                    stopSelf();
                });
    }

    private boolean isNearDestination(Location location) {
        float[] distance = new float[1];
        Location.distanceBetween(location.getLatitude(), location.getLongitude(), destLat, destLng, distance);
        return distance[0] <= ARRIVE_DISTANCE && location.getAccuracy() <= MAX_ACCURACY;
    }

    private void arrive() {
        if (arriving) return;
        arriving = true;

        JSONObject body = new JSONObject();
        try {
            body.put("appointmentId", appointmentId);
        } catch (Exception e) {
        }
        RadarRepo.post(ApiClient.ARRIVAL_URL + "/arrive", body).addOnSuccessListener(result -> {
            stopSelf();
        }).addOnFailureListener(e -> {
            String error = RadarRepo.errorCode(e);
            arriving = false;
            if (error.equals("already_arrived") || error.equals("appointment_closed")
                    || error.equals("not_joined") || error.equals("appointment_not_found")) {
                stopSelf();
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(stopAtEnd);
        if (locationClient != null) {
            locationClient.removeLocationUpdates(locationCallback);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
