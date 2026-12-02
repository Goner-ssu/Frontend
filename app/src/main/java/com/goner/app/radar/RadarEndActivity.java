package com.goner.app.radar;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.goner.app.main.BottomNavView;
import com.goner.app.main.MainActivity;
import com.goner.app.R;
import com.goner.app.radar.RadarMember;

import java.util.ArrayList;
import java.util.List;

public class RadarEndActivity extends AppCompatActivity {

    private String appointmentTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_radar_end);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        String title = getIntent().getStringExtra("title");
        appointmentTime = getIntent().getStringExtra("time");
        List<RadarMember> members = (ArrayList<RadarMember>) getIntent().getSerializableExtra("members");
        members.sort((a, b) -> {
            if (a.isAbsent() != b.isAbsent()) {
                return a.isAbsent() ? 1 : -1;
            }
            return a.getArrivalTime().compareTo(b.getArrivalTime());
        });

        List<RadarMember> lateMembers = new ArrayList<>();
        boolean allArrived = true;
        for (RadarMember member : members) {
            if (member.isAbsent() || getLateMinutes(member) > 0) {
                lateMembers.add(member);
            }
            if (member.isAbsent()) {
                allArrived = false;
            }
        }

        TextView tvDesc = findViewById(R.id.tv_end_desc);
        if (allArrived && !members.isEmpty()) {
            String endTime = members.get(members.size() - 1).getArrivalTime();
            tvDesc.setText(title + " · 전원 도착으로 " + endTime + "에 종료됐어요");
        } else {
            tvDesc.setText(title + " · 약속 시간이 지나 종료됐어요");
        }

        showResult(lateMembers);
        showRows(members, lateMembers.size());

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_end_ok).setOnClickListener(v -> finish());
        findViewById(R.id.btn_end_record).setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra(MainActivity.EXTRA_TAB, BottomNavView.TAB_RECORD);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });
    }

    private void showResult(List<RadarMember> lateMembers) {
        View cardPenalty = findViewById(R.id.card_penalty);
        View layoutNoPenalty = findViewById(R.id.layout_no_penalty);
        TextView tvAvatar = findViewById(R.id.tv_penalty_avatar);
        FrameLayout layoutAvatars = findViewById(R.id.layout_penalty_avatars);
        TextView tvTitle = findViewById(R.id.tv_penalty_title);
        TextView tvSub = findViewById(R.id.tv_penalty_sub);
        String penalty = getIntent().getStringExtra("penalty");
        String action = (penalty == null || penalty.isEmpty()) ? "지각했어요!" : penalty + " 사요!";

        if (lateMembers.isEmpty()) {
            cardPenalty.setVisibility(View.GONE);
            layoutNoPenalty.setVisibility(View.VISIBLE);
        } else if (lateMembers.size() == 1) {
            RadarMember member = lateMembers.get(0);
            tvAvatar.setText(member.getName().substring(0, 1));
            tvAvatar.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, member.getColorResId())));

            if (member.isMe()) {
                tvTitle.setText("내가 " + action);
            } else {
                tvTitle.setText(member.getName() + "님이 " + action);
            }
            if (member.isAbsent()) {
                tvSub.setText("도착하지 못했어요");
            } else {
                tvSub.setText(member.getArrivalTime() + " 도착");
            }
        } else {
            tvAvatar.setVisibility(View.GONE);
            layoutAvatars.setVisibility(View.VISIBLE);

            float density = getResources().getDisplayMetrics().density;
            String names = "";

            for (int i = 0; i < lateMembers.size(); i++) {
                RadarMember member = lateMembers.get(i);
                View item = getLayoutInflater().inflate(R.layout.item_penalty_avatar, layoutAvatars, false);
                TextView tvItem = item.findViewById(R.id.tv_penalty_item);
                tvItem.setText(member.getName().substring(0, 1));
                tvItem.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, member.getColorResId())));

                FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) item.getLayoutParams();
                params.setMarginStart((int) (46 * density * i));
                layoutAvatars.addView(item);

                if (i > 0) {
                    names += " · ";
                }
                names += member.getName();
            }

            tvTitle.setText(lateMembers.size() + "명이 " + action);
            tvSub.setText(names);
        }
    }

    private void showRows(List<RadarMember> members, int lateCount) {
        TextView tvRowsTitle = findViewById(R.id.tv_rows_title);
        TextView tvLateSummary = findViewById(R.id.tv_late_summary);
        LinearLayout layoutRows = findViewById(R.id.layout_end_rows);
        boolean manyLate = lateCount >= 2;

        if (manyLate) {
            tvRowsTitle.setText("도착 결과");
            tvLateSummary.setText(members.size() + "명 중 " + lateCount + "명 지각");
            tvLateSummary.setVisibility(View.VISIBLE);
        }

        int rank = 1;
        boolean labelAdded = false;

        for (RadarMember member : members) {
            int lateMinutes = getLateMinutes(member);
            boolean late = member.isAbsent() || lateMinutes > 0;

            if (manyLate && late && !labelAdded) {
                TextView tvLabel = (TextView) getLayoutInflater().inflate(R.layout.item_end_late_label, layoutRows, false);
                tvLabel.setText("지각 " + lateCount + "명");
                layoutRows.addView(tvLabel);
                labelAdded = true;
            }

            View row = getLayoutInflater().inflate(R.layout.item_end_rank, layoutRows, false);
            TextView tvRank = row.findViewById(R.id.tv_end_rank);
            TextView tvAvatar = row.findViewById(R.id.tv_end_avatar);
            TextView tvName = row.findViewById(R.id.tv_end_name);
            TextView tvInfo = row.findViewById(R.id.tv_end_info);
            TextView tvChip = row.findViewById(R.id.tv_end_chip);

            tvRank.setText(member.isAbsent() ? "-" : String.valueOf(rank));
            tvAvatar.setText(member.getName().substring(0, 1));
            tvAvatar.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, member.getColorResId())));
            tvName.setText(member.getName());

            if (late) {
                if (member.isAbsent()) {
                    tvInfo.setText("도착하지 못했어요");
                } else {
                    tvInfo.setText(member.getArrivalTime() + " · " + lateMinutes + "분 지각");
                }
                String penalty = getIntent().getStringExtra("penalty");
                tvChip.setText(penalty == null || penalty.isEmpty() ? "지각" : "벌칙");
                tvChip.setBackgroundResource(R.drawable.bg_chip_penalty);
                tvChip.setTextColor(ContextCompat.getColor(this, R.color.white));
                if (manyLate) {
                    row.setBackgroundResource(R.drawable.bg_end_row_late);
                }
            } else {
                tvInfo.setText(member.getArrivalTime() + " · " + (-lateMinutes) + "분 일찍");
                tvChip.setText("정시 도착");
                tvChip.setBackgroundResource(R.drawable.bg_chip_request);
                tvChip.setTextColor(ContextCompat.getColor(this, R.color.text_main));
            }

            if (member.isMe()) {
                row.setBackgroundResource(R.drawable.bg_rank_row_me);
                tvRank.setTextColor(ContextCompat.getColor(this, R.color.white));
                tvName.setTextColor(ContextCompat.getColor(this, R.color.white));
                tvInfo.setTextColor(ContextCompat.getColor(this, R.color.orange_light));
                tvChip.setBackgroundResource(R.drawable.bg_chip_white);
                tvChip.setTextColor(ContextCompat.getColor(this, R.color.orange));
            }

            layoutRows.addView(row);
            rank++;
        }
    }

    private int getLateMinutes(RadarMember member) {
        if (member.isAbsent() || member.getLateMinutes() > 0) {
            return member.getLateMinutes();
        }
        return Math.min(toMinutes(member.getArrivalTime()) - toMinutes(appointmentTime), 0);
    }

    private int toMinutes(String time) {
        String[] parts = time.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }
}
