package com.hamza.gymapp.ui.report;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.R;
import com.hamza.gymapp.databinding.FragmentWeeklyReportBinding;
import com.hamza.gymapp.databinding.ItemMuscleRowBinding;
import com.hamza.gymapp.databinding.ItemReportStatBinding;
import com.hamza.gymapp.logic.records.Records;
import com.hamza.gymapp.logic.report.WeeklyReport;
import com.hamza.gymapp.ui.DateFormats;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.ShareUtils;
import com.hamza.gymapp.ui.workout.WorkoutFormat;

import java.util.ArrayList;
import java.util.List;

/**
 * Haftalık rapor: hafta seçici, sayı kartları (geçen hafta ve önceki haftaların ortalamasıyla
 * kıyaslı), seri, haftanın rekorları, kas radarı ve kas grupları tablosu. Radarda veya tabloda
 * bir gruba dokununca o gruba set veren hareketler gösterilir.
 */
public class WeeklyReportFragment extends Fragment {

    /** Açılacak haftanın Pazartesi'si (gün numarası); yoksa bu hafta */
    public static final String ARG_WEEK_START = "weekStart";

    /** Kıyas metninde sayının biçimi */
    private interface ValueText {
        String of(double value);
    }

    private FragmentWeeklyReportBinding binding;
    private WeeklyReportViewModel viewModel;
    private final List<ItemMuscleRowBinding> rows = new ArrayList<>();
    private String[] groupNames;
    @Nullable
    private WeeklyReportViewModel.State lastState;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentWeeklyReportBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(WeeklyReportViewModel.class);
        viewModel.init(getArguments() != null ? getArguments().getLong(ARG_WEEK_START, -1) : -1);
        groupNames = getResources().getStringArray(R.array.muscle_groups);

        binding.statDays.textLabel.setText(R.string.report_stat_days);
        binding.statSets.textLabel.setText(R.string.report_stat_sets);
        binding.statVolume.textLabel.setText(R.string.report_stat_volume);
        binding.statRecords.textLabel.setText(R.string.report_stat_records);
        binding.textMusclesInfo.setText(getString(R.string.report_muscles_info,
                Constants.MUSCLE_SETS_LOW, Constants.MUSCLE_SETS_HIGH));

        rows.clear();
        for (int g = 0; g < groupNames.length; g++) {
            ItemMuscleRowBinding row = ItemMuscleRowBinding.inflate(getLayoutInflater(), binding.listMuscles, true);
            row.textName.setText(groupNames[g]);
            int index = g;
            row.getRoot().setOnClickListener(v -> viewModel.selectGroup(index));
            rows.add(row);
        }
        // Radardan seçilince tablodaki satıra kaydırılır (hareketler orada açılır)
        binding.radar.setOnAxisClickListener(index -> {
            viewModel.selectGroup(index);
            scrollToRow(index);
        });
        binding.buttonPrevWeek.setOnClickListener(v -> viewModel.moveWeek(-1));
        binding.buttonNextWeek.setOnClickListener(v -> viewModel.moveWeek(1));
        binding.buttonShare.setOnClickListener(v -> share());

        viewModel.getState().observe(getViewLifecycleOwner(), this::bind);
        viewModel.getSelectedGroup().observe(getViewLifecycleOwner(), g -> bindSelection());
    }

    private void bind(WeeklyReportViewModel.State s) {
        lastState = s;
        WeeklyReport.Week week = s.week;
        WeeklyReport.Week prev = s.previous;
        WeeklyReport.Average avg = s.average;

        binding.textWeek.setText(DateFormats.weekRange(week.start));
        binding.textWeekNote.setVisibility(s.isCurrentWeek ? View.VISIBLE : View.GONE);
        binding.buttonPrevWeek.setEnabled(s.canGoBack);
        binding.buttonNextWeek.setEnabled(s.canGoForward);

        // Sayı kartları
        binding.statDays.textValue.setText(s.target > 0
                ? getString(R.string.report_value_of_target, week.trainingDays, s.target)
                : String.valueOf(week.trainingDays));
        bindCompare(binding.statDays, prev != null ? prev.trainingDays : 0, avg != null ? avg.trainingDays : 0,
                FormUtils::formatNumber);
        binding.statSets.textValue.setText(String.valueOf(week.sets));
        bindCompare(binding.statSets, prev != null ? prev.sets : 0, avg != null ? avg.sets : 0,
                FormUtils::formatNumber);
        binding.statVolume.textValue.setText(WorkoutFormat.volume(week.volumeKg));
        bindCompare(binding.statVolume, prev != null ? prev.volumeKg : 0, avg != null ? avg.volumeKg : 0,
                v -> WorkoutFormat.volume(Math.round(v)));
        binding.statRecords.textValue.setText(String.valueOf(week.recordCount()));
        bindCompare(binding.statRecords, prev != null ? prev.recordCount() : 0, avg != null ? avg.recordCount : 0,
                FormUtils::formatNumber);

        // Bu hafta: seri; geçmiş hafta: hedef tutuldu mu
        if (s.target <= 0) {
            binding.textStreak.setVisibility(View.GONE);
        } else {
            binding.textStreak.setVisibility(View.VISIBLE);
            if (s.isCurrentWeek) {
                binding.textStreak.setText(s.streak > 0
                        ? getString(R.string.report_streak, s.streak, s.target)
                        : getString(R.string.report_streak_none, s.target));
            } else {
                binding.textStreak.setText(getString(week.trainingDays >= s.target
                        ? R.string.report_target_met : R.string.report_target_missed, s.target));
            }
        }

        // Rekorlar
        StringBuilder records = new StringBuilder();
        for (WeeklyReport.ExerciseRecords x : week.records) {
            for (Records.NewRecord r : x.records) {
                if (records.length() > 0) records.append('\n');
                records.append(WorkoutFormat.newRecord(requireContext(), x.exerciseName, r));
            }
        }
        binding.textRecords.setText(records.length() > 0 ? records : getString(R.string.report_records_none));

        // Kas radarı ve tablo
        String[] legend = {
                getString(R.string.report_legend_current),
                getString(R.string.report_legend_average, avg != null ? avg.weeks : 0),
                getString(R.string.report_legend_band, Constants.MUSCLE_SETS_LOW, Constants.MUSCLE_SETS_HIGH)};
        binding.radar.setData(groupNames, week.groupSets, avg != null ? avg.groupSets : null,
                Constants.MUSCLE_SETS_LOW, Constants.MUSCLE_SETS_HIGH, legend);
        binding.textAverageHeader.setText(avg != null
                ? getString(R.string.report_column_average_weeks, avg.weeks) : getString(R.string.report_column_average));
        for (int g = 0; g < rows.size(); g++) {
            rows.get(g).textValue.setText(FormUtils.formatNumber(week.groupSets[g]));
            rows.get(g).textAverage.setText(avg != null
                    ? FormUtils.formatNumber(avg.groupSets[g]) : getString(R.string.report_no_value));
        }
        binding.textUnmapped.setVisibility(week.unmappedSets > 0 ? View.VISIBLE : View.GONE);
        binding.textUnmapped.setText(getString(R.string.report_unmapped, week.unmappedSets));
        bindSelection();
    }

    /** "Geçen hafta: 3 / 4 hf ort.: 2,8"; önceki hafta yoksa açıklama */
    private void bindCompare(ItemReportStatBinding stat, double previous, double average, ValueText text) {
        WeeklyReportViewModel.State s = lastState;
        if (s == null || s.previous == null || s.average == null) {
            stat.textCompare.setText(R.string.report_compare_none);
            return;
        }
        stat.textCompare.setText(getString(R.string.report_compare, text.of(previous), s.average.weeks,
                text.of(average)));
    }

    /** Seçili haftanın raporu metin olarak: toplamlar, seri/hedef, rekorlar, set alan kas grupları */
    private void share() {
        WeeklyReportViewModel.State s = lastState;
        if (s == null) return;
        WeeklyReport.Week week = s.week;
        String title = getString(R.string.share_report_title, DateFormats.weekRange(week.start));
        StringBuilder text = new StringBuilder(title).append('\n');
        text.append(getString(R.string.share_report_stats, binding.statDays.textValue.getText(), week.sets,
                WorkoutFormat.volume(week.volumeKg), week.recordCount()));
        if (binding.textStreak.getVisibility() == View.VISIBLE) {
            text.append('\n').append(binding.textStreak.getText());
        }
        if (!week.records.isEmpty()) {
            text.append("\n\n").append(getString(R.string.report_records_title)).append(":\n")
                    .append(binding.textRecords.getText());
        }
        List<String> groups = new ArrayList<>();
        for (int g = 0; g < groupNames.length; g++) {
            if (week.groupSets[g] > 0) groups.add(groupNames[g] + " " + FormUtils.formatNumber(week.groupSets[g]));
        }
        if (!groups.isEmpty()) {
            text.append("\n\n").append(getString(R.string.share_report_muscles, String.join(" · ", groups)));
        }
        text.append("\n\n").append(getString(R.string.share_footer, getString(R.string.app_name)));
        ShareUtils.shareText(requireContext(), title, text.toString());
    }

    /** Seçili kas grubu: radarda vurgu, tabloda kalın ad ve altında o gruba set veren hareketler */
    private void bindSelection() {
        Integer selected = viewModel.getSelectedGroup().getValue();
        int g = selected != null ? selected : -1;
        binding.radar.setSelected(g);
        WeeklyReportViewModel.State s = lastState;
        for (int i = 0; i < rows.size(); i++) {
            ItemMuscleRowBinding row = rows.get(i);
            boolean open = i == g && s != null;
            row.textName.setTypeface(null, open ? Typeface.BOLD : Typeface.NORMAL);
            row.textDetail.setVisibility(open ? View.VISIBLE : View.GONE);
            if (open) row.textDetail.setText(contributorsText(s.week.contributors.get(i)));
        }
    }

    /** "Bench Press: 6 set" satırları; yardımcı kas olarak çalışan hareket 0,5 sayılır */
    private String contributorsText(List<WeeklyReport.Contribution> contributors) {
        if (contributors.isEmpty()) return getString(R.string.report_muscle_detail_empty);
        StringBuilder text = new StringBuilder();
        for (WeeklyReport.Contribution c : contributors) {
            if (text.length() > 0) text.append('\n');
            text.append(getString(c.share < 1 ? R.string.report_muscle_detail_secondary
                    : R.string.report_muscle_detail_line, c.exerciseName, c.sets));
        }
        return text.toString();
    }

    /** Tablodaki satırı (açılan hareket listesiyle) ekrana getir */
    private void scrollToRow(int index) {
        if (index < 0 || index >= rows.size()) return;
        View row = rows.get(index).getRoot();
        binding.scroll.post(() -> {
            if (binding == null) return;
            int top = binding.listMuscles.getTop() + row.getTop();
            int bottom = binding.listMuscles.getTop() + row.getBottom();
            int visible = binding.scroll.getHeight();
            binding.scroll.smoothScrollTo(0, Math.max(0, Math.min(top, bottom - visible / 2)));
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        rows.clear();
    }
}
