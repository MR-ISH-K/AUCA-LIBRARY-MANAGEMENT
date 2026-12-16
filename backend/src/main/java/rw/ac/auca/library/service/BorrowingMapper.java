package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.BorrowingDtos.BorrowingResponse;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.Fine;
import rw.ac.auca.library.repository.FineRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Converts a Borrowing to its response, including overdue days and the estimated fine (REQ-22). */
@Component
public class BorrowingMapper {

    private final FineRepository fines;
    private final SettingsService settings;
    private final Clock clock;

    public BorrowingMapper(FineRepository fines, SettingsService settings, Clock clock) {
        this.fines = fines;
        this.settings = settings;
        this.clock = clock;
    }

    public BorrowingResponse toResponse(Borrowing b) {
        LocalDate today = LocalDate.now(clock);
        boolean overdue = b.getStatus() == BorrowingStatus.ACTIVE && today.isAfter(b.getDueDate());
        long days = overdue ? ChronoUnit.DAYS.between(b.getDueDate(), today) : 0;
        long estimated = overdue ? days * settings.getFinePerDay() : 0;
        Fine fine = b.getId() == null ? null : fines.findByBorrowingId(b.getId()).orElse(null);
        return new BorrowingResponse(b.getId(), b.getBook().getId(), b.getBook().getTitle(), b.getBook().getAuthor(),
                b.getStudent().getId(), b.getStudent().getFullName(), b.getStudent().getStudentNumber(),
                b.getBorrowDate(), b.getDueDate(), b.getReturnDate(), b.getStatus(), overdue, days, estimated,
                fine == null ? null : fine.getId(),
                fine == null ? null : fine.getAmount(),
                fine == null ? null : fine.getStatus());
    }
}
