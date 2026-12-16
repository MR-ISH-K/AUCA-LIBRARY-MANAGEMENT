package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.BorrowingDtos.BorrowingResponse;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.Fine;
import rw.ac.auca.library.entity.FineStatus;
import rw.ac.auca.library.entity.ReturnRecord;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.BadRequestException;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ForbiddenException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.FineRepository;
import rw.ac.auca.library.repository.ReturnRecordRepository;
import rw.ac.auca.library.util.FineCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Borrowing records, returns and fines (REQ-19 to REQ-23). */
@Service
public class BorrowingService {

    private final BorrowingRepository borrowings;
    private final BookRepository books;
    private final ReturnRecordRepository returnRecords;
    private final FineRepository fines;
    private final SettingsService settings;
    private final NotificationService notifications;
    private final ReservationService reservationService;
    private final BorrowingMapper mapper;
    private final Clock clock;

    public BorrowingService(BorrowingRepository borrowings, BookRepository books,
                            ReturnRecordRepository returnRecords, FineRepository fines,
                            SettingsService settings, NotificationService notifications,
                            ReservationService reservationService, BorrowingMapper mapper, Clock clock) {
        this.borrowings = borrowings;
        this.books = books;
        this.returnRecords = returnRecords;
        this.fines = fines;
        this.settings = settings;
        this.notifications = notifications;
        this.reservationService = reservationService;
        this.mapper = mapper;
        this.clock = clock;
    }

    /** REQ-05 / REQ-19: a student's own borrowing history (current and past). */
    @Transactional(readOnly = true)
    public List<BorrowingResponse> listMine(User student) {
        return borrowings.findByStudentIdOrderByBorrowDateDesc(student.getId()).stream()
                .map(mapper::toResponse).toList();
    }

    /** Librarian view. status = null means all borrowing records. */
    @Transactional(readOnly = true)
    public List<BorrowingResponse> listAll(BorrowingStatus status) {
        List<Borrowing> list = status == null
                ? borrowings.findAllByOrderByBorrowDateDesc()
                : borrowings.findByStatusOrderByDueDateAsc(status);
        return list.stream().map(mapper::toResponse).toList();
    }

    /** REQ-22: active loans that have passed their due date. */
    @Transactional(readOnly = true)
    public List<BorrowingResponse> listOverdue() {
        return borrowings.findOverdue(BorrowingStatus.ACTIVE, LocalDate.now(clock)).stream()
                .map(mapper::toResponse).toList();
    }

    /** A student may only open their own record; staff may open any. */
    @Transactional(readOnly = true)
    public BorrowingResponse getForUser(Long id, User viewer) {
        Borrowing b = borrowings.findById(id).orElseThrow(() -> new ResourceNotFoundException("Borrowing record not found"));
        if (viewer.getRole() == Role.STUDENT && !b.getStudent().getId().equals(viewer.getId())) {
            throw new ForbiddenException("You can only view your own borrowing records.");
        }
        return mapper.toResponse(b);
    }

    /**
     * REQ-20, REQ-21, REQ-23: record a return. One transaction updates the loan, the stock and the fine,
     * and then tells the next student in the reservation queue.
     */
    @Transactional
    public BorrowingResponse recordReturn(Long borrowingId, LocalDate requestedReturnDate, User actor) {
        if (actor.getRole() != Role.LIBRARIAN && actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only librarians or administrators can record returns.");
        }
        Borrowing borrowing = borrowings.findById(borrowingId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowing record not found"));
        if (borrowing.getStatus() == BorrowingStatus.RETURNED) {
            throw new ConflictException("This book has already been returned.");
        }
        LocalDate today = LocalDate.now(clock);
        LocalDate returnDate = requestedReturnDate == null ? today : requestedReturnDate;
        if (returnDate.isAfter(today)) {
            throw new BadRequestException("The return date cannot be in the future.");
        }
        if (returnDate.isBefore(borrowing.getBorrowDate())) {
            throw new BadRequestException("The return date cannot be before the borrow date.");
        }

        // Stock goes back up (row is locked while we change it).
        Book book = books.findByIdForUpdate(borrowing.getBook().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Book not found"));
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        books.save(book);

        long daysOverdue = FineCalculator.daysOverdue(borrowing.getDueDate(), returnDate);

        ReturnRecord record = new ReturnRecord();
        record.setBorrowing(borrowing);
        record.setReturnDate(returnDate);
        record.setReceivedBy(actor);
        record.setDaysOverdue((int) daysOverdue);
        returnRecords.save(record);

        borrowing.setReturnDate(returnDate);
        borrowing.setStatus(BorrowingStatus.RETURNED);
        Borrowing saved = borrowings.save(borrowing);

        if (daysOverdue > 0) {
            Fine fine = new Fine();
            fine.setBorrowing(saved);
            fine.setDaysOverdue((int) daysOverdue);
            fine.setAmount(FineCalculator.calculate(saved.getDueDate(), returnDate, settings.getFinePerDay()));
            fine.setStatus(FineStatus.UNPAID);
            fine.setCreatedAt(LocalDateTime.now(clock));
            fines.save(fine);
            notifications.notify(saved.getStudent(), "'" + book.getTitle() + "' was returned " + daysOverdue
                    + " day(s) late. A fine of " + fine.getAmount() + " RWF has been recorded.");
        }

        reservationService.promoteNext(book);
        return mapper.toResponse(saved);
    }
}
