package rw.ac.auca.library.dto;

import rw.ac.auca.library.entity.BorrowingRequest;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.FineStatus;
import rw.ac.auca.library.entity.RequestStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class BorrowingDtos {

    private BorrowingDtos() {
    }

    public record BorrowRequestCreate(@NotNull Long bookId) {
    }

    public record RejectRequest(@Size(max = 500) String reason) {
    }

    /** returnDate is optional: when missing, today's date is used. */
    public record ReturnRequest(LocalDate returnDate) {
    }

    public record BorrowingRequestResponse(Long id, Long bookId, String bookTitle, int bookAvailableCopies,
                                           Long studentId, String studentName, String studentNumber,
                                           RequestStatus status, LocalDateTime requestedAt, LocalDateTime processedAt,
                                           String processedByName, String rejectionReason) {
        public static BorrowingRequestResponse from(BorrowingRequest r) {
            return new BorrowingRequestResponse(r.getId(), r.getBook().getId(), r.getBook().getTitle(),
                    r.getBook().getAvailableCopies(), r.getStudent().getId(), r.getStudent().getFullName(),
                    r.getStudent().getStudentNumber(), r.getStatus(), r.getRequestedAt(), r.getProcessedAt(),
                    r.getProcessedBy() == null ? null : r.getProcessedBy().getFullName(), r.getRejectionReason());
        }
    }

    public record BorrowingResponse(Long id, Long bookId, String bookTitle, String bookAuthor,
                                    Long studentId, String studentName, String studentNumber,
                                    LocalDate borrowDate, LocalDate dueDate, LocalDate returnDate,
                                    BorrowingStatus status, boolean overdue, long daysOverdue, long estimatedFine,
                                    Long fineId, Long fineAmount, FineStatus fineStatus) {
    }
}
