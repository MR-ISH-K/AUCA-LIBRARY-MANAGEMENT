package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.SettingsDtos.SettingsResponse;
import rw.ac.auca.library.entity.AppSetting;
import rw.ac.auca.library.repository.AppSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads and changes the loan period and the fine per overdue day (set by the administrator). */
@Service
public class SettingsService {

    public static final String LOAN_DAYS = "loan_days";
    public static final String FINE_PER_DAY = "fine_per_day";
    public static final int DEFAULT_LOAN_DAYS = 14;
    public static final long DEFAULT_FINE_PER_DAY = 500;

    private final AppSettingRepository settings;

    public SettingsService(AppSettingRepository settings) {
        this.settings = settings;
    }

    public int getLoanDays() {
        return settings.findById(LOAN_DAYS)
                .map(s -> Integer.parseInt(s.getSettingValue()))
                .orElse(DEFAULT_LOAN_DAYS);
    }

    /** Fine per overdue day, in RWF. */
    public long getFinePerDay() {
        return settings.findById(FINE_PER_DAY)
                .map(s -> Long.parseLong(s.getSettingValue()))
                .orElse(DEFAULT_FINE_PER_DAY);
    }

    public SettingsResponse get() {
        return new SettingsResponse(getLoanDays(), getFinePerDay());
    }

    @Transactional
    public SettingsResponse update(int loanDays, long finePerDay) {
        settings.save(new AppSetting(LOAN_DAYS, String.valueOf(loanDays)));
        settings.save(new AppSetting(FINE_PER_DAY, String.valueOf(finePerDay)));
        return new SettingsResponse(loanDays, finePerDay);
    }
}
