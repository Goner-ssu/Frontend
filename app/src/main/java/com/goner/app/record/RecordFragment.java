package com.goner.app.record;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.goner.app.R;
import com.goner.app.record.past.PastAppointmentFragment;
import com.goner.app.record.ranking.RankingFragment;

public class RecordFragment extends Fragment {

    public RecordFragment() {
        super(R.layout.fragment_record);
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TabLayout tabLayout = view.findViewById(R.id.tab_layout);
        ViewPager2 viewPager = view.findViewById(R.id.view_pager);
        viewPager.setAdapter(new RecordPagerAdapter(this));

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (position == 0) {
                tab.setText("랭킹");
            } else {
                tab.setText("이전 약속");
            }
        }).attach();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (hidden) return;
        for (Fragment f : getChildFragmentManager().getFragments()) {
            if (!f.isAdded() || f.getView() == null) continue;
            if (f instanceof RankingFragment) ((RankingFragment) f).loadRanking();
            if (f instanceof PastAppointmentFragment) ((PastAppointmentFragment) f).loadRecords();
        }
    }
}