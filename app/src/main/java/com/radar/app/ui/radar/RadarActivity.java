package com.radar.app.ui.radar;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.FragmentManager;

import com.naver.maps.geometry.LatLng;
import com.naver.maps.map.CameraPosition;
import com.naver.maps.map.MapFragment;
import com.naver.maps.map.NaverMap;
import com.naver.maps.map.NaverMapOptions;
import com.naver.maps.map.OnMapReadyCallback;
import com.naver.maps.map.overlay.Marker;
import com.naver.maps.map.util.MarkerIcons;
import com.radar.app.R;

import com.radar.app.data.DummyData;
import com.radar.app.data.model.Appointment;
import com.radar.app.data.model.RadarMember;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PointF;

import com.naver.maps.geometry.LatLngBounds;
import com.naver.maps.map.CameraUpdate;
import com.naver.maps.map.overlay.OverlayImage;

public class RadarActivity extends AppCompatActivity implements OnMapReadyCallback {


    private static final LatLng DESTINATION = new LatLng(37.4979, 127.0276);

    private NaverMap naverMap;
    private Appointment appointment;
    private List<RadarMember> members;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_radar);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        appointment = DummyData.getRadarAppointment();
        members = DummyData.getRadarMembers();
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        showAppointmentInfo();
        addMemberAvatars();
        setupMap();
    }
    private void showAppointmentInfo() {
        TextView tvTitle = findViewById(R.id.tv_title);
        TextView tvPlace = findViewById(R.id.tv_place);
        TextView tvTimeInfo = findViewById(R.id.tv_time_info);

        String now = new SimpleDateFormat("HH:mm", Locale.KOREA).format(new Date());

        tvTitle.setText(appointment.getTitle());
        tvPlace.setText(appointment.getPlace());
        tvTimeInfo.setText(appointment.getTime() + " 약속 · 지금 " + now);
    }
    private void addMemberAvatars() {
        LinearLayout layoutMembers = findViewById(R.id.layout_members);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (RadarMember member : members) {
            View item = inflater.inflate(R.layout.item_radar_member, layoutMembers, false);

            View circle = item.findViewById(R.id.view_circle);
            TextView tvName = item.findViewById(R.id.tv_name);

            int color = ContextCompat.getColor(this, member.getColorResId());
            circle.setBackgroundTintList(ColorStateList.valueOf(color));
            tvName.setText(member.getName());

            layoutMembers.addView(item);
        }
    }

    private void setupMap() {
        FragmentManager fm = getSupportFragmentManager();
        MapFragment mapFragment = (MapFragment) fm.findFragmentById(R.id.map_fragment);
        if (mapFragment == null) {
            NaverMapOptions options = new NaverMapOptions().useTextureView(true);
            mapFragment = MapFragment.newInstance(options);
            fm.beginTransaction().add(R.id.map_fragment, mapFragment).commit();
        }
        mapFragment.getMapAsync(this);
    }

    @Override
    public void onMapReady(NaverMap naverMap) {
        this.naverMap = naverMap;
        naverMap.getUiSettings().setZoomControlEnabled(false);

        Marker destinationMarker = new Marker();
        destinationMarker.setPosition(DESTINATION);
        destinationMarker.setIcon(MarkerIcons.BLACK);
        destinationMarker.setIconTintColor(ContextCompat.getColor(this, R.color.orange));
        destinationMarker.setMap(naverMap);

        addMemberMarkers(naverMap);
        fitCameraToAll(naverMap);
    }
    private void addMemberMarkers(NaverMap naverMap) {
        for (RadarMember member : members) {
            Marker marker = new Marker();
            marker.setPosition(new LatLng(member.getLatitude(), member.getLongitude()));

            int color = ContextCompat.getColor(this, member.getColorResId());
            marker.setIcon(createCircleIcon(color));
            marker.setAnchor(new PointF(0.5f, 0.5f));

            marker.setMap(naverMap);
        }
    }
    private void fitCameraToAll(NaverMap naverMap) {
        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        builder.include(DESTINATION);
        for (RadarMember member : members) {
            builder.include(new LatLng(member.getLatitude(), member.getLongitude()));
        }

        float density = getResources().getDisplayMetrics().density;
        int side = (int) (40 * density);
        int bottom = (int) (100 * density);
        naverMap.moveCamera(CameraUpdate.fitBounds(builder.build(), side, side, side, bottom));
    }
    private OverlayImage createCircleIcon(int color) {
        int size = (int) (36 * getResources().getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float center = size / 2f;

        paint.setColor(Color.WHITE);
        canvas.drawCircle(center, center, center, paint);

        paint.setColor(color);
        canvas.drawCircle(center, center, center - size * 0.1f, paint);

        return OverlayImage.fromBitmap(bitmap);
    }
}