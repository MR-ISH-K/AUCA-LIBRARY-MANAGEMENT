package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.Reservation;
import rw.ac.auca.library.entity.ReservationStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.BadRequestException;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ForbiddenException;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collection;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReservationServiceTest {

    @Mock ReservationRepository reservations;
    @Mock BookRepository books;
    @Mock BorrowingRepository borrowings;
    @Mock NotificationService notifications;
    private ReservationService service;
    private final User student = TestData.user(1L, Role.STUDENT);
    private final User other = TestData.user(2L, Role.STUDENT);

    @BeforeEach
    void setUp() {
        service = new ReservationService(reservations, books, borrowings, notifications, TestData.CLOCK);
        when(reservations.save(any(Reservation.class))).thenAnswer(i -> i.getArgument(0));
    }

    private Reservation reservation(Long id, User owner, Book book, ReservationStatus status) {
        Reservation r = new Reservation();
        r.setId(id);
        r.setStudent(owner);
        r.setBook(book);
        r.setStatus(status);
        when(reservations.findById(id)).thenReturn(Optional.of(r));
        return r;
    }

    @Test
    @DisplayName("REQ-25: reserve an unavailable book (status WAITING)")
    void create_success() {
        when(books.findById(10L)).thenReturn(Optional.of(TestData.book(10L, 1, 0)));
        var response = service.create(student, 10L);
        assertEquals(ReservationStatus.WAITING, response.status());
        assertEquals(1L, response.studentId());
    }

    @Test
    @DisplayName("REQ-25: an available book cannot be reserved")
    void create_bookAvailable() {
        when(books.findById(10L)).thenReturn(Optional.of(TestData.book(10L, 2, 1)));
        assertThrows(BadRequestException.class, () -> service.create(student, 10L));
    }

    @Test
    @DisplayName("Duplicate active reservation is refused")
    void create_duplicate() {
        when(books.findById(10L)).thenReturn(Optional.of(TestData.book(10L, 1, 0)));
        when(reservations.existsByStudentIdAndBookIdAndStatusIn(eq(1L), eq(10L), any(Collection.class))).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.create(student, 10L));
    }

    @Test
    @DisplayName("A student who already borrows the book cannot reserve it")
    void create_alreadyBorrowing() {
        when(books.findById(10L)).thenReturn(Optional.of(TestData.book(10L, 1, 0)));
        when(borrowings.existsByStudentIdAndBookIdAndStatus(1L, 10L, BorrowingStatus.ACTIVE)).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.create(student, 10L));
    }

    @Test
    @DisplayName("Librarians cannot reserve books")
    void create_nonStudent() {
        assertThrows(ForbiddenException.class, () -> service.create(TestData.user(5L, Role.LIBRARIAN), 10L));
    }

    @Test
    @DisplayName("REQ-26 / Rule 9: students can cancel their own reservation")
    void cancel_own() {
        Reservation r = reservation(4L, student, TestData.book(10L, 1, 0), ReservationStatus.WAITING);
        service.cancel(4L, student);
        assertEquals(ReservationStatus.CANCELLED, r.getStatus());
    }

    @Test
    @DisplayName("Rule 10: a student cannot cancel someone else's reservation")
    void cancel_otherStudent() {
        Reservation r = reservation(4L, student, TestData.book(10L, 1, 0), ReservationStatus.WAITING);
        assertThrows(ForbiddenException.class, () -> service.cancel(4L, other));
        assertEquals(ReservationStatus.WAITING, r.getStatus());
    }

    @Test
    @DisplayName("An already cancelled reservation cannot be cancelled again")
    void cancel_twice() {
        reservation(4L, student, TestData.book(10L, 1, 0), ReservationStatus.CANCELLED);
        assertThrows(BadRequestException.class, () -> service.cancel(4L, student));
    }

    @Test
    @DisplayName("REQ-28: when a copy is free, the OLDEST waiting reservation becomes READY and is notified")
    void promoteNext_notifiesOldest() {
        Book book = TestData.book(10L, 1, 1);
        Reservation oldest = new Reservation();
        oldest.setStudent(student);
        oldest.setBook(book);
        oldest.setStatus(ReservationStatus.WAITING);
        when(reservations.countByBookIdAndStatus(10L, ReservationStatus.READY)).thenReturn(0L);
        when(reservations.findFirstByBookIdAndStatusOrderByReservedAtAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(oldest));

        service.promoteNext(book);

        assertEquals(ReservationStatus.READY, oldest.getStatus());
        verify(notifications).notify(eq(student), anyString());
    }

    @Test
    @DisplayName("REQ-28: no one is promoted when the free copy is already held for a READY reservation")
    void promoteNext_noRoom() {
        Book book = TestData.book(10L, 1, 1);
        when(reservations.countByBookIdAndStatus(10L, ReservationStatus.READY)).thenReturn(1L);
        service.promoteNext(book);
        verify(notifications, never()).notify(any(User.class), anyString());
    }

    @Test
    @DisplayName("REQ-28: nothing happens when nobody is waiting")
    void promoteNext_emptyQueue() {
        Book book = TestData.book(10L, 1, 1);
        when(reservations.countByBookIdAndStatus(10L, ReservationStatus.READY)).thenReturn(0L);
        when(reservations.findFirstByBookIdAndStatusOrderByReservedAtAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.empty());
        service.promoteNext(book);
        verify(notifications, never()).notify(any(User.class), anyString());
    }
}
