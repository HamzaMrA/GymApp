package com.hamza.gymapp.ui.report;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.hamza.gymapp.Constants;
import com.hamza.gymapp.data.repository.ReportRepository;
import com.hamza.gymapp.data.session.SessionManager;
import com.hamza.gymapp.logic.records.WeeklyProgress;
import com.hamza.gymapp.logic.report.WeeklyReport;

import java.time.LocalDate;

/**
 * Haftalık rapor ekranının verisi. Kayıtlar bir kez okunur; hafta değişince rapor bellekteki
 * kayıtlardan yeniden hesaplanır. Seçili hafta ve kas grubu döndürmede korunur.
 */
public class WeeklyReportViewModel extends AndroidViewModel {

    /** Ekranda gösterilen hafta */
    public static final class State {
        public final WeeklyReport.Week week;
        /** Geçen hafta; ilk kayıttan önceyse null */
        @Nullable
        public final WeeklyReport.Week previous;
        /** Önceki haftaların ortalaması; yoksa null */
        @Nullable
        public final WeeklyReport.Average average;
        /** Haftalık gün hedefi (bilinmiyorsa 0) */
        public final int target;
        /** Bugüne kadarki seri (sadece içinde bulunulan haftada gösterilir) */
        public final int streak;
        public final boolean isCurrentWeek;
        public final boolean canGoBack;
        public final boolean canGoForward;

        State(WeeklyReport.Week week, @Nullable WeeklyReport.Week previous, @Nullable WeeklyReport.Average average,
              int target, int streak, boolean isCurrentWeek, boolean canGoBack, boolean canGoForward) {
            this.week = week;
            this.previous = previous;
            this.average = average;
            this.target = target;
            this.streak = streak;
            this.isCurrentWeek = isCurrentWeek;
            this.canGoBack = canGoBack;
            this.canGoForward = canGoForward;
        }
    }

    private final MutableLiveData<WeeklyReport.Data> data = new MutableLiveData<>();
    private final MutableLiveData<LocalDate> week =
            new MutableLiveData<>(WeeklyProgress.weekStart(LocalDate.now()));
    private final MediatorLiveData<State> state = new MediatorLiveData<>();
    private final MutableLiveData<Integer> selectedGroup = new MutableLiveData<>(-1);
    private boolean initialized;

    public WeeklyReportViewModel(@NonNull Application application) {
        super(application);
        long userId = new SessionManager(application).getUserId();
        new ReportRepository(application).load(userId, result -> {
            if (result != null) data.postValue(result);
        });
        state.addSource(data, d -> recompute());
        state.addSource(week, w -> recompute());
    }

    /** Açılacak hafta (Pazartesi bildiriminden); bir kez uygulanır, döndürmede seçili hafta korunur */
    public void init(long weekStartEpochDay) {
        if (initialized) return;
        initialized = true;
        if (weekStartEpochDay >= 0) week.setValue(WeeklyProgress.weekStart(LocalDate.ofEpochDay(weekStartEpochDay)));
    }

    private void recompute() {
        WeeklyReport.Data d = data.getValue();
        LocalDate start = week.getValue();
        if (d == null || start == null) return;
        LocalDate today = LocalDate.now();
        LocalDate current = WeeklyProgress.weekStart(today);
        LocalDate first = d.firstWeek();
        state.setValue(new State(
                WeeklyReport.week(d, start),
                WeeklyReport.previous(d, start),
                WeeklyReport.average(d, start, Constants.REPORT_AVERAGE_WEEKS),
                d.weeklyTarget,
                WeeklyReport.streak(d, today),
                start.equals(current),
                first != null && start.isAfter(first),
                start.isBefore(current)));
    }

    /** Bir hafta geri (-1) veya ileri (+1); ilk kaydın haftası ile bu hafta arasında kalır */
    public void moveWeek(int delta) {
        State s = state.getValue();
        LocalDate start = week.getValue();
        if (s == null || start == null) return;
        if ((delta < 0 && !s.canGoBack) || (delta > 0 && !s.canGoForward)) return;
        week.setValue(start.plusWeeks(delta));
    }

    /** Kas grubunu seç; seçili gruba tekrar dokununca seçim kalkar */
    public void selectGroup(int index) {
        Integer current = selectedGroup.getValue();
        selectedGroup.setValue(current != null && current == index ? -1 : index);
    }

    public LiveData<State> getState() {
        return state;
    }

    public LiveData<Integer> getSelectedGroup() {
        return selectedGroup;
    }
}
