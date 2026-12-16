package rw.ac.auca.library.dto;

import rw.ac.auca.library.entity.FineStatus;

import java.time.LocalDateTime;

public final class FineDtos {

    private FineDtos() {
    }

    public record FineResponse(Long id, Long borrowingId, String bookTitle, Long studentId, String studentName,
                               String studentNumber, long amount, int daysOverdue, FineStatus status,
                               LocalDateTime createdAt, LocalDateTime paidAt) {
    }
}
