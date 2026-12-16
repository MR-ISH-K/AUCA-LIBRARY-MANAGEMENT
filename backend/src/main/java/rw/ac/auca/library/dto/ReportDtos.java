package rw.ac.auca.library.dto;

import java.time.LocalDate;
import java.util.List;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record LibraryStats(long totalStudents, long totalLibrarians, long totalBooks, long totalCopies,
                               long availableCopies, long currentlyBorrowed, long pendingRequests,
                               long overdueBooks, long outstandingFines, long totalReservations) {
    }

    public record BorrowingReport(LocalDate from, LocalDate to, long totalBorrowings, long stillActive,
                                  long returned, List<BorrowingDtos.BorrowingResponse> items) {
    }

    public record OverdueReport(LocalDate asOf, long totalOverdue, long totalEstimatedFines,
                                List<BorrowingDtos.BorrowingResponse> items) {
    }

    public record InventoryReport(long totalTitles, long totalCopies, long availableCopies, long borrowedCopies,
                                  List<CatalogDtos.BookResponse> items) {
    }
}
