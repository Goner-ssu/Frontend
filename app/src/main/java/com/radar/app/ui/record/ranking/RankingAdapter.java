package com.radar.app.ui.record.ranking;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.radar.app.R;
import com.radar.app.data.model.Ranking;

import java.util.ArrayList;
import java.util.List;

public class RankingAdapter extends RecyclerView.Adapter<RankingAdapter.ViewHolder> {

    private List<Ranking> items = new ArrayList<>();
    private boolean showMinutes = true;
    private int startRank = 4;

    public void setItems(List<Ranking> items, boolean showMinutes) {
        this.items = items;
        this.showMinutes = showMinutes;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ranking, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Ranking item = items.get(position);

        holder.tvRank.setText(String.valueOf(startRank + position));
        holder.tvName.setText(item.getName());

        if (showMinutes) {
            holder.tvValue.setText(item.getTotalLateMinutes() + "분");
        } else {
            holder.tvValue.setText(item.getLateCount() + "회");
        }

        int textColor;
        if (item.isMe()) {
            holder.root.setBackgroundResource(R.drawable.bg_rank_row_me);
            textColor = 0xFFFFFFFF;
        } else {
            holder.root.setBackgroundResource(R.drawable.bg_rank_row);
            textColor = 0xFF222222;
        }
        holder.tvRank.setTextColor(textColor);
        holder.tvName.setTextColor(textColor);
        holder.tvValue.setTextColor(textColor);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        View root;
        TextView tvRank, tvName, tvValue;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.row_root);
            tvRank = itemView.findViewById(R.id.tv_rank);
            tvName = itemView.findViewById(R.id.tv_name);
            tvValue = itemView.findViewById(R.id.tv_value);
        }
    }
}
