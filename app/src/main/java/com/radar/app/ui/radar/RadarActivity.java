package com.radar.app.ui.radar;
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

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.radar.app.data.api.ApiClient;
import com.radar.app.data.api.TimeUtil;
import com.radar.app.data.model.Appointment;
import com.radar.app.data.model.RadarMember;

import org.json.JSONArray;
import org.json.JSONObject;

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

import android.widget.NumberPicker;
import android.widget.Toast;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.Calendar;
import android.os.CountDownTimer;

public class RadarActivity extends AppCompatActivity implements OnMapReadyCallback {

    public static final String EXTRA_APPOINTMENT_ID = "appointment_id";
    private static final int[] MEMBER_COLORS = {
            R.color.member_1, R.color.member_2, R.color.member_3, R.color.member_4
    };

    private String appointmentId;
    private LatLng destination;
    private Marker destinationMarker;
    private String penalty = "";
    private ListenerRegistration appointmentListener;
    private ListenerRegistration participantsListener;
    private DatabaseReference locationsRef;
    private ValueEventListener locationsListener;
    private static final int REQUEST_LOCATION = 100;
    private String postponeState = "NONE";

    private NaverMap naverMap;
    private Appointment appointment;
    private List<RadarMember> members = new ArrayList<>();
    private MaterialButton btnMain;
    private List<Marker> memberMarkers = new ArrayList<>();
    private boolean isDeparted = false;
    private boolean isArrived = false;
    private int selectedPostpone = 20;
    private CountDownTimer postponeTimer;
    private int postponeLeft = 1;
    private CountDownTimer incomingTimer;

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
        appointmentId = getIntent().getStringExtra(EXTRA_APPOINTMENT_ID);
        if (appointmentId == null) {
            Toast.makeText(this, "약속 정보가 없어요", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        btnMain = findViewById(R.id.btn_main);
        btnMain.setOnClickListener(v -> {
            if (appointment == null) {
                return;
            } else if (!isDeparted) {
                showDepartSheet();
            } else if (isArrived) {
                showArrivalSheet();
            } else if (postponeLeft == 0) {
                Toast.makeText(this, "이 약속에서는 더 미룰 수 없어요", Toast.LENGTH_SHORT).show();
            } else {
                showPostponeSheet();
            }
        });
        findViewById(R.id.btn_cancel_postpone).setVisibility(View.GONE);
        setupMap();
        listenAppointment();
    }

    private void listenAppointment() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        appointmentListener = db.collection("appointments").document(appointmentId)
                .addSnapshotListener((snapshot, error) -> loadDetail());
        participantsListener = db.collection("appointments").document(appointmentId)
                .collection("participants")
                .addSnapshotListener((snapshot, error) -> loadDetail());
    }

    private void loadDetail() {
        ApiClient.get(ApiClient.APPOINTMENT + "/detail?id=" + appointmentId, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject result) {
                if (isFinishing()) return;
                applyDetail(result);
            }

            @Override
            public void onError(String error) {
                if (isFinishing()) return;
                Toast.makeText(RadarActivity.this,
                        "약속을 불러오지 못했어요 (" + error + ")", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void applyDetail(JSONObject json) {
        boolean firstLoad = appointment == null;
        String time = json.optString("appointmentTime");
        appointment = new Appointment(appointmentId, json.optString("title"),
                TimeUtil.month(time), TimeUtil.date(time), TimeUtil.time(time),
                json.optString("placeName"), new ArrayList<>());
        destination = new LatLng(json.optDouble("placeLat"), json.optDouble("placeLng"));
        penalty = toPenaltyText(json.optString("penaltyType"), json.optString("penaltyText"));

        JSONObject postpone = json.optJSONObject("postpone");
        List<String> agreeUids = toList(postpone == null ? null : postpone.optJSONArray("agreeUids"));

        List<RadarMember> newMembers = new ArrayList<>();
        JSONArray array = json.optJSONArray("participants");
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                JSONObject p = array.optJSONObject(i);
                String status = p.optString("status");
                if (status.equals("INVITED") || status.equals("DECLINED")) continue;

                String uid = p.optString("uid");
                int color = MEMBER_COLORS[newMembers.size() % MEMBER_COLORS.length];
                RadarMember member = new RadarMember(uid, p.optString("nickname"),
                        p.optString("friendCode"), color,
                        p.optBoolean("isMe"), TimeUtil.time(p.optString("departedAt")),
                        agreeUids.contains(uid), TimeUtil.time(p.optString("arrivedAt")));
                member.setResult(p.optInt("lateMinutes"), status.equals("ABSENT"));
                for (RadarMember old : members) {
                    if (old.getUid().equals(uid)) {
                        member.copyLocalState(old);
                    }
                }
                if (member.isMe()) {
                    if (!member.getDepartTime().isEmpty()) isDeparted = true;
                    if (!member.getArrivalTime().isEmpty() && !isArrived) {
                        isArrived = true;
                        if (!firstLoad) {
                            Toast.makeText(this, "목적지에 도착했어요", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
                newMembers.add(member);
            }
        }
        members = newMembers;
        postponeLeft = postpone == null ? 1 : 0;

        if (json.optString("status").equals("ENDED")) {
            openEndScreen();
            return;
        }
        scheduleFinish(TimeUtil.parse(json.optString("endTime")));

        showAppointmentInfo();
        addMemberAvatars();
        if (isDeparted) {
            listenLocations();
            if (!isArrived && hasLocationPermission()
                    && getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                startLocationService();
            }
        }
        updateMainButton();
        updateMap();
        handlePostpone(postpone);
    }

    private String toPenaltyText(String type, String text) {
        if (type.equals("MEAL")) return "밥";
        if (type.equals("COFFEE")) return "커피";
        if (type.equals("CUSTOM")) return text;
        return "";
    }

    private List<String> toList(JSONArray array) {
        List<String> list = new ArrayList<>();
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                list.add(array.optString(i));
            }
        }
        return list;
    }

    private String findName(String uid) {
        for (RadarMember member : members) {
            if (member.getUid().equals(uid)) return member.getName();
        }
        return "";
    }

    private void handlePostpone(JSONObject postpone) {
        if (postpone == null) return;

        String status = postpone.optString("status");
        int minutes = postpone.optInt("minutes");
        Date expiresAt = TimeUtil.parse(postpone.optString("expiresAt"));
        long millisLeft = expiresAt == null ? 0 : expiresAt.getTime() - System.currentTimeMillis();

        if (status.equals("PENDING") && millisLeft > 0) {
            postponeState = "PENDING";
            selectedPostpone = minutes;
            if (postpone.optBoolean("isRequester")) {
                showPostponeWaitCard(millisLeft);
            } else if (postpone.optString("myVote").equals("NONE")) {
                showIncomingPostponeCard(postpone.optString("requesterNickname"), minutes, millisLeft);
            } else {
                hideIncomingPostponeCard();
            }
        } else if (postponeState.equals("PENDING")) {
            postponeState = "DONE";
            hidePostponeWaitCard();
            hideIncomingPostponeCard();
            List<String> rejectUids = toList(postpone.optJSONArray("rejectUids"));
            if (status.equals("APPROVED")) {
                approvePostpone(minutes);
            } else if (!rejectUids.isEmpty()) {
                rejectPostpone(findName(rejectUids.get(0)));
            } else {
                timeoutPostpone();
            }
        }
    }

    private void updateMainButton() {
        if (findViewById(R.id.card_postpone_wait).getVisibility() == View.VISIBLE) {
            return;
        }
        if (isArrived) {
            btnMain.setText("현황 보기");
            btnMain.setIcon(null);
        } else if (isDeparted) {
            btnMain.setText("제발 시간 미뤄주세요");
            btnMain.setIconResource(R.drawable.ic_clock);
            btnMain.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
            btnMain.setIconTint(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.white)));
        }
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
        layoutMembers.removeAllViews();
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
    private void showDepartSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.sheet_depart, null);
        dialog.setContentView(view);

        NumberPicker pickerHour = view.findViewById(R.id.picker_hour);
        NumberPicker pickerMinute = view.findViewById(R.id.picker_minute);
        TextView tvArrivalTime = view.findViewById(R.id.tv_arrival_time);
        TextView tvArrivalDiff = view.findViewById(R.id.tv_arrival_diff);
        MaterialButton btnDepart = view.findViewById(R.id.btn_depart);

        pickerHour.setMinValue(0);
        pickerHour.setMaxValue(11);

        pickerMinute.setMinValue(0);
        pickerMinute.setMaxValue(5);
        pickerMinute.setDisplayedValues(new String[]{"0", "10", "20", "30", "40", "50"});
        pickerMinute.setValue(1);

        updateArrivalTime(pickerHour, pickerMinute, tvArrivalTime, tvArrivalDiff);

        pickerHour.setOnValueChangedListener((picker, oldVal, newVal) ->
                updateArrivalTime(pickerHour, pickerMinute, tvArrivalTime, tvArrivalDiff));
        pickerMinute.setOnValueChangedListener((picker, oldVal, newVal) ->
                updateArrivalTime(pickerHour, pickerMinute, tvArrivalTime, tvArrivalDiff));

        btnDepart.setOnClickListener(v -> {
            dialog.dismiss();
            depart();
        });

        dialog.show();
    }

    private void updateArrivalTime(NumberPicker pickerHour, NumberPicker pickerMinute,
                                   TextView tvArrivalTime, TextView tvArrivalDiff) {
        int travelMinutes = pickerHour.getValue() * 60 + pickerMinute.getValue() * 10;

        Calendar arrival = Calendar.getInstance();
        arrival.add(Calendar.MINUTE, travelMinutes);
        tvArrivalTime.setText(new SimpleDateFormat("HH:mm", Locale.KOREA).format(arrival.getTime()));

        String[] parts = appointment.getTime().split(":");
        int appointmentMinutes = Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
        int arrivalMinutes = arrival.get(Calendar.HOUR_OF_DAY) * 60 + arrival.get(Calendar.MINUTE);
        int diff = appointmentMinutes - arrivalMinutes;

        if (diff > 0) {
            tvArrivalDiff.setText("약속보다 " + diff + "분 일찍 도착해요");
        } else if (diff == 0) {
            tvArrivalDiff.setText("약속 시간에 딱 맞춰 도착해요");
        } else {
            tvArrivalDiff.setText("약속보다 " + (-diff) + "분 늦게 도착해요");
        }
    }

    private void depart() {
        if (!hasLocationPermission()) {
            List<String> permissions = new ArrayList<>();
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (Build.VERSION.SDK_INT >= 33) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS);
            }
            ActivityCompat.requestPermissions(this, permissions.toArray(new String[0]), REQUEST_LOCATION);
            return;
        }

        JSONObject body = new JSONObject();
        try {
            body.put("appointmentId", appointmentId);
        } catch (Exception e) {
        }
        ApiClient.post(ApiClient.ARRIVAL + "/depart", body, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject result) {
                if (isFinishing()) return;
                isDeparted = true;
                startLocationService();
                listenLocations();
                updateMainButton();
                updateMap();
            }

            @Override
            public void onError(String error) {
                if (isFinishing()) return;
                if (error.equals("too_early")) {
                    Toast.makeText(RadarActivity.this, "약속 2시간 전부터 출발할 수 있어요", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(RadarActivity.this, "출발하지 못했어요 (" + error + ")", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_LOCATION) return;
        if (hasLocationPermission()) {
            depart();
        } else {
            Toast.makeText(this, "위치 권한이 있어야 출발할 수 있어요", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void startLocationService() {
        Intent intent = new Intent(this, LocationService.class);
        intent.putExtra(LocationService.EXTRA_APPOINTMENT_ID, appointmentId);
        intent.putExtra(LocationService.EXTRA_DEST_LAT, destination.latitude);
        intent.putExtra(LocationService.EXTRA_DEST_LNG, destination.longitude);
        ContextCompat.startForegroundService(this, intent);
    }

    private void listenLocations() {
        if (locationsListener != null) return;
        locationsRef = FirebaseDatabase.getInstance().getReference("locations").child(appointmentId);
        locationsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot child : snapshot.getChildren()) {
                    Double lat = child.child("lat").getValue(Double.class);
                    Double lng = child.child("lng").getValue(Double.class);
                    if (lat == null || lng == null) continue;
                    for (RadarMember member : members) {
                        if (member.getUid().equals(child.getKey())) {
                            member.setLocation(lat, lng);
                        }
                    }
                }
                updateMap();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                locationsListener = null;
            }
        };
        locationsRef.addValueEventListener(locationsListener);
    }
    private void showPokeSheet(RadarMember member) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.sheet_poke, null);
        dialog.setContentView(view);

        View avatar = view.findViewById(R.id.view_poke_avatar);
        TextView tvName = view.findViewById(R.id.tv_poke_name);
        TextView tvMove = view.findViewById(R.id.tv_poke_move);
        TextView tvRemain = view.findViewById(R.id.tv_poke_remain);
        TextView tvDesc = view.findViewById(R.id.tv_poke_desc);
        TextView tvCount = view.findViewById(R.id.tv_poke_count);
        View card = view.findViewById(R.id.layout_poke_card);

        int color = ContextCompat.getColor(this, member.getColorResId());
        avatar.setBackgroundTintList(ColorStateList.valueOf(color));
        tvName.setText(member.getName());
        if (member.getDepartTime().isEmpty()) {
            tvMove.setText("아직 출발 전");
        } else {
            tvMove.setText("이동 중 · " + member.getDepartTime() + " 출발");
        }
        tvRemain.setText(getMinutesLeft() + "분");
        tvDesc.setText(member.getName() + "님을 재촉해요");
        tvCount.setText("x" + member.getPokeCount());

        card.setOnClickListener(v -> poke(member, tvCount));

        dialog.show();
    }

    private int getMinutesLeft() {
        Calendar now = Calendar.getInstance();
        int nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);

        String[] parts = appointment.getTime().split(":");
        int appointmentMinutes = Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);

        return Math.max(appointmentMinutes - nowMinutes, 0);
    }
    private void showPostponeSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.sheet_postpone, null);
        dialog.setContentView(view);

        View[] chips = {
                view.findViewById(R.id.chip_10),
                view.findViewById(R.id.chip_20),
                view.findViewById(R.id.chip_30)
        };
        TextView[] tvChipMinutes = {
                view.findViewById(R.id.tv_chip_10),
                view.findViewById(R.id.tv_chip_20),
                view.findViewById(R.id.tv_chip_30)
        };
        TextView[] tvChipTimes = {
                view.findViewById(R.id.tv_chip_10_time),
                view.findViewById(R.id.tv_chip_20_time),
                view.findViewById(R.id.tv_chip_30_time)
        };
        int[] options = {10, 20, 30};

        TextView tvCurrentTime = view.findViewById(R.id.tv_current_time);
        TextView tvNewTime = view.findViewById(R.id.tv_new_time);
        MaterialButton btnSend = view.findViewById(R.id.btn_send_postpone);

        tvCurrentTime.setText(appointment.getTime());
        tvCurrentTime.setPaintFlags(tvCurrentTime.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);

        for (int i = 0; i < chips.length; i++) {
            tvChipTimes[i].setText(addMinutes(appointment.getTime(), options[i]));

            int minutes = options[i];
            chips[i].setOnClickListener(v -> {
                selectedPostpone = minutes;
                updatePostponeSheet(chips, tvChipMinutes, options, tvNewTime, btnSend);
            });
        }

        updatePostponeSheet(chips, tvChipMinutes, options, tvNewTime, btnSend);

        btnSend.setOnClickListener(v -> {
            dialog.dismiss();
            requestPostpone(selectedPostpone);
        });

        dialog.show();
    }

    private void updatePostponeSheet(View[] chips, TextView[] tvChipMinutes, int[] options,
                                     TextView tvNewTime, MaterialButton btnSend) {
        for (int i = 0; i < chips.length; i++) {
            if (options[i] == selectedPostpone) {
                chips[i].setBackgroundResource(R.drawable.bg_postpone_chip_selected);
                tvChipMinutes[i].setTextColor(ContextCompat.getColor(this, R.color.orange));
            } else {
                chips[i].setBackgroundResource(R.drawable.bg_postpone_chip);
                tvChipMinutes[i].setTextColor(ContextCompat.getColor(this, R.color.text_main));
            }
        }

        tvNewTime.setText(addMinutes(appointment.getTime(), selectedPostpone));
        btnSend.setText(selectedPostpone + "분 미루기 요청 보내기");
    }

    private String addMinutes(String time, int minutes) {
        String[] parts = time.split(":");
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, Integer.parseInt(parts[0]));
        calendar.set(Calendar.MINUTE, Integer.parseInt(parts[1]));
        calendar.add(Calendar.MINUTE, minutes);
        return new SimpleDateFormat("HH:mm", Locale.KOREA).format(calendar.getTime());
    }
    private void showPostponeWaitCard(long millisLeft) {
        View card = findViewById(R.id.card_postpone_wait);
        TextView tvTimer = card.findViewById(R.id.tv_wait_timer);
        TextView tvTitle = card.findViewById(R.id.tv_wait_title);
        TextView tvChange = card.findViewById(R.id.tv_wait_change);
        TextView tvCount = card.findViewById(R.id.tv_wait_count);
        LinearLayout layoutMembers = card.findViewById(R.id.layout_wait_members);

        tvTitle.setText(selectedPostpone + "분 미루기 요청 중");
        tvChange.setText(appointment.getTime() + " → " + addMinutes(appointment.getTime(), selectedPostpone));

        layoutMembers.removeAllViews();
        int total = 0;
        int accepted = 0;

        for (RadarMember member : members) {
            if (!member.isMe()) {
                View item = getLayoutInflater().inflate(R.layout.item_postpone_member, layoutMembers, false);
                TextView tvAvatar = item.findViewById(R.id.tv_avatar);
                TextView tvName = item.findViewById(R.id.tv_name);
                TextView tvState = item.findViewById(R.id.tv_state);

                int color = ContextCompat.getColor(this, member.getColorResId());
                tvAvatar.setBackgroundTintList(ColorStateList.valueOf(color));
                tvAvatar.setText(member.getName().substring(0, 1));
                tvName.setText(member.getName());

                if (member.isPostponeAccepted()) {
                    tvState.setText("수락");
                    tvState.setBackgroundResource(R.drawable.bg_chip_late);
                    tvState.setTextColor(ContextCompat.getColor(this, R.color.white));
                    accepted++;
                } else {
                    tvState.setText("대기");
                    tvState.setBackgroundResource(R.drawable.bg_chip_ontime);
                    tvState.setTextColor(ContextCompat.getColor(this, R.color.chip_wait_text));
                }

                layoutMembers.addView(item);
                total++;
            }
        }
        tvCount.setText("수락 " + accepted + " / " + total);

        card.setVisibility(View.VISIBLE);
        setMainButtonWaiting(true);

        if (postponeTimer != null) {
            postponeTimer.cancel();
        }
        postponeTimer = new CountDownTimer(millisLeft, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = millisUntilFinished / 1000;
                tvTimer.setText(String.format(Locale.KOREA, "%d:%02d", seconds / 60, seconds % 60));
            }

            @Override
            public void onFinish() {
                loadDetail();
            }
        };
        postponeTimer.start();
    }
    private void hidePostponeWaitCard() {
        if (postponeTimer != null) {
            postponeTimer.cancel();
        }
        if (findViewById(R.id.card_postpone_wait).getVisibility() == View.VISIBLE) {
            findViewById(R.id.card_postpone_wait).setVisibility(View.GONE);
            setMainButtonWaiting(false);
        }
    }

    private void approvePostpone(int minutes) {
        String newTime = appointment.getTime();
        String oldTime = addMinutes(newTime, -minutes);

        View card = findViewById(R.id.card_postpone_approved);
        TextView tvTitle = card.findViewById(R.id.tv_approved_title);
        TextView tvDesc = card.findViewById(R.id.tv_approved_desc);
        TextView tvChange = card.findViewById(R.id.tv_approved_change);
        TextView tvLate = card.findViewById(R.id.tv_approved_late);
        TextView tvEnd = card.findViewById(R.id.tv_approved_end);

        tvTitle.setText("약속이 " + newTime + "으로 미뤄졌어요");
        tvDesc.setText((members.size() - 1) + "명이 모두 수락했어요");
        tvChange.setText(oldTime + " → " + newTime);
        tvLate.setText(newTime + " 이후 도착");
        tvEnd.setText(addMinutes(newTime, 30));

        card.findViewById(R.id.btn_approved_ok).setOnClickListener(v -> card.setVisibility(View.GONE));

        card.setVisibility(View.VISIBLE);
    }

    private void rejectPostpone(String rejecterName) {

        View card = findViewById(R.id.card_postpone_rejected);
        TextView tvDesc = card.findViewById(R.id.tv_rejected_desc);
        TextView tvLeft = card.findViewById(R.id.tv_rejected_left);

        tvDesc.setText(rejecterName + "님이 거절했어요 · 약속은 " + appointment.getTime() + " 그대로예요");
        tvLeft.setText("이 약속에서 남은 요청 " + postponeLeft + "회");

        card.findViewById(R.id.btn_rejected_ok).setOnClickListener(v -> card.setVisibility(View.GONE));

        card.setVisibility(View.VISIBLE);
    }

    private void timeoutPostpone() {
        int total = 0;
        int accepted = 0;
        String noReplyNames = "";

        for (RadarMember member : members) {
            if (!member.isMe()) {
                total++;
                if (member.isPostponeAccepted()) {
                    accepted++;
                } else {
                    if (!noReplyNames.isEmpty()) {
                        noReplyNames += ", ";
                    }
                    noReplyNames += member.getName();
                }
            }
        }

        View card = findViewById(R.id.card_postpone_timeout);
        TextView tvDesc = card.findViewById(R.id.tv_timeout_desc);
        TextView tvLeft = card.findViewById(R.id.tv_timeout_left);
        View btnRetry = card.findViewById(R.id.btn_timeout_retry);

        tvDesc.setText("수락 " + accepted + " / " + total + " · " + noReplyNames + "님이 응답하지 않아 자동으로 거절됐어요");
        tvLeft.setText("이 약속에서 남은 요청 " + postponeLeft + "회");

        if (postponeLeft == 0) {
            btnRetry.setVisibility(View.GONE);
        } else {
            btnRetry.setVisibility(View.VISIBLE);
        }

        card.findViewById(R.id.btn_timeout_ok).setOnClickListener(v -> card.setVisibility(View.GONE));
        btnRetry.setOnClickListener(v -> {
            card.setVisibility(View.GONE);
            showPostponeSheet();
        });

        card.setVisibility(View.VISIBLE);
    }

    private void showIncomingPostponeCard(String requester, int minutes, long millisLeft) {

        int total = 0;
        int accepted = 0;
        for (RadarMember member : members) {
            if (!member.getName().equals(requester)) {
                total++;
                if (member.isPostponeAccepted()) {
                    accepted++;
                }
            }
        }

        View card = findViewById(R.id.card_postpone_incoming);
        TextView tvTimer = card.findViewById(R.id.tv_incoming_timer);
        TextView tvTitle = card.findViewById(R.id.tv_incoming_title);
        TextView tvOldTime = card.findViewById(R.id.tv_incoming_old_time);
        TextView tvNewTime = card.findViewById(R.id.tv_incoming_new_time);
        TextView tvCount = card.findViewById(R.id.tv_incoming_count);

        tvTitle.setText(requester + "가 " + minutes + "분\n미루자고 해요");
        tvOldTime.setText(appointment.getTime() + " → ");
        tvNewTime.setText(addMinutes(appointment.getTime(), minutes));
        tvCount.setText("수락 " + accepted + " / " + total + " · 이미 도착한 사람도 투표해요");

        card.findViewById(R.id.btn_incoming_accept).setOnClickListener(v -> votePostpone(true));
        card.findViewById(R.id.btn_incoming_reject).setOnClickListener(v -> votePostpone(false));

        card.setVisibility(View.VISIBLE);

        if (incomingTimer != null) {
            incomingTimer.cancel();
        }
        incomingTimer = new CountDownTimer(millisLeft, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = millisUntilFinished / 1000;
                tvTimer.setText(String.format(Locale.KOREA, "%d:%02d", seconds / 60, seconds % 60));
            }

            @Override
            public void onFinish() {
                loadDetail();
            }
        };
        incomingTimer.start();
    }

    private JSONObject appointmentBody() {
        JSONObject body = new JSONObject();
        try {
            body.put("appointmentId", appointmentId);
        } catch (Exception e) {
        }
        return body;
    }

    private void poke(RadarMember member, TextView tvCount) {
        JSONObject body = appointmentBody();
        try {
            body.put("friendCode", member.getFriendCode());
        } catch (Exception e) {
        }
        ApiClient.post(ApiClient.NOTIFICATION + "/poke", body, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject result) {
                if (isFinishing()) return;
                member.addPoke();
                tvCount.setText("x" + member.getPokeCount());
                if (result.optInt("sent") == 0) {
                    Toast.makeText(RadarActivity.this, member.getName() + "님이 알림을 받을 수 없어요", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(RadarActivity.this, member.getName() + "님을 콕 찔렀어요!", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String error) {
                if (isFinishing()) return;
                Toast.makeText(RadarActivity.this, "콕 찌르기 실패 (" + error + ")", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void requestPostpone(int minutes) {
        JSONObject body = appointmentBody();
        try {
            body.put("minutes", minutes);
        } catch (Exception e) {
        }
        ApiClient.post(ApiClient.POSTPONE + "/request", body, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject result) {
                if (isFinishing()) return;
                postponeState = "PENDING";
                loadDetail();
            }

            @Override
            public void onError(String error) {
                if (isFinishing()) return;
                if (error.equals("already_postponed")) {
                    Toast.makeText(RadarActivity.this, "이 약속에서는 더 미룰 수 없어요", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(RadarActivity.this, "미루기 요청 실패 (" + error + ")", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void votePostpone(boolean agree) {
        hideIncomingPostponeCard();
        JSONObject body = appointmentBody();
        try {
            body.put("agree", agree);
        } catch (Exception e) {
        }
        ApiClient.post(ApiClient.POSTPONE + "/vote", body, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject result) {
                if (isFinishing()) return;
                Toast.makeText(RadarActivity.this,
                        agree ? "미루기 요청을 수락했어요" : "미루기 요청을 거절했어요", Toast.LENGTH_SHORT).show();
                loadDetail();
            }

            @Override
            public void onError(String error) {
                if (isFinishing()) return;
                Toast.makeText(RadarActivity.this, "투표 실패 (" + error + ")", Toast.LENGTH_SHORT).show();
                loadDetail();
            }
        });
    }

    private void hideIncomingPostponeCard() {
        if (incomingTimer != null) {
            incomingTimer.cancel();
        }
        findViewById(R.id.card_postpone_incoming).setVisibility(View.GONE);
    }

    private void scheduleFinish(Date endTime) {
        if (endTime == null) return;
        btnMain.removeCallbacks(finishRunnable);
        long delay = Math.max(endTime.getTime() - System.currentTimeMillis(), 0);
        btnMain.postDelayed(finishRunnable, delay + 1000);
    }

    private final Runnable finishRunnable = () -> {
        JSONObject body = new JSONObject();
        try {
            body.put("appointmentId", appointmentId);
        } catch (Exception e) {
        }
        ApiClient.post(ApiClient.ARRIVAL + "/finish", body, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject result) {
                if (isFinishing()) return;
                loadDetail();
            }

            @Override
            public void onError(String error) {
            }
        });
    };

    private void showArrivalSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.sheet_arrival, null);
        dialog.setContentView(view);

        List<RadarMember> arrived = new ArrayList<>();
        List<RadarMember> notArrived = new ArrayList<>();
        for (RadarMember member : members) {
            if (member.getArrivalTime().isEmpty()) {
                notArrived.add(member);
            } else {
                arrived.add(member);
            }
        }
        arrived.sort((a, b) -> a.getArrivalTime().compareTo(b.getArrivalTime()));

        TextView tvCount = view.findViewById(R.id.tv_arrival_count);
        TextView tvTotal = view.findViewById(R.id.tv_arrival_total);
        tvCount.setText(arrived.size() + "명");
        tvTotal.setText(" / " + members.size() + "명 도착");

        LinearLayout layoutProgress = view.findViewById(R.id.layout_arrival_progress);
        for (int i = 1; i <= members.size(); i++) {
            View bar = getLayoutInflater().inflate(R.layout.item_radar_progress, layoutProgress, false);
            bar.setBackgroundTintList(ColorStateList.valueOf(getRankColor(i, arrived.size())));
            layoutProgress.addView(bar);
        }

        LinearLayout layoutRows = view.findViewById(R.id.layout_arrival_rows);
        int rank = 1;
        for (RadarMember member : arrived) {
            layoutRows.addView(createArrivalRow(layoutRows, member, rank, arrived.size()));
            rank++;
        }
        for (RadarMember member : notArrived) {
            layoutRows.addView(createArrivalRow(layoutRows, member, rank, arrived.size()));
            rank++;
        }

        dialog.show();
    }

    private View createArrivalRow(LinearLayout parent, RadarMember member, int rank, int arrivedCount) {
        View row = getLayoutInflater().inflate(R.layout.item_radar_arrival, parent, false);
        TextView tvRank = row.findViewById(R.id.tv_rank);
        TextView tvAvatar = row.findViewById(R.id.tv_arrival_avatar);
        View layoutInfo = row.findViewById(R.id.layout_arrival_info);
        TextView tvName = row.findViewById(R.id.tv_arrival_name);
        TextView tvTime = row.findViewById(R.id.tv_arrival_time);
        TextView tvDiff = row.findViewById(R.id.tv_arrival_diff);
        View layoutRemain = row.findViewById(R.id.layout_arrival_remain);
        TextView tvRemain = row.findViewById(R.id.tv_arrival_remain);

        tvRank.setText(String.valueOf(rank));
        tvAvatar.setText(member.getName());
        tvAvatar.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, member.getColorResId())));
        if (member.getColorResId() == R.color.member_1 || member.getColorResId() == R.color.member_2) {
            tvAvatar.setTextColor(ContextCompat.getColor(this, R.color.avatar_text_dark));
        } else {
            tvAvatar.setTextColor(ContextCompat.getColor(this, R.color.white));
        }

        if (rank <= arrivedCount) {
            tvRank.setBackgroundResource(R.drawable.bg_avatar);
            tvRank.setBackgroundTintList(ColorStateList.valueOf(getRankColor(rank, arrivedCount)));
            tvRank.setTextColor(ContextCompat.getColor(this, R.color.white));

            tvName.setText(member.getName());
            tvTime.setText(member.getArrivalTime() + " 도착");

            int diff = toMinutes(appointment.getTime()) - toMinutes(member.getArrivalTime());
            if (diff >= 0) {
                tvDiff.setText(diff + "분 일찍");
                tvDiff.setTextColor(ContextCompat.getColor(this, R.color.orange));
            } else {
                tvDiff.setText((-diff) + "분 늦게");
                tvDiff.setTextColor(ContextCompat.getColor(this, R.color.member_4));
            }
            layoutRemain.setVisibility(View.GONE);
        } else {
            tvRank.setBackgroundResource(R.drawable.bg_rank_waiting);
            tvRank.setTextColor(ContextCompat.getColor(this, R.color.text_sub));
            tvAvatar.setAlpha(0.6f);
            layoutInfo.setVisibility(View.INVISIBLE);
            tvDiff.setVisibility(View.GONE);
            tvRemain.setText(getMinutesLeft() + "분");
        }

        return row;
    }

    private int getRankColor(int rank, int arrivedCount) {
        if (rank > arrivedCount) {
            return ContextCompat.getColor(this, R.color.progress_empty);
        } else if (rank == arrivedCount) {
            return ContextCompat.getColor(this, R.color.orange_bright);
        } else {
            return ContextCompat.getColor(this, R.color.orange);
        }
    }

    private int toMinutes(String time) {
        String[] parts = time.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    private void openEndScreen() {
        if (isFinishing()) return;
        stopService(new Intent(this, LocationService.class));

        Intent intent = new Intent(this, RadarEndActivity.class);
        intent.putExtra("title", appointment.getTitle());
        intent.putExtra("time", appointment.getTime());
        intent.putExtra("penalty", penalty);
        intent.putExtra("members", new ArrayList<>(members));
        startActivity(intent);
        finish();
    }
    private void setMainButtonWaiting(boolean waiting) {
        int bgColor;
        int textColor;

        if (waiting) {
            btnMain.setText("요청 진행 중이에요");
            bgColor = ContextCompat.getColor(this, R.color.button_waiting);
            textColor = ContextCompat.getColor(this, R.color.text_sub);
        } else {
            btnMain.setText("제발 시간 미뤄주세요");
            bgColor = ContextCompat.getColor(this, R.color.orange);
            textColor = ContextCompat.getColor(this, R.color.white);
        }

        btnMain.setEnabled(!waiting);
        btnMain.setBackgroundTintList(ColorStateList.valueOf(bgColor));
        btnMain.setTextColor(textColor);
        btnMain.setIconTint(ColorStateList.valueOf(textColor));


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

        destinationMarker = new Marker();
        destinationMarker.setIcon(MarkerIcons.BLACK);
        destinationMarker.setIconTintColor(ContextCompat.getColor(this, R.color.orange));

        updateMap();
    }

    private void updateMap() {
        if (naverMap == null || destination == null) return;
        boolean first = destinationMarker.getMap() == null;
        destinationMarker.setPosition(destination);
        destinationMarker.setMap(naverMap);

        for (Marker marker : memberMarkers) {
            marker.setMap(null);
        }
        memberMarkers.clear();
        addMemberMarkers();
        if (first) {
            fitCameraToAll(naverMap);
        }
    }

    private void addMemberMarkers() {
        for (RadarMember member : members) {
            if (!member.hasLocation()) continue;
            Marker marker = new Marker();
            marker.setPosition(new LatLng(member.getLatitude(), member.getLongitude()));

            int color = ContextCompat.getColor(this, member.getColorResId());
            marker.setIcon(createCircleIcon(color));
            marker.setAnchor(new PointF(0.5f, 0.5f));
            if (!member.isMe()) {
                marker.setOnClickListener(overlay -> {
                    showPokeSheet(member);
                    return true;
                });
            }
            if (isDeparted) {
                marker.setMap(naverMap);
            }
            memberMarkers.add(marker);
        }
    }
    private void fitCameraToAll(NaverMap naverMap) {
        boolean anyLocation = false;
        for (RadarMember member : members) {
            if (member.hasLocation()) anyLocation = true;
        }
        if (!anyLocation) {
            naverMap.moveCamera(CameraUpdate.scrollAndZoomTo(destination, 15));
            return;
        }

        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        builder.include(destination);
        for (RadarMember member : members) {
            if (!member.hasLocation()) continue;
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
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (postponeTimer != null) {
            postponeTimer.cancel();
        }
        if (incomingTimer != null) {
            incomingTimer.cancel();
        }
        if (appointmentListener != null) {
            appointmentListener.remove();
        }
        if (participantsListener != null) {
            participantsListener.remove();
        }
        if (locationsListener != null) {
            locationsRef.removeEventListener(locationsListener);
        }
        if (btnMain != null) {
            btnMain.removeCallbacks(finishRunnable);
        }
    }
}