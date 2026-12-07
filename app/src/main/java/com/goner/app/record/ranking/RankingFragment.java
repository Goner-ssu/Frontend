package com.goner.app.record.ranking;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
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
import com.goner.app.record.model.Ranking;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RankingFragment extends Fragment {

    private boolean sortByMinutes = true;

    private TextView btnMinutes, btnCount, tvDescription;
    private TextView[] podiumNames = new TextView[3];
    private TextView[] podiumValues = new TextView[3];
    private RankingAdapter adapter;
    private SwipeRefreshLayout swipe;
    private List<Ranking> rankingList = new ArrayList<>();

    public RankingFragment() {
        super(R.layout.fragment_ranking);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        btnMinutes = view.findViewById(R.id.btn_minutes);
        btnCount = view.findViewById(R.id.btn_count);
        tvDescription = view.findViewById(R.id.tv_description);

        podiumNames[0] = view.findViewById(R.id.tv_podium_name_1);
        podiumNames[1] = view.findViewById(R.id.tv_podium_name_2);
        podiumNames[2] = view.findViewById(R.id.tv_podium_name_3);
        podiumValues[0] = view.findViewById(R.id.tv_podium_value_1);
        podiumValues[1] = view.findViewById(R.id.tv_podium_value_2);
        podiumValues[2] = view.findViewById(R.id.tv_podium_value_3);

        RecyclerView rvRanking = view.findViewById(R.id.rv_ranking);
        rvRanking.setLayoutManager(new LinearLayoutManager(getContext()));
        rvRanking.setNestedScrollingEnabled(false);
        adapter = new RankingAdapter();
        rvRanking.setAdapter(adapter);

        btnMinutes.setOnClickListener(v -> {
            sortByMinutes = true;
            updateScreen();
        });
        btnCount.setOnClickListener(v -> {
            sortByMinutes = false;
            updateScreen();
        });

        swipe = view.findViewById(R.id.swipe_ranking);
        swipe.setOnRefreshListener(this::loadRanking);

        updateScreen();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadRanking();
    }

    public void loadRanking() {
        RadarRepo.get(ApiClient.RECORD_URL + "/ranking").addOnSuccessListener(result -> {
            if (!isAdded()) return;
            swipe.setRefreshing(false);
            rankingList = new ArrayList<>();
            JSONArray array = result.optJSONArray("ranking");
            if (array != null) {
                for (int i = 0; i < array.length(); i++) {
                    JSONObject r = array.optJSONObject(i);
                    rankingList.add(new Ranking(r.optString("nickname"), r.optInt("totalLateMinutes"),
                            r.optInt("lateCount"), r.optBoolean("isMe")));
                }
            }
            updateScreen();
        }).addOnFailureListener(e -> {
            String error = RadarRepo.errorCode(e);
            if (!isAdded()) return;
            swipe.setRefreshing(false);
            Toast.makeText(getContext(), "랭킹을 불러오지 못했어요 (" + error + ")", Toast.LENGTH_SHORT).show();
        });
    }

    private void updateScreen() {
        if (sortByMinutes) {
            selectToggle(btnMinutes, btnCount);
            tvDescription.setText("지각한 시간을 모두 더한 순위예요 · 전체 기간");
        } else {
            selectToggle(btnCount, btnMinutes);
            tvDescription.setText("지각한 횟수가 많은 순위예요 · 전체 기간");
        }

        List<Ranking> list = new ArrayList<>(rankingList);
        if (sortByMinutes) {
            Collections.sort(list, (a, b) -> b.getTotalLateMinutes() - a.getTotalLateMinutes());
        } else {
            Collections.sort(list, (a, b) -> b.getLateCount() - a.getLateCount());
        }

        for (int i = 0; i < 3; i++) {
            if (i < list.size()) {
                Ranking r = list.get(i);
                podiumNames[i].setText(r.getName());
                podiumValues[i].setText(getValueText(r));
            } else {
                podiumNames[i].setText("-");
                podiumValues[i].setText("");
            }
        }

        if (list.size() > 3) {
            adapter.setItems(list.subList(3, list.size()), sortByMinutes);
        } else {
            adapter.setItems(new ArrayList<>(), sortByMinutes);
        }
    }

    private String getValueText(Ranking r) {
        if (sortByMinutes) {
            return r.getTotalLateMinutes() + "분";
        } else {
            return r.getLateCount() + "회";
        }
    }

    private void selectToggle(TextView selected, TextView unselected) {
        selected.setBackgroundResource(R.drawable.bg_toggle_selected);
        selected.setTextColor(0xFF222222);
        selected.setTypeface(null, Typeface.BOLD);

        unselected.setBackground(null);
        unselected.setTextColor(0xFF999999);
        unselected.setTypeface(null, Typeface.NORMAL);
    }
}
