package com.hamza.gymapp.ui.progress;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.WorkoutListItem;
import com.hamza.gymapp.databinding.ItemHistoryBinding;
import com.hamza.gymapp.ui.DateFormats;
import com.hamza.gymapp.ui.workout.WorkoutFormat;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/** Tamamlanan antrenmanların listesi; satıra dokununca antrenman açılır (görüntüleme/düzenleme). */
public class HistoryAdapter extends ListAdapter<WorkoutListItem, HistoryAdapter.Holder> {

    public interface OnWorkoutClick {
        void onClick(WorkoutListItem item);
    }

    private static final DiffUtil.ItemCallback<WorkoutListItem> DIFF = new DiffUtil.ItemCallback<WorkoutListItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull WorkoutListItem a, @NonNull WorkoutListItem b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull WorkoutListItem a, @NonNull WorkoutListItem b) {
            return a.date == b.date && a.exerciseCount == b.exerciseCount && a.setCount == b.setCount
                    && a.volumeKg == b.volumeKg && Objects.equals(a.dayName, b.dayName);
        }
    };

    private final OnWorkoutClick listener;
    /** Antrenman id → seans puanı (hesaplanınca) */
    private Map<Long, Integer> scores = Collections.emptyMap();

    public HistoryAdapter(OnWorkoutClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    public void setScores(@Nullable Map<Long, Integer> newScores) {
        scores = newScores != null ? newScores : Collections.emptyMap();
        notifyItemRangeChanged(0, getItemCount());
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemHistoryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        WorkoutListItem item = getItem(position);
        holder.bind(item, scores.get(item.id), listener);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final ItemHistoryBinding binding;

        Holder(ItemHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(WorkoutListItem item, @Nullable Integer score, OnWorkoutClick listener) {
            Context context = binding.getRoot().getContext();
            binding.textDate.setText(DateFormats.full(item.date));
            binding.textName.setText(WorkoutFormat.title(context, item));
            binding.textStats.setText(context.getString(R.string.progress_item_stats,
                    item.exerciseCount, item.setCount, WorkoutFormat.volume(item.volumeKg)));
            binding.textScore.setText(score != null ? String.valueOf(score) : "");
            binding.getRoot().setOnClickListener(v -> listener.onClick(item));
        }
    }
}
