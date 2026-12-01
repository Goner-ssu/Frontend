package com.radar.app.ui.record.detail;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.radar.app.R;
import com.radar.app.data.api.ApiClient;
import com.radar.app.data.api.TimeUtil;
import com.radar.app.data.model.Appointment;
import com.radar.app.data.model.Participant;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class RecordDetailActivity extends AppCompatActivity {

    public static final String EXTRA_APPOINTMENT_ID = "appointment_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_record_detail);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        String id = getIntent().getStringExtra(EXTRA_APPOINTMENT_ID);
        if (id == null) {
            finish();
            return;
        }
        loadDetail(id);
    }

    private void loadDetail(String id) {
        ApiClient.get(ApiClient.APPOINTMENT + "/detail?id=" + id, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject result) {
                if (isFinishing()) return;
                showAppointment(toAppointment(result));
            }

            @Override
            public void onError(String error) {
                if (isFinishing()) return;
                Toast.makeText(RecordDetailActivity.this,
                        "약속을 불러오지 못했어요 (" + error + ")", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private Appointment toAppointment(JSONObject json) {
        String time = json.optString("appointmentTime");
        Date appointmentDate = TimeUtil.parse(time);

        List<JSONObject> arrivedJson = new ArrayList<>();
        List<Participant> absent = new ArrayList<>();
        JSONArray array = json.optJSONArray("participants");
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                JSONObject p = array.optJSONObject(i);
                String status = p.optString("status");
                if ("ARRIVED".equals(status)) {
                    arrivedJson.add(p);
                } else if ("ABSENT".equals(status)) {
                    absent.add(new Participant(p.optString("nickname"), "",
                            p.optInt("lateMinutes"), p.optBoolean("isMe"), true));
                }
            }
        }
        // 도착 순위(rank) 순서로 정렬
        Collections.sort(arrivedJson, (a, b) -> a.optInt("rank") - b.optInt("rank"));

        List<Participant> participants = new ArrayList<>();
        for (JSONObject p : arrivedJson) {
            String arrivedAt = p.optString("arrivedAt");
            int lateMinutes = p.optInt("lateMinutes");
            // 서버는 일찍 온 경우 0을 주므로 몇 분 일찍 왔는지는 직접 계산
            Date arrivedDate = TimeUtil.parse(arrivedAt);
            if (lateMinutes == 0 && arrivedDate != null && appointmentDate != null) {
                lateMinutes = -(int) ((appointmentDate.getTime() - arrivedDate.getTime()) / 60000);
            }
            participants.add(new Participant(p.optString("nickname"), TimeUtil.time(arrivedAt),
                    lateMinutes, p.optBoolean("isMe"), false));
        }
        // 도착 못 한 사람은 맨 뒤에
        participants.addAll(absent);

        return new Appointment(json.optString("id"), json.optString("title"),
                TimeUtil.month(time), TimeUtil.date(time), TimeUtil.time(time),
                json.optString("placeName"), participants);
    }

    private void showAppointment(Appointment appointment) {

        TextView tvTitle = findViewById(R.id.tv_title);
        TextView tvDatePlace = findViewById(R.id.tv_date_place);
        TextView tvStatTotal = findViewById(R.id.tv_stat_total);
        TextView tvStatOntime = findViewById(R.id.tv_stat_ontime);
        TextView tvStatLate = findViewById(R.id.tv_stat_late);

        tvTitle.setText(appointment.getTitle());
        tvDatePlace.setText(appointment.getDateTimePlace());
        tvStatTotal.setText(String.valueOf(appointment.getParticipants().size()));
        tvStatOntime.setText(String.valueOf(appointment.getOnTimeCount()));
        tvStatLate.setText(String.valueOf(appointment.getLateCount()));

        LinearLayout layoutParticipants = findViewById(R.id.layout_participants);
        int size = dpToPx(40);
        int gap = dpToPx(10);
        for (Participant p : appointment.getParticipants()) {
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMarginEnd(gap);
            dot.setLayoutParams(params);
            dot.setBackgroundResource(R.drawable.bg_avatar);
            layoutParticipants.addView(dot);
        }

        RecyclerView rvArrival = findViewById(R.id.rv_arrival);
        rvArrival.setLayoutManager(new LinearLayoutManager(this));
        rvArrival.setNestedScrollingEnabled(false);
        rvArrival.setAdapter(new ArrivalAdapter(appointment.getParticipants()));
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }
}
