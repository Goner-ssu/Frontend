package com.radar.app.ui.record.past;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.radar.app.R;
import com.radar.app.data.api.ApiClient;
import com.radar.app.data.api.TimeUtil;
import com.radar.app.data.model.Appointment;
import com.radar.app.ui.record.detail.RecordDetailActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class PastAppointmentFragment extends Fragment {

    public PastAppointmentFragment() {
        super(R.layout.fragment_past_appointment);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rvPast = view.findViewById(R.id.rv_past);
        rvPast.setLayoutManager(new LinearLayoutManager(getContext()));

        PastAppointmentAdapter adapter = new PastAppointmentAdapter();
        rvPast.setAdapter(adapter);

        loadRecords(adapter);

        adapter.setOnItemClickListener(appointment -> {
            Intent intent = new Intent(requireContext(), RecordDetailActivity.class);
            intent.putExtra(RecordDetailActivity.EXTRA_APPOINTMENT_ID, appointment.getId());
            startActivity(intent);
        });
    }

    private void loadRecords(PastAppointmentAdapter adapter) {
        ApiClient.get(ApiClient.RECORD + "/list", new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject result) {
                if (!isAdded()) return;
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
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                Toast.makeText(getContext(), "기록을 불러오지 못했어요 (" + error + ")", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
