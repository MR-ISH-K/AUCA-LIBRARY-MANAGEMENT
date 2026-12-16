package rw.ac.auca.library.dto;

import rw.ac.auca.library.entity.Reservation;
import rw.ac.auca.library.entity.ReservationStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public final class ReservationDtos {

    private ReservationDtos() {
    }

    public record ReservationCreate(@NotNull Long bookId) {
    }

    public record ReservationResponse(Long id, Long bookId, String bookTitle, int bookAvailableCopies,
                                      Long studentId, String studentName, ReservationStatus status,
                                      LocalDateTime reservedAt) {
        public static ReservationResponse from(Reservation r) {
            return new ReservationResponse(r.getId(), r.getBook().getId(), r.getBook().getTitle(),
                    r.getBook().getAvailableCopies(), r.getStudent().getId(), r.getStudent().getFullName(),
                    r.getStatus(), r.getReservedAt());
        }
    }
}
