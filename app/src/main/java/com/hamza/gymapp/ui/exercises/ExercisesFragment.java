package com.hamza.gymapp.ui.exercises;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.hamza.gymapp.R;
import com.hamza.gymapp.data.repository.LibraryRepository;
import com.hamza.gymapp.databinding.FragmentExercisesBinding;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.Nav;

import java.util.ArrayList;
import java.util.List;

/** Hareketler sekmesi: arama + kategori filtresi + liste; ilk açılışta wger'den indirir. */
public class ExercisesFragment extends Fragment {

    private FragmentExercisesBinding binding;
    private ExercisesViewModel viewModel;
    /** Spinner'daki kategori anahtarları (0. eleman "" = tüm kategoriler) */
    private final List<String> categoryKeys = new ArrayList<>();
    private int listSize;
    /** Listenin son bilinen ilk satırı; döndürmede kaydırma konumu korunsun diye saklanır */
    private long lastFirstId = -1;
    private static final String KEY_FIRST_ID = "first_id";

    /**
     * Seçim modu: verilirse (antrenman id'si) dokunulan hareket o antrenmana eklenir.
     * Aynı ekran Hareketler sekmesinde detay açar, antrenmanda "Hareket ekle" listesi olur.
     */
    public static final String ARG_PICK_FOR_WORKOUT = "pickForWorkout";

    /**
     * Sonuç döndüren seçim modu (program düzenleme): dokunulan hareketin id'si önceki ekranın
     * SavedStateHandle'ına RESULT_PICKED_EXERCISE anahtarıyla yazılır ve geri dönülür.
     */
    public static final String ARG_PICK_RESULT = "pickResult";
    /** Seçilemeyecek hareketler (ör. o günde zaten olanlar); dokunulunca uyarı gösterilir */
    public static final String ARG_EXCLUDED_IDS = "excludedIds";
    public static final String RESULT_PICKED_EXERCISE = "pickedExerciseId";

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(KEY_FIRST_ID, lastFirstId);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentExercisesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ExercisesViewModel.class);
        Bundle args = getArguments() != null ? getArguments() : Bundle.EMPTY;
        long pickForWorkout = args.getLong(ARG_PICK_FOR_WORKOUT, -1);
        boolean pickResult = args.getBoolean(ARG_PICK_RESULT, false);
        long[] excludedIds = args.getLongArray(ARG_EXCLUDED_IDS);

        ExerciseAdapter adapter = new ExerciseAdapter(item -> {
            if (pickResult) {
                if (contains(excludedIds, item.id)) {
                    Toast.makeText(requireContext(), R.string.error_duplicate_exercise, Toast.LENGTH_SHORT).show();
                    return;
                }
                NavBackStackEntry previous = NavHostFragment.findNavController(this).getPreviousBackStackEntry();
                if (previous != null) previous.getSavedStateHandle().set(RESULT_PICKED_EXERCISE, item.id);
                Nav.back(this, R.id.programExercisePickerFragment);
                return;
            }
            if (pickForWorkout >= 0) {
                // Seçim modu: hareket antrenmana eklenir, antrenman ekranına dönülür
                viewModel.addToWorkout(pickForWorkout, item.id);
                Nav.back(this, R.id.exercisePickerFragment);
                return;
            }
            Bundle detailArgs = new Bundle();
            detailArgs.putLong(ExerciseDetailFragment.ARG_EXERCISE_ID, item.id);
            detailArgs.putString(ExerciseDetailFragment.ARG_EXERCISE_NAME, item.name);
            Nav.navigate(this, R.id.action_exercises_to_detail, detailArgs);
        });
        binding.recyclerExercises.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerExercises.setAdapter(adapter);

        if (savedInstanceState != null) lastFirstId = savedInstanceState.getLong(KEY_FIRST_ID, -1);
        viewModel.getExercises().observe(getViewLifecycleOwner(), list -> {
            // İlk satır değiştiyse (arama, filtre, indirme) liste başa kaydırılır; aksi hâlde
            // RecyclerView eski satırı sabit tutar.
            long firstId = list.isEmpty() ? -1 : list.get(0).id;
            boolean firstChanged = firstId != lastFirstId;
            lastFirstId = firstId;
            adapter.submitList(list, () -> {
                if (firstChanged && binding != null) binding.recyclerExercises.scrollToPosition(0);
            });
            listSize = list.size();
            // Boş liste: filtre varsa "aramaya uyan yok", yoksa kütüphane henüz boş
            binding.textEmpty.setText(viewModel.isFiltering()
                    ? R.string.library_empty : R.string.library_empty_none);
            binding.textEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
            updateStatus(viewModel.getSyncState().getValue());
        });
        viewModel.getCategories().observe(getViewLifecycleOwner(), this::bindCategories);
        viewModel.getSyncState().observe(getViewLifecycleOwner(), this::updateStatus);

        binding.spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                if (position < categoryKeys.size()) viewModel.setCategory(categoryKeys.get(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        binding.buttonSync.setOnClickListener(v -> viewModel.sync());
        // Klavyedeki "Ara" tuşu yalnızca klavyeyi kapatır (liste yazarken filtrelenir)
        binding.editSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                FormUtils.hideKeyboard(this);
                return true;
            }
            return false;
        });

        viewModel.syncIfNeeded();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // Metin geri yüklendikten sonra eklenir; geri yüklenen arama da filtreye uygulanır
        viewModel.setQuery(binding.editSearch.getText() != null ? binding.editSearch.getText().toString() : "");
        binding.editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setQuery(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private static boolean contains(@Nullable long[] ids, long id) {
        if (ids == null) return false;
        for (long value : ids) {
            if (value == id) return true;
        }
        return false;
    }

    /** Kategori listesi değişince Spinner'ı yeniden kurar; seçili kategori (ViewModel'de) korunur. */
    private void bindCategories(List<String> categories) {
        String selectedKey = viewModel.getCategory();

        categoryKeys.clear();
        categoryKeys.add("");
        List<String> labels = new ArrayList<>();
        labels.add(getString(R.string.category_all));
        for (String key : categories) {
            categoryKeys.add(key);
            labels.add(CategoryLabels.label(requireContext(), key));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerCategory.setAdapter(adapter);
        int index = categoryKeys.indexOf(selectedKey);
        binding.spinnerCategory.setSelection(Math.max(index, 0));
    }

    /** İlerleme çubuğu ve durum yazısı */
    private void updateStatus(@Nullable LibraryRepository.SyncState state) {
        if (binding == null || state == null) return;
        boolean running = state.status == LibraryRepository.SyncStatus.RUNNING;
        binding.progressSync.setVisibility(running ? View.VISIBLE : View.GONE);
        binding.buttonSync.setEnabled(!running);
        if (running) {
            binding.progressSync.setIndeterminate(state.total == 0);
            if (state.total > 0) {
                binding.progressSync.setMax(state.total);
                binding.progressSync.setProgressCompat(state.done, true);
            }
            binding.textStatus.setText(state.total > 0
                    ? getString(R.string.library_syncing_progress, state.done, state.total)
                    : getString(R.string.library_syncing));
        } else if (state.status == LibraryRepository.SyncStatus.ERROR) {
            binding.textStatus.setText(getString(R.string.library_sync_error, listSize));
        } else {
            binding.textStatus.setText(getString(R.string.library_count, listSize));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
