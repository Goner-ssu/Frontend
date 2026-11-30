package com.radar.app.ui.record.ranking;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.radar.app.R;
import com.radar.app.data.DummyData;
import com.radar.app.data.model.Ranking;

import java.util.Collections;
import java.util.List;

public class RankingFragment extends Fragment {

    private boolean sortByMinutes = true;

    private TextView btnMinutes, btnCount, tvDescription;
    private TextView[] podiumNames = new TextView[3];
    private TextView[] podiumValues = new TextView[3];
    private RankingAdapter adapter;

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

        updateScreen();
    }

    private void updateScreen() {
        if (sortByMinutes) {
            selectToggle(btnMinutes, btnCount);
            tvDescription.setText("지각한 시간을 모두 더한 순위예요 · 전체 기간");
        } else {
            selectToggle(btnCount, btnMinutes);
            tvDescription.setText("지각한 횟수가 많은 순위예요 · 전체 기간");
        }

        List<Ranking> list = DummyData.getRankingList();
        if (sortByMinutes) {
            Collections.sort(list, (a, b) -> b.getTotalLateMinutes() - a.getTotalLateMinutes());
        } else {
            Collections.sort(list, (a, b) -> b.getLateCount() - a.getLateCount());
        }

        for (int i = 0; i < 3; i++) {
            Ranking r = list.get(i);
            podiumNames[i].setText(r.getName());
            podiumValues[i].setText(getValueText(r));
        }

        adapter.setItems(list.subList(3, list.size()), sortByMinutes);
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
