package com.hamza.gymapp.ui.workout;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.databinding.ItemWorkoutFooterBinding;
import com.hamza.gymapp.databinding.ItemWorkoutHeaderBinding;
import com.hamza.gymapp.databinding.ItemWorkoutSetBinding;
import com.hamza.gymapp.logic.workout.SetInput;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.util.Validator;

/**
 * Antrenman listesi: hareket başlığı, set satırları ve alt satır (üç görünüm türü).
 * Set alanlarına yazılan ama henüz kaydedilmemiş değerler ViewModel'de taslak olarak tutulur;
 * satır yeniden çizilince (kaydırma, döndürme) taslak geri yazılır.
 */
public class WorkoutAdapter extends ListAdapter<WorkoutItem, RecyclerView.ViewHolder> {

    public interface Listener {
        void onExerciseClick(long exerciseId, String name);

        /** Canlı kayıt: geçerli değerlerle set onaylandı */
        void onSetDone(long setId, SetInput input);

        /** Canlı kayıt: onay kaldırıldı */
        void onSetUndone(long setId, double weightKg, int reps);

        void onDraftChanged(long setId, String weightText, String repsText);

        /** Kaydedilmemiş taslak: {ağırlık, tekrar}; yoksa null */
        @Nullable
        String[] draft(long setId);

        void onAddSet(long workoutExerciseId);

        void onRemoveSet(long workoutExerciseId, int setCount);
    }

    private static final DiffUtil.ItemCallback<WorkoutItem> DIFF = new DiffUtil.ItemCallback<WorkoutItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull WorkoutItem a, @NonNull WorkoutItem b) {
            return a.type() == b.type() && a.id() == b.id();
        }

        @Override
        public boolean areContentsTheSame(@NonNull WorkoutItem a, @NonNull WorkoutItem b) {
            return a.equals(b);
        }
    };

    private final Listener listener;

    public WorkoutAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).type();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == WorkoutItem.TYPE_HEADER) {
            return new HeaderHolder(ItemWorkoutHeaderBinding.inflate(inflater, parent, false));
        }
        if (viewType == WorkoutItem.TYPE_SET) {
            return new SetHolder(ItemWorkoutSetBinding.inflate(inflater, parent, false), listener);
        }
        return new FooterHolder(ItemWorkoutFooterBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        WorkoutItem item = getItem(position);
        if (holder instanceof HeaderHolder) {
            ((HeaderHolder) holder).bind((WorkoutItem.Header) item, listener);
        } else if (holder instanceof SetHolder) {
            ((SetHolder) holder).bind((WorkoutItem.SetRow) item);
        } else {
            ((FooterHolder) holder).bind((WorkoutItem.Footer) item, listener);
        }
    }

    static final class HeaderHolder extends RecyclerView.ViewHolder {
        private final ItemWorkoutHeaderBinding binding;

        HeaderHolder(ItemWorkoutHeaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(WorkoutItem.Header header, Listener listener) {
            binding.textName.setText(header.name);
            binding.textName.setOnClickListener(v -> listener.onExerciseClick(header.exerciseId, header.name));
            binding.textTarget.setText(header.target);
            showOptional(binding.textPrevious, header.previous);
            showOptional(binding.textNote, header.note);
        }

        private static void showOptional(TextView view, @Nullable String text) {
            view.setText(text);
            view.setVisibility(text != null ? View.VISIBLE : View.GONE);
        }
    }

    static final class SetHolder extends RecyclerView.ViewHolder {
        private final ItemWorkoutSetBinding binding;
        private final Listener listener;
        private WorkoutItem.SetRow row;
        /** Alanlara programla yazılırken taslak kaydedilmesin */
        private boolean filling;

        SetHolder(ItemWorkoutSetBinding binding, Listener listener) {
            super(binding.getRoot());
            this.binding = binding;
            this.listener = listener;
            TextWatcher draftWatcher = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (filling || row == null) return;
                    listener.onDraftChanged(row.setId, FormUtils.textOf(binding.editWeight),
                            FormUtils.textOf(binding.editReps));
                }
            };
            binding.editWeight.addTextChangedListener(draftWatcher);
            binding.editReps.addTextChangedListener(draftWatcher);
            binding.buttonDone.setOnClickListener(v -> onDoneClicked());
        }

        void bind(WorkoutItem.SetRow row) {
            this.row = row;
            filling = true;
            String[] draft = listener.draft(row.setId);
            binding.textNumber.setText(String.valueOf(row.number));
            binding.editWeight.setHint(row.bodyweight ? R.string.hint_set_extra_kg : R.string.hint_set_kg);
            if (draft != null) {
                binding.editWeight.setText(draft[0]);
                binding.editReps.setText(draft[1]);
            } else {
                boolean emptyWeight = row.weightUnknown || (row.bodyweight && row.weightKg == 0);
                binding.editWeight.setText(emptyWeight ? "" : FormUtils.formatNumber(row.weightKg));
                binding.editReps.setText(String.valueOf(row.reps));
            }
            binding.editWeight.setError(null);
            binding.editReps.setError(null);

            boolean editable = !row.live || !row.done;
            binding.editWeight.setEnabled(editable);
            binding.editReps.setEnabled(editable);
            binding.buttonDone.setVisibility(row.live ? View.VISIBLE : View.GONE);
            binding.buttonDone.setChecked(row.done);
            binding.textNumber.setAlpha(row.done || !row.live ? 1f : 0.6f);
            filling = false;
        }

        private void onDoneClicked() {
            if (row == null) return;
            if (row.done) {
                listener.onSetUndone(row.setId, row.weightKg, row.reps);
                return;
            }
            SetInput input = SetInput.parse(FormUtils.textOf(binding.editWeight),
                    FormUtils.textOf(binding.editReps), row.bodyweight);
            if (!input.isValid()) {
                Context context = binding.getRoot().getContext();
                binding.editWeight.setError(FormUtils.messageFor(context, input.weightError,
                        SetInput.minWeight(row.bodyweight), Constants.SET_WEIGHT_MAX_KG));
                binding.editReps.setError(FormUtils.messageFor(context, input.repsError,
                        Constants.SET_REPS_MIN, Constants.SET_REPS_MAX));
                binding.buttonDone.setChecked(false); // tıklama işareti koydu; kayıt yok
                if (input.weightError != Validator.Error.NONE) binding.editWeight.requestFocus();
                else binding.editReps.requestFocus();
                return;
            }
            binding.editWeight.clearFocus();
            binding.editReps.clearFocus();
            listener.onSetDone(row.setId, input);
        }
    }

    static final class FooterHolder extends RecyclerView.ViewHolder {
        private final ItemWorkoutFooterBinding binding;

        FooterHolder(ItemWorkoutFooterBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(WorkoutItem.Footer footer, Listener listener) {
            binding.buttonAddSet.setOnClickListener(v -> listener.onAddSet(footer.workoutExerciseId));
            binding.buttonRemoveSet.setOnClickListener(v ->
                    listener.onRemoveSet(footer.workoutExerciseId, footer.setCount));
        }
    }
}
