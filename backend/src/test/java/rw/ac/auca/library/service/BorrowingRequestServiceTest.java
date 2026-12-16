package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.BorrowingRequest;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.RequestStatus;
import rw.ac.auca.library.entity.Reservation;
import rw.ac.auca.library.entity.ReservationStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.BadRequestException;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ForbiddenException;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.BorrowingRequestRepository;
import rw.ac.auca.library.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BorrowingRequestServiceTest {

    @Mock BorrowingRequestRepository requests;
    @Mock BorrowingRepository borrowings;
    @Mock BookRepository books;
    @Mock ReservationRepository reservations;
    @Mock SettingsService settings;
    @Mock NotificationService notifications;
    @Mock BorrowingMapper mapper;

    private BorrowingRequestService service;
    private final User student = TestData.user(1L, Role.STUDENT);
    private final User librarian = TestData.user(2L, Role.LIBRARIAN);

    @BeforeEach
    void setUp() {
        service = new BorrowingRequestService(requests, borrowings, books, reservations, settings,
                notifications, mapper, TestData.CLOCK);
        when(settings.getLoanDays()).thenReturn(14);
        when(requests.save(any(BorrowingRequest.class))).thenAnswer(i -> i.getArgument(0));
        when(borrowings.save(any(Borrowing.class))).thenAnswer(i -> i.getArgument(0));
        when(books.save(any(Book.class))).thenAnswer(i -> i.getArgument(0));
        when(reservations.findFirstByStudentIdAndBookIdAndStatus(any(), any(), any())).thenReturn(Optional.empty());
    }

    private BorrowingRequest pending(Long id, Book book) {
        BorrowingRequest r = new BorrowingRequest();
        r.setId(id);
        r.setStudent(student);
        r.setBook(book);
        r.setStatus(RequestStatus.PENDING);
        return r;
    }

    // ---------------- REQ-15 submit request ----------------

    @Test
    @DisplayName("REQ-15: a student can request an available book (status PENDING)")
    void create_success() {
        Book book = TestData.book(10L, 2, 2);
        when(books.findById(10L)).thenReturn(Optional.of(book));
        var response = service.create(student, 10L);
        assertEquals(RequestStatus.PENDING, response.status());
        // requesting does NOT reduce stock - only approval does
        assertEquals(2, book.getAvailableCopies());
    }

    @Test
    @DisplayName("Rule 1: librarians cannot submit borrowing requests")
    void create_nonStudent_forbidden() {
        assertThrows(ForbiddenException.class, () -> service.create(librarian, 10L));
    }

    @Test
    @DisplayName("Rule 3: no copies available - request is refused")
    void create_noCopies() {
        when(books.findById(10L)).thenReturn(Optional.of(TestData.book(10L, 1, 0)));
        assertThrows(BadRequestException.class, () -> service.create(student, 10L));
        verify(requests, never()).save(any(BorrowingRequest.class));
    }

    @Test
    @DisplayName("A second pending request for the same book is refused")
    void create_duplicatePending() {
        when(books.findById(10L)).thenReturn(Optional.of(TestData.book(10L, 2, 2)));
        when(requests.existsByStudentIdAndBookIdAndStatus(1L, 10L, RequestStatus.PENDING)).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.create(student, 10L));
    }

    @Test
    @DisplayName("A student already borrowing the book cannot request it again")
    void create_alreadyBorrowing() {
        when(books.findById(10L)).thenReturn(Optional.of(TestData.book(10L, 2, 1)));
        when(borrowings.existsByStudentIdAndBookIdAndStatus(1L, 10L, BorrowingStatus.ACTIVE)).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.create(student, 10L));
    }

    @Test
    @DisplayName("Requesting a book you had a READY reservation for marks the reservation FULFILLED")
    void create_fulfilsReadyReservation() {
        Book book = TestData.book(10L, 1, 1);
        when(books.findById(10L)).thenReturn(Optional.of(book));
        Reservation reservation = new Reservation();
        reservation.setStatus(ReservationStatus.READY);
        when(reservations.findFirstByStudentIdAndBookIdAndStatus(1L, 10L, ReservationStatus.READY))
                .thenReturn(Optional.of(reservation));
        service.create(student, 10L);
        assertEquals(ReservationStatus.FULFILLED, reservation.getStatus());
    }

    // ---------------- REQ-16 + REQ-18 approve ----------------

    @Test
    @DisplayName("REQ-16/18: approve reduces stock and sets due date = today + loan days")
    void approve_success() {
        Book book = TestData.book(10L, 3, 3);
        BorrowingRequest req = pending(5L, book);
        when(requests.findById(5L)).thenReturn(Optional.of(req));
        when(books.findByIdForUpdate(10L)).thenReturn(Optional.of(book));

        service.approve(5L, librarian);

        assertEquals(2, book.getAvailableCopies());
        ArgumentCaptor<Borrowing> captor = ArgumentCaptor.forClass(Borrowing.class);
        verify(borrowings).save(captor.capture());
        Borrowing loan = captor.getValue();
        assertEquals(TestData.TODAY, loan.getBorrowDate());
        assertEquals(LocalDate.of(2026, 3, 24), loan.getDueDate());
        assertEquals(BorrowingStatus.ACTIVE, loan.getStatus());
        assertEquals(RequestStatus.APPROVED, req.getStatus());
        assertNotNull(req.getProcessedAt());
        verify(notifications).notify(eq(student), anyString());
    }

    @Test
    @DisplayName("REQ-18: the loan period is configurable (7 days)")
    void approve_usesConfiguredLoanDays() {
        when(settings.getLoanDays()).thenReturn(7);
        Book book = TestData.book(10L, 1, 1);
        BorrowingRequest req = pending(5L, book);
        when(requests.findById(5L)).thenReturn(Optional.of(req));
        when(books.findByIdForUpdate(10L)).thenReturn(Optional.of(book));

        service.approve(5L, librarian);

        ArgumentCaptor<Borrowing> captor = ArgumentCaptor.forClass(Borrowing.class);
        verify(borrowings).save(captor.capture());
        assertEquals(LocalDate.of(2026, 3, 17), captor.getValue().getDueDate());
    }

    @Test
    @DisplayName("Rule 3/4: approval fails when the last copy was already taken")
    void approve_noCopiesLeft() {
        Book book = TestData.book(10L, 1, 0);
        when(requests.findById(5L)).thenReturn(Optional.of(pending(5L, book)));
        when(books.findByIdForUpdate(10L)).thenReturn(Optional.of(book));
        assertThrows(BadRequestException.class, () -> service.approve(5L, librarian));
        verify(borrowings, never()).save(any(Borrowing.class));
    }

    @Test
    @DisplayName("An already processed request cannot be approved again")
    void approve_notPending() {
        BorrowingRequest req = pending(5L, TestData.book(10L, 1, 1));
        req.setStatus(RequestStatus.REJECTED);
        when(requests.findById(5L)).thenReturn(Optional.of(req));
        assertThrows(ConflictException.class, () -> service.approve(5L, librarian));
    }

    @Test
    @DisplayName("Rule 2: a student cannot approve requests")
    void approve_student_forbidden() {
        assertThrows(ForbiddenException.class, () -> service.approve(5L, student));
    }

    // ---------------- REQ-17 reject ----------------

    @Test
    @DisplayName("REQ-17: reject keeps stock unchanged and stores the reason")
    void reject_success() {
        Book book = TestData.book(10L, 2, 2);
        BorrowingRequest req = pending(5L, book);
        when(requests.findById(5L)).thenReturn(Optional.of(req));

        service.reject(5L, "Too many open loans", librarian);

        assertEquals(RequestStatus.REJECTED, req.getStatus());
        assertEquals("Too many open loans", req.getRejectionReason());
        assertEquals(2, book.getAvailableCopies());
        verify(borrowings, never()).save(any(Borrowing.class));
    }

    @Test
    @DisplayName("A student cannot reject requests")
    void reject_student_forbidden() {
        assertThrows(ForbiddenException.class, () -> service.reject(5L, null, student));
    }
}
