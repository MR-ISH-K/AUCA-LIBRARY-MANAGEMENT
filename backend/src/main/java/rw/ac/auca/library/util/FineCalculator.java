package rw.ac.auca.library.util;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Pure calculation logic for overdue fines (easy to unit test). */
public final class FineCalculator {

    private FineCalculator() {
    }

    /** Number of days the book was returned after the due date (0 if on time or early). */
    public static long daysOverdue(LocalDate dueDate, LocalDate returnDate) {
        if (returnDate.isAfter(dueDate)) {
            return ChronoUnit.DAYS.between(dueDate, returnDate);
        }
        return 0;
    }

    /** Fine in RWF = overdue days x daily rate. Zero when the book is not late. */
    public static long calculate(LocalDate dueDate, LocalDate returnDate, long ratePerDay) {
        return daysOverdue(dueDate, returnDate) * ratePerDay;
    }
}
