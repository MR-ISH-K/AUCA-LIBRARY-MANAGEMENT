package rw.ac.auca.library.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public final class SettingsDtos {

    private SettingsDtos() {
    }

    /** loanDays = borrowing period in days; finePerDay = RWF per overdue day. */
    public record SettingsResponse(int loanDays, long finePerDay) {
    }

    public record SettingsRequest(
            @NotNull @Min(1) @Max(365) Integer loanDays,
            @NotNull @Min(0) @Max(1000000) Long finePerDay) {
    }
}
