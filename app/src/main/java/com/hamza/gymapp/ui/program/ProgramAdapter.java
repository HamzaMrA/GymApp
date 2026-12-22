package com.hamza.gymapp.ui.program;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.hamza.gymapp.data.dao.ProgramRow;
import com.hamza.gymapp.databinding.ItemProgramDayBinding;
import com.hamza.gymapp.databinding.ItemProgramExerciseBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Program listesi: gün başlığı ve hareket olmak üzere iki satır türü. */
public class ProgramAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_DAY = 0;
    private static final int TYPE_EXERCISE = 1;

    /** Gün başlığı satırı */
    private static final class DayHeader {
        final ProgramDays.DayGroup day;
        final boolean isNext;

        DayHeader(ProgramDays.DayGroup day, boolean isNext) {
            this.day = day;
            this.isNext = isNext;
        }
    }

    /** Hareket satırına dokunulunca (hareket detayı açılır) */
    public interface OnExerciseClick {
        void onClick(ProgramRow row);
    }

    /** Gün başlığındaki "Düzenle" butonu */
    public interface OnDayEdit {
        void onEdit(ProgramDays.DayGroup day);
    }

    /** Her eleman ya DayHeader ya ProgramRow */
    private final List<Object> items = new ArrayList<>();
    private final OnExerciseClick listener;
    private final OnDayEdit dayEditListener;
    /** Hedef ağırlıklar (ProgramTargets); henüz hesaplanmadıysa null */
    @Nullable
    private Map<Long, Double> targets;

    public ProgramAdapter(OnExerciseClick listener, OnDayEdit dayEditListener) {
        this.listener = listener;
        this.dayEditListener = dayEditListener;
    }

    /** Listeyi günlerden yeniden kurar; nextIndex: sıradaki günün days listesindeki indeksi. */
    public void submit(List<ProgramDays.DayGroup> days, int nextIndex) {
        items.clear();
        for (int i = 0; i < days.size(); i++) {
            ProgramDays.DayGroup day = days.get(i);
            items.add(new DayHeader(day, i == nextIndex));
            items.addAll(day.exercises);
        }
        notifyDataSetChanged();
    }

    public void setTargets(@Nullable Map<Long, Double> newTargets) {
        targets = newTargets;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position) instanceof DayHeader ? TYPE_DAY : TYPE_EXERCISE;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_DAY) {
            return new DayHolder(ItemProgramDayBinding.inflate(inflater, parent, false));
        }
        return new ExerciseHolder(ItemProgramExerciseBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Object item = items.get(position);
        if (holder instanceof DayHolder) {
            ((DayHolder) holder).bind((DayHeader) item, dayEditListener);
        } else {
            ((ExerciseHolder) holder).bind((ProgramRow) item, targets, listener);
        }
    }

    /** Gün başlığı görünümü */
    static final class DayHolder extends RecyclerView.ViewHolder {
        private final ItemProgramDayBinding binding;

        DayHolder(ItemProgramDayBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(DayHeader header, OnDayEdit listener) {
            binding.textDayName.setText(header.day.name);
            binding.textNextBadge.setVisibility(header.isNext ? View.VISIBLE : View.GONE);
            binding.buttonEditDay.setOnClickListener(v -> listener.onEdit(header.day));
        }
    }

    /** Hareket satırı görünümü */
    static final class ExerciseHolder extends RecyclerView.ViewHolder {
        private final ItemProgramExerciseBinding binding;

        ExerciseHolder(ItemProgramExerciseBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ProgramRow row, @Nullable Map<Long, Double> targets, OnExerciseClick listener) {
            binding.textExerciseName.setText(row.exerciseName);
            binding.textExerciseDetail.setText(ProgramFormat.detail(binding.getRoot().getContext(), row, targets));
            binding.getRoot().setOnClickListener(v -> listener.onClick(row));
        }
    }
}
