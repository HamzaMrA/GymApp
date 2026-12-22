package com.hamza.gymapp.ui.nutrition;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.hamza.gymapp.R;
import com.hamza.gymapp.data.entity.BodyEntry;
import com.hamza.gymapp.databinding.ItemBodyEntryBinding;
import com.hamza.gymapp.ui.DateFormats;
import com.hamza.gymapp.ui.FormUtils;

import java.util.Objects;

/** Kilo/ölçü kayıtları listesi; satıra dokununca düzenleme açılır. */
public class BodyEntryAdapter extends ListAdapter<BodyEntry, BodyEntryAdapter.Holder> {

    public interface OnEntryClick {
        void onClick(BodyEntry entry);
    }

    private static final DiffUtil.ItemCallback<BodyEntry> DIFF = new DiffUtil.ItemCallback<BodyEntry>() {
        @Override
        public boolean areItemsTheSame(@NonNull BodyEntry a, @NonNull BodyEntry b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull BodyEntry a, @NonNull BodyEntry b) {
            return a.date == b.date && Objects.equals(a.weightKg, b.weightKg)
                    && Objects.equals(a.waistCm, b.waistCm) && Objects.equals(a.chestCm, b.chestCm)
                    && Objects.equals(a.armCm, b.armCm);
        }
    };

    private final OnEntryClick listener;

    public BodyEntryAdapter(OnEntryClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemBodyEntryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BodyEntry entry = getItem(position);
        Context context = holder.itemView.getContext();
        holder.binding.textDate.setText(DateFormats.full(entry.date));
        holder.binding.textWeight.setText(entry.weightKg != null
                ? FormUtils.formatKg(entry.weightKg) : context.getString(R.string.nutrition_no_weight));
        String measures = NutritionFormat.measures(context, entry);
        holder.binding.textMeasures.setText(measures);
        holder.binding.textMeasures.setVisibility(measures.isEmpty() ? View.GONE : View.VISIBLE);
        holder.itemView.setOnClickListener(v -> listener.onClick(entry));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemBodyEntryBinding binding;

        Holder(ItemBodyEntryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
