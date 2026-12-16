package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Reservation;
import rw.ac.auca.library.entity.ReservationStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.ResourceNotFoundException;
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

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReservationServiceGapTest {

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

    @Test
    @DisplayName("D2: reserving an unknown book throws ResourceNotFoundException")
    void create_bookNotFound() {
        when(books.findById(99L)).thenReturn(Optional.empty());
        var ex = assertThrows(ResourceNotFoundException.class, () -> service.create(student, 99L));
        assertEquals("Book not found", ex.getMessage());
    }

    @Test
    @DisplayName("D3: reserving an inactive book throws ResourceNotFoundException")
    void create_inactiveBook() {
        Book book = TestData.book(10L, 1, 0);
        book.setActive(false);
        when(books.findById(10L)).thenReturn(Optional.of(book));
        assertThrows(ResourceNotFoundException.class, () -> service.create(student, 10L));
    }

    @Test
    @DisplayName("D7: cancelling an unknown reservation throws ResourceNotFoundException")
    void cancel_notFound() {
        when(reservations.findById(77L)).thenReturn(Optional.empty());
        var ex = assertThrows(ResourceNotFoundException.class, () -> service.cancel(77L, student));
        assertEquals("Reservation not found", ex.getMessage());
    }

    @Test
    @DisplayName("D10/D11: cancelling a READY reservation cancels it and promotes the next waiting student")
    void cancel_ready_promotesNext() {
        Book book = TestData.book(10L, 1, 1);
        Reservation ready = new Reservation();
        ready.setId(5L);
        ready.setStudent(student);
        ready.setBook(book);
        ready.setStatus(ReservationStatus.READY);
        when(reservations.findById(5L)).thenReturn(Optional.of(ready));
        Reservation waiting = new Reservation();
        waiting.setId(6L);
        waiting.setStudent(other);
        waiting.setBook(book);
        waiting.setStatus(ReservationStatus.WAITING);
        when(reservations.countByBookIdAndStatus(10L, ReservationStatus.READY)).thenReturn(0L);
        when(reservations.findFirstByBookIdAndStatusOrderByReservedAtAsc(10L, ReservationStatus.WAITING))
                .thenReturn(Optional.of(waiting));

        var response = service.cancel(5L, student);

        assertEquals(ReservationStatus.CANCELLED, response.status());
        assertEquals(ReservationStatus.READY, waiting.getStatus());
        verify(notifications).notify(any(User.class), anyString());
    }
}
