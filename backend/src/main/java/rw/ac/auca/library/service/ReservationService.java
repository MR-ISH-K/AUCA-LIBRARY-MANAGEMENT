package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.ReservationDtos.ReservationResponse;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.Reservation;
import rw.ac.auca.library.entity.ReservationStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.BadRequestException;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ForbiddenException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Reservations and the waiting queue (REQ-25 to REQ-28). */
@Service
public class ReservationService {

    private static final List<ReservationStatus> ACTIVE = List.of(ReservationStatus.WAITING, ReservationStatus.READY);

    private final ReservationRepository reservations;
    private final BookRepository books;
    private final BorrowingRepository borrowings;
    private final NotificationService notifications;
    private final Clock clock;

    public ReservationService(ReservationRepository reservations, BookRepository books,
                              BorrowingRepository borrowings, NotificationService notifications, Clock clock) {
        this.reservations = reservations;
        this.books = books;
        this.borrowings = borrowings;
        this.notifications = notifications;
        this.clock = clock;
    }

    /** REQ-25: reserve a book that has no available copies. */
    @Transactional
    public ReservationResponse create(User student, Long bookId) {
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Only students can reserve books.");
        }
        Book book = books.findById(bookId).filter(Book::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found"));
        if (book.getAvailableCopies() > 0) {
            throw new BadRequestException("This book is available right now. Please request to borrow it instead.");
        }
        if (borrowings.existsByStudentIdAndBookIdAndStatus(student.getId(), bookId, BorrowingStatus.ACTIVE)) {
            throw new ConflictException("You are already borrowing this book.");
        }
        if (reservations.existsByStudentIdAndBookIdAndStatusIn(student.getId(), bookId, ACTIVE)) {
            throw new ConflictException("You already have an active reservation for this book.");
        }
        Reservation r = new Reservation();
        r.setStudent(student);
        r.setBook(book);
        r.setStatus(ReservationStatus.WAITING);
        r.setReservedAt(LocalDateTime.now(clock));
        return ReservationResponse.from(reservations.save(r));
    }

    /** REQ-27 */
    @Transactional(readOnly = true)
    public List<ReservationResponse> listMine(User student) {
        return reservations.findByStudentIdOrderByReservedAtDesc(student.getId()).stream()
                .map(ReservationResponse::from).toList();
    }

    /** Librarian view of every reservation. */
    @Transactional(readOnly = true)
    public List<ReservationResponse> listAll() {
        return reservations.findAllByOrderByReservedAtDesc().stream().map(ReservationResponse::from).toList();
    }

    /** REQ-26: students can cancel only their OWN reservations. */
    @Transactional
    public ReservationResponse cancel(Long reservationId, User actor) {
        Reservation r = reservations.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
        if (!r.getStudent().getId().equals(actor.getId())) {
            throw new ForbiddenException("You can only cancel your own reservations.");
        }
        if (!ACTIVE.contains(r.getStatus())) {
            throw new BadRequestException("This reservation is already " + r.getStatus().name().toLowerCase() + ".");
        }
        boolean wasReady = r.getStatus() == ReservationStatus.READY;
        r.setStatus(ReservationStatus.CANCELLED);
        Reservation saved = reservations.save(r);
        if (wasReady) {
            // The copy that was waiting for this student is free again: tell the next student.
            promoteNext(r.getBook());
        }
        return ReservationResponse.from(saved);
    }

    /**
     * REQ-28: when copies are free, the oldest WAITING reservation becomes READY and the student is notified.
     * A copy is "used up" by every reservation that is already READY, so we only promote when there is room.
     */
    @Transactional
    public void promoteNext(Book book) {
        long ready = reservations.countByBookIdAndStatus(book.getId(), ReservationStatus.READY);
        if (book.getAvailableCopies() <= ready) {
            return;
        }
        reservations.findFirstByBookIdAndStatusOrderByReservedAtAsc(book.getId(), ReservationStatus.WAITING)
                .ifPresent(next -> {
                    next.setStatus(ReservationStatus.READY);
                    reservations.save(next);
                    notifications.notify(next.getStudent(), "Good news! '" + book.getTitle()
                            + "' is now available. Please request to borrow it soon.");
                });
    }
}
