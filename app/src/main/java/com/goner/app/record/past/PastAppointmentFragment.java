package com.goner.app.record.past;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.goner.app.R;
import com.goner.app.ApiClient;
import com.goner.app.data.repo.RadarRepo;
import com.goner.app.common.TimeUtil;
import com.goner.app.record.model.Appointment;
import com.goner.app.record.detail.RecordDetailActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class PastAppointmentFragment extends Fragment {

    private PastAppointmentAdapter adapter;
    private SwipeRefreshLayout swipe;

    public PastAppointmentFragment() {
        super(R.layout.fragment_past_appointment);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rvPast = view.findViewById(R.id.rv_past);
        rvPast.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new PastAppointmentAdapter();
        rvPast.setAdapter(adapter);

        swipe = view.findViewById(R.id.swipe_past);
        swipe.setOnRefreshListener(this::loadRecords);

        adapter.setOnItemClickListener(appointment -> {
            Intent intent = new Intent(requireContext(), RecordDetailActivity.class);
            intent.putExtra(RecordDetailActivity.EXTRA_APPOINTMENT_ID, appointment.getId());
            startActivity(intent);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadRecords();
    }

    public void loadRecords() {
        RadarRepo.get(ApiClient.RECORD_URL + "/list").addOnSuccessListener(result -> {
            if (!isAdded()) return;
            swipe.setRefreshing(false);
            List<Appointment> list = new ArrayList<>();
            JSONArray records = result.optJSONArray("records");
            if (records != null) {
                for (int i = 0; i < records.length(); i++) {
                    JSONObject r = records.optJSONObject(i);
                    String time = r.optString("appointmentTime");
                    Appointment a = new Appointment(r.optString("appointmentId"), r.optString("title"),
                            TimeUtil.month(time), TimeUtil.date(time), TimeUtil.time(time),
                            r.optString("placeName"), new ArrayList<>());
                    a.setMyRecord(r.optInt("memberCount"), r.optInt("lateMinutes"),
                            "ABSENT".equals(r.optString("status")));
                    list.add(a);
                }
            }
            adapter.setAppointments(list);
        }).addOnFailureListener(e -> {
            String error = RadarRepo.errorCode(e);
            if (!isAdded()) return;
            swipe.setRefreshing(false);
            Toast.makeText(getContext(), "기록을 불러오지 못했어요 (" + error + ")", Toast.LENGTH_SHORT).show();
        });
    }
}
