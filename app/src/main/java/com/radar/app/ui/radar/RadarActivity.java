package com.radar.app.ui.radar;

import android.content.Context;
import android.content.Intent;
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

public class RadarActivity extends AppCompatActivity implements OnMapReadyCallback {

    public static final String EXTRA_APPOINTMENT_ID = "appointment_id";

    private static final LatLng DESTINATION = new LatLng(37.4979, 127.0276);

    private NaverMap naverMap;

    public static void start(Context context, int appointmentId) {
        Intent intent = new Intent(context, RadarActivity.class);
        intent.putExtra(EXTRA_APPOINTMENT_ID, appointmentId);
        context.startActivity(intent);
    }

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

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        addMemberAvatars();
        setupMap();
    }

    private void addMemberAvatars() {
        LinearLayout layoutMembers = findViewById(R.id.layout_members);
        LayoutInflater inflater = LayoutInflater.from(this);

        String[] names = {"민수", "나", "지현", "준호"};
        int[] colors = {R.color.member_1, R.color.member_2, R.color.member_3, R.color.member_4};

        for (int i = 0; i < names.length; i++) {
            View item = inflater.inflate(R.layout.item_radar_member, layoutMembers, false);

            View circle = item.findViewById(R.id.view_circle);
            TextView tvName = item.findViewById(R.id.tv_name);

            int color = ContextCompat.getColor(this, colors[i]);
            circle.setBackgroundTintList(ColorStateList.valueOf(color));
            tvName.setText(names[i]);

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
        naverMap.setCameraPosition(new CameraPosition(DESTINATION, 15));
        naverMap.getUiSettings().setZoomControlEnabled(false);

        Marker destinationMarker = new Marker();
        destinationMarker.setPosition(DESTINATION);
        destinationMarker.setIcon(MarkerIcons.BLACK);
        destinationMarker.setIconTintColor(ContextCompat.getColor(this, R.color.orange));
        destinationMarker.setMap(naverMap);
    }
}