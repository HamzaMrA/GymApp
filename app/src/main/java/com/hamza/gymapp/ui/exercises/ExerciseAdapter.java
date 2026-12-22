package com.hamza.gymapp.ui.exercises;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.hamza.gymapp.R;
import com.hamza.gymapp.data.dao.ExerciseListItem;
import com.hamza.gymapp.databinding.ItemExerciseBinding;

import java.util.Objects;

/** Hareket listesi (ListAdapter + DiffUtil: liste değişince yalnızca farklı satırlar yenilenir). */
public class ExerciseAdapter extends ListAdapter<ExerciseListItem, ExerciseAdapter.Holder> {

    /** Satıra dokunulunca */
    public interface OnExerciseClick {
        void onClick(ExerciseListItem item);
    }

    private final OnExerciseClick listener;

    public ExerciseAdapter(OnExerciseClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<ExerciseListItem> DIFF = new DiffUtil.ItemCallback<ExerciseListItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull ExerciseListItem a, @NonNull ExerciseListItem b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull ExerciseListItem a, @NonNull ExerciseListItem b) {
            return a.name.equals(b.name) && a.category.equals(b.category)
                    && Objects.equals(a.thumbnailUrl, b.thumbnailUrl);
        }
    };

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemExerciseBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final ItemExerciseBinding binding;

        Holder(ItemExerciseBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ExerciseListItem item, OnExerciseClick listener) {
            binding.textName.setText(item.name);
            binding.textCategory.setText(CategoryLabels.label(binding.getRoot().getContext(), item.category));
            // Görsel Glide ile yüklenir (önbellekli, görünüm boyutunda)
            Glide.with(binding.imageThumb)
                    .load(item.thumbnailUrl)
                    .placeholder(R.drawable.ic_exercise_placeholder)
                    .error(R.drawable.ic_exercise_placeholder)
                    .into(binding.imageThumb);
            binding.getRoot().setOnClickListener(v -> listener.onClick(item));
        }
    }
}
