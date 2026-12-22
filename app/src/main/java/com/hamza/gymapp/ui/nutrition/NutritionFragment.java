package com.hamza.gymapp.ui.nutrition;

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
import com.hamza.gymapp.data.entity.BodyEntry;
import com.hamza.gymapp.data.entity.Goal;
import com.hamza.gymapp.databinding.FragmentNutritionBinding;
import com.hamza.gymapp.logic.nutrition.ActivityEstimate;
import com.hamza.gymapp.logic.nutrition.ActivityLevel;
import com.hamza.gymapp.logic.nutrition.NutritionPlan;
import com.hamza.gymapp.logic.nutrition.WeightTrend;
import com.hamza.gymapp.ui.DateFormats;
import com.hamza.gymapp.ui.FormUtils;
import com.hamza.gymapp.ui.Nav;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Beslenme ve vücut ekranı: günlük kalori ve makro hedefi, hesabın adımları, güvenlik uyarıları,
 * kilo eğilimi ve kalori önerisi, haftalık kilo grafiği, kilo/ölçü kayıtları (ekle/düzenle/sil).
 */
public class NutritionFragment extends Fragment {

    private FragmentNutritionBinding binding;
    private NutritionViewModel viewModel;
    private BodyEntryAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNutritionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(NutritionViewModel.class);
        adapter = new BodyEntryAdapter(this::openEntry);
        binding.recyclerEntries.setAdapter(adapter);
        binding.buttonAddEntry.setOnClickListener(v -> openEntry(null));
        binding.buttonResetAdjust.setOnClickListener(v -> viewModel.resetAdjustment());
        viewModel.getState().observe(getViewLifecycleOwner(), this::bind);
    }

    private void openEntry(@Nullable BodyEntry entry) {
        Bundle args = new Bundle();
        args.putLong(BodyEntryFragment.ARG_ENTRY_ID, entry != null ? entry.id : 0);
        args.putString(BodyEntryFragment.ARG_TITLE, getString(entry != null
                ? R.string.body_entry_title_edit : R.string.body_entry_title_new));
        Nav.navigate(this, R.id.action_nutrition_to_bodyEntry, args);
    }

    private void bind(@Nullable NutritionSource.State state) {
        if (state == null) return;
        NutritionPlan plan = state.plan;
        binding.textCalories.setText(NutritionFormat.kcal(requireContext(), plan.calories));
        binding.textGoal.setText(goalText(state.profile.goal, plan.goalPercent));
        NutritionFormat.bindMacros(requireContext(), binding.macros, plan);
        binding.textMeals.setText(getString(R.string.nutrition_meals, plan.meals, plan.proteinPerMealG));
        bindNotices(plan);
        binding.textExplanation.setText(explanation(state));
        bindWeight(state);
        adapter.submitList(state.entries);
        binding.textEntriesEmpty.setVisibility(state.entries.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String goalText(Goal goal, int percent) {
        switch (goal) {
            case BULK:
                return getString(R.string.nutrition_goal_bulk, percent);
            case CUT:
                return getString(R.string.nutrition_goal_cut, -percent);
            default:
                return getString(R.string.nutrition_goal_recomp);
        }
    }

    private void bindNotices(NutritionPlan plan) {
        List<String> lines = new ArrayList<>();
        if (plan.notices.contains(NutritionPlan.Notice.UNDER_ADULT_AGE)) {
            lines.add(getString(R.string.notice_under_adult));
        }
        if (plan.notices.contains(NutritionPlan.Notice.UNDERWEIGHT_CUT)) {
            lines.add(getString(R.string.notice_underweight_cut, decimal(plan.bmi)));
        }
        if (plan.notices.contains(NutritionPlan.Notice.CALORIE_FLOOR)) {
            lines.add(getString(R.string.notice_floor, NutritionFormat.thousands(plan.calories)));
        }
        if (plan.notices.contains(NutritionPlan.Notice.PROTEIN_REFERENCE_WEIGHT)) {
            lines.add(getString(R.string.notice_protein_reference, FormUtils.formatKg(plan.proteinWeightKg)));
        }
        binding.textNotices.setText(String.join("\n", lines));
        binding.textNotices.setVisibility(lines.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** Hesabın beş adımı, kullanılan sayılarla */
    private String explanation(NutritionSource.State state) {
        NutritionPlan plan = state.plan;
        ActivityEstimate activity = state.activity;
        int age = LocalDate.now().getYear() - state.profile.birthYear;
        String weight = getString(state.weightFromAverage ? R.string.nutrition_how_weight_average
                : R.string.nutrition_how_weight_profile, FormUtils.formatKg(roundTenth(state.weightKg)));

        String days = activity.measured
                ? getString(R.string.nutrition_how_days_measured, decimal(activity.trainingDaysPerWeek))
                : getString(R.string.nutrition_how_days_estimate, (int) activity.trainingDaysPerWeek);
        String steps = "";
        if (activity.averageSteps != null) {
            steps = getString(R.string.nutrition_how_steps, NutritionFormat.thousands(activity.averageSteps));
            ActivityLevel base = ActivityLevel.fromTrainingDays(activity.trainingDaysPerWeek);
            if (activity.level.ordinal() > base.ordinal()) steps += getString(R.string.nutrition_how_steps_shift_up);
            else if (activity.level.ordinal() < base.ordinal()) steps += getString(R.string.nutrition_how_steps_shift_down);
        }
        String levelName = getResources().getStringArray(R.array.activity_labels)[activity.level.ordinal()];

        String goal;
        switch (state.profile.goal) {
            case BULK:
                goal = getString(R.string.nutrition_how_goal_bulk, plan.goalPercent);
                break;
            case CUT:
                goal = getString(R.string.nutrition_how_goal_cut, -plan.goalPercent);
                break;
            default:
                goal = getString(R.string.nutrition_how_goal_recomp);
        }
        if (plan.adjustment != 0) goal += getString(R.string.nutrition_how_adjust, NutritionFormat.signed(plan.adjustment));

        return getString(R.string.nutrition_how_bmr, NutritionFormat.thousands(plan.bmr), age,
                state.profile.heightCm, weight)
                + "\n" + getString(R.string.nutrition_how_activity, levelName,
                factor(activity.level.factor), days, steps)
                + "\n" + getString(R.string.nutrition_how_maintenance, NutritionFormat.thousands(plan.maintenance))
                + "\n" + getString(R.string.nutrition_how_goal, goal, NutritionFormat.thousands(plan.calories))
                + "\n" + getString(R.string.nutrition_how_macros, decimal(plan.proteinPerKg));
    }

    private void bindWeight(NutritionSource.State state) {
        WeightTrend trend = state.trend;
        boolean anyWeight = false;
        for (BodyEntry e : state.entries) {
            if (e.weightKg != null) {
                anyWeight = true;
                break;
            }
        }
        if (!anyWeight) {
            binding.textWeightAverage.setText(R.string.nutrition_weight_none);
        } else if (trend.currentAverage == null) {
            binding.textWeightAverage.setText(getString(R.string.nutrition_weight_no_recent,
                    FormUtils.formatKg(state.profile.weightKg)));
        } else {
            binding.textWeightAverage.setText(getString(R.string.nutrition_weight_average,
                    FormUtils.formatKg(roundTenth(trend.currentAverage)), trend.currentCount));
        }

        Goal goal = state.profile.goal;
        WeightTrend.Advice advice = trend.advice(goal);
        StringBuilder text = new StringBuilder();
        int step = 0;
        if (advice == WeightTrend.Advice.NOT_ENOUGH_DATA) {
            text.append(getString(R.string.nutrition_trend_not_enough, Constants.TREND_MIN_ENTRIES));
        } else {
            double[] range = WeightTrend.targetRange(goal);
            double changeKg = trend.currentAverage - trend.previousAverage;
            text.append(getString(R.string.nutrition_trend_change,
                    NutritionFormat.signedDecimal(changeKg) + " kg",
                    NutritionFormat.signedDecimal(trend.weeklyChangePercent),
                    signedRange(range[0]), signedRange(range[1])));
            text.append('\n');
            if (advice == WeightTrend.Advice.ON_TRACK) {
                text.append(getString(R.string.nutrition_trend_on_track));
            } else if (!viewModel.canSuggest()) {
                text.append(getString(R.string.nutrition_trend_wait, DateFormats.shortDate(viewModel.getAdjustmentDay())));
            } else {
                step = viewModel.suggestedStep(advice);
                if (step == 0) {
                    text.append(getString(R.string.nutrition_trend_limit, NutritionFormat.signed(viewModel.getAdjustment())));
                } else {
                    text.append(getString(advice == WeightTrend.Advice.INCREASE ? R.string.nutrition_trend_increase
                            : R.string.nutrition_trend_decrease, Constants.CALORIE_ADJUST_STEP));
                }
            }
        }
        int adjustment = viewModel.getAdjustment();
        if (adjustment != 0) {
            text.append('\n').append(getString(R.string.nutrition_adjust_current, NutritionFormat.signed(adjustment)));
        }
        binding.textWeightAdvice.setText(text);

        final int applyStep = step;
        binding.buttonApplyAdjust.setVisibility(step != 0 ? View.VISIBLE : View.GONE);
        binding.buttonApplyAdjust.setText(getString(R.string.nutrition_adjust_apply, NutritionFormat.signed(step)));
        binding.buttonApplyAdjust.setOnClickListener(v -> viewModel.applyAdjustment(applyStep));
        binding.buttonResetAdjust.setVisibility(adjustment != 0 ? View.VISIBLE : View.GONE);

        bindChart(state);
    }

    /** Haftalık ortalama kilo, son PROGRESS_WEEKS hafta (bu hafta dahil) */
    private void bindChart(NutritionSource.State state) {
        int weeks = Constants.PROGRESS_WEEKS;
        binding.textChartInfo.setText(getString(R.string.nutrition_chart_info, weeks));
        LocalDate firstWeek = LocalDate.now().with(DayOfWeek.MONDAY).minusWeeks(weeks - 1);
        List<WeightTrend.Point> points = new ArrayList<>();
        for (BodyEntry e : state.entries) {
            if (e.weightKg != null) points.add(new WeightTrend.Point(e.date, e.weightKg));
        }
        Double[] values = WeightTrend.weeklyAverages(points, firstWeek.toEpochDay(), weeks);
        int filled = 0;
        for (Double v : values) if (v != null) filled++;
        // Hiç tartı yoksa grafik alanı tamamen gizli; tek haftada tartı varsa açıklama
        binding.textChartInfo.setVisibility(points.isEmpty() ? View.GONE : View.VISIBLE);
        if (filled < 2) {
            binding.chartWeight.setVisibility(View.GONE);
            binding.textChartInfo.setText(R.string.nutrition_chart_not_enough);
            return;
        }
        String[] labels = new String[weeks];
        String[] tooltips = new String[weeks];
        for (int i = 0; i < weeks; i++) {
            labels[i] = DateFormats.shortDate(firstWeek.plusWeeks(i).toEpochDay());
            tooltips[i] = getString(R.string.progress_week_label, labels[i]);
        }
        binding.chartWeight.setData(values, labels, tooltips, FormUtils::formatNumber,
                v -> FormUtils.formatKg(roundTenth(v)), 0);
        binding.chartWeight.setVisibility(View.VISIBLE);
    }

    private static String signedRange(double value) {
        if (value == 0) return "0";
        String text = String.format(Locale.forLanguageTag("tr-TR"), "%.2f", Math.abs(value))
                .replaceAll("0+$", "").replaceAll(",$", "");
        return (value > 0 ? "+" : "−") + text;
    }

    private static double roundTenth(double value) {
        return Math.round(value * 10) / 10.0;
    }

    /** Tek ondalık, Türkçe: 3.5 → "3,5", 2.0 → "2" */
    private static String decimal(double value) {
        return FormUtils.formatNumber(roundTenth(value));
    }

    /** Aktivite katsayısı, sondaki sıfırlar atılarak: 1.2 → "1,2", 1.375 → "1,375" */
    private static String factor(double value) {
        return String.format(Locale.forLanguageTag("tr-TR"), "%.3f", value).replaceAll("0+$", "");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
