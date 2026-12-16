package rw.ac.auca.library.service;

import rw.ac.auca.library.util.FineCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** White-box style tests for the pure fine calculation (REQ-23). */
class FineCalculatorTest {

    private final LocalDate due = LocalDate.of(2026, 3, 10);

    @Test
    @DisplayName("Returned on the due date: no fine")
    void onDueDate_noFine() {
        assertEquals(0, FineCalculator.calculate(due, due, 500));
    }

    @Test
    @DisplayName("Returned before the due date: no fine")
    void beforeDueDate_noFine() {
        assertEquals(0, FineCalculator.calculate(due, due.minusDays(3), 500));
    }

    @Test
    @DisplayName("One day late: one day of fine")
    void oneDayLate() {
        assertEquals(500, FineCalculator.calculate(due, due.plusDays(1), 500));
    }

    @Test
    @DisplayName("Ten days late with a custom rate")
    void tenDaysLate_customRate() {
        assertEquals(10 * 200, FineCalculator.calculate(due, due.plusDays(10), 200));
    }

    @Test
    @DisplayName("Days overdue is zero when not late")
    void daysOverdue_zeroWhenNotLate() {
        assertEquals(0, FineCalculator.daysOverdue(due, due));
        assertEquals(4, FineCalculator.daysOverdue(due, due.plusDays(4)));
    }
}
