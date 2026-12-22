package com.hamza.gymapp.ui.program;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.databinding.ItemDayExerciseBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Gün düzenleme listesi. Her satır: hareket adı + ayar özeti (dokununca ayarlar), yukarı / aşağı / sil.
 * İlk satırda yukarı, son satırda aşağı butonu kapalıdır. Liste kısa olduğu için her değişiklikte
 * tamamı yeniden çizilir (buton durumları satırın konumuna bağlı).
 */
public class DayEditAdapter extends RecyclerView.Adapter<DayEditAdapter.Holder> {

    public interface Listener {
        /** Satıra dokunuldu: hareket ayarları */
        void onOpen(ProgramRow row);

        /** delta: −1 yukarı, +1 aşağı */
        void onMove(ProgramRow row, int delta);

        void onRemove(ProgramRow row);
    }

    private final List<ProgramRow> rows = new ArrayList<>();
    private final Listener listener;
    /** Hedef ağırlıklar (ProgramTargets); henüz hesaplanmadıysa null */
    @Nullable
    private Map<Long, Double> targets;

    public DayEditAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<ProgramRow> newRows) {
        rows.clear();
        if (newRows != null) rows.addAll(newRows);
        notifyDataSetChanged();
    }

    public void setTargets(@Nullable Map<Long, Double> newTargets) {
        targets = newTargets;
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemDayExerciseBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(rows.get(position), targets, position == 0, position == rows.size() - 1, listener);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final ItemDayExerciseBinding binding;

        Holder(ItemDayExerciseBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ProgramRow row, @Nullable Map<Long, Double> targets, boolean first, boolean last,
                  Listener listener) {
            binding.textExerciseName.setText(row.exerciseName);
            binding.textExerciseDetail.setText(ProgramFormat.detail(binding.getRoot().getContext(), row, targets));
            binding.areaExercise.setOnClickListener(v -> listener.onOpen(row));
            binding.buttonUp.setEnabled(!first);
            binding.buttonDown.setEnabled(!last);
            binding.buttonUp.setOnClickListener(v -> listener.onMove(row, -1));
            binding.buttonDown.setOnClickListener(v -> listener.onMove(row, 1));
            binding.buttonRemove.setOnClickListener(v -> listener.onRemove(row));
        }
    }
}
