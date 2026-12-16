package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.dto.BorrowingDtos.BorrowingRequestResponse;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.BorrowingRequest;
import rw.ac.auca.library.entity.RequestStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.BadRequestException;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.BorrowingRequestRepository;
import rw.ac.auca.library.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BorrowingRequestServiceGapTest {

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
    private final User admin = TestData.user(3L, Role.ADMIN);

    @BeforeEach
    void setUp() {
        service = new BorrowingRequestService(requests, borrowings, books, reservations, settings,
                notifications, mapper, TestData.CLOCK);
        when(settings.getLoanDays()).thenReturn(14);
        when(requests.save(any(BorrowingRequest.class))).thenAnswer(i -> i.getArgument(0));
        when(borrowings.save(any(Borrowing.class))).thenAnswer(i -> i.getArgument(0));
        when(books.save(any(Book.class))).thenAnswer(i -> i.getArgument(0));
    }

    private BorrowingRequest pending(Long id, Book book) {
        BorrowingRequest r = new BorrowingRequest();
        r.setId(id);
        r.setStudent(student);
        r.setBook(book);
        r.setStatus(RequestStatus.PENDING);
        return r;
    }

    @Test
    @DisplayName("create: unknown book id throws ResourceNotFoundException")
    void create_missingBook() {
        when(books.findById(10L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.create(student, 10L));
        verify(requests, never()).save(any(BorrowingRequest.class));
    }

    @Test
    @DisplayName("create: inactive (removed) book throws ResourceNotFoundException")
    void create_inactiveBook() {
        Book book = TestData.book(10L, 2, 2);
        book.setActive(false);
        when(books.findById(10L)).thenReturn(Optional.of(book));
        assertThrows(ResourceNotFoundException.class, () -> service.create(student, 10L));
        verify(requests, never()).save(any(BorrowingRequest.class));
    }

    @Test
    @DisplayName("listMine: maps the student's requests to responses")
    void listMine_returnsMappedRequests() {
        BorrowingRequest req = pending(5L, TestData.book(10L, 2, 2));
        when(requests.findByStudentIdOrderByRequestedAtDesc(1L)).thenReturn(List.of(req));
        List<BorrowingRequestResponse> result = service.listMine(student);
        assertEquals(1, result.size());
        assertEquals(5L, result.get(0).id());
        assertEquals(10L, result.get(0).bookId());
    }

    @Test
    @DisplayName("listAll: null status returns all requests")
    void listAll_nullStatus() {
        BorrowingRequest req = pending(5L, TestData.book(10L, 2, 2));
        when(requests.findAllByOrderByRequestedAtDesc()).thenReturn(List.of(req));
        List<BorrowingRequestResponse> result = service.listAll(null);
        assertEquals(1, result.size());
        verify(requests, never()).findByStatusOrderByRequestedAtAsc(any());
    }

    @Test
    @DisplayName("listAll: a status filters the requests by that status")
    void listAll_withStatus() {
        BorrowingRequest req = pending(5L, TestData.book(10L, 2, 2));
        when(requests.findByStatusOrderByRequestedAtAsc(RequestStatus.PENDING)).thenReturn(List.of(req));
        List<BorrowingRequestResponse> result = service.listAll(RequestStatus.PENDING);
        assertEquals(1, result.size());
        assertEquals(RequestStatus.PENDING, result.get(0).status());
        verify(requests, never()).findAllByOrderByRequestedAtDesc();
    }

    @Test
    @DisplayName("approve: unknown request id throws ResourceNotFoundException")
    void approve_unknownRequest() {
        when(requests.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.approve(5L, librarian));
    }

    @Test
    @DisplayName("approve: book missing when locking throws ResourceNotFoundException")
    void approve_bookNotFound() {
        Book book = TestData.book(10L, 1, 1);
        when(requests.findById(5L)).thenReturn(Optional.of(pending(5L, book)));
        when(books.findByIdForUpdate(10L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.approve(5L, librarian));
        verify(borrowings, never()).save(any(Borrowing.class));
    }

    @Test
    @DisplayName("approve: removed (inactive) book throws BadRequestException and keeps stock")
    void approve_inactiveBook() {
        Book book = TestData.book(10L, 1, 1);
        book.setActive(false);
        when(requests.findById(5L)).thenReturn(Optional.of(pending(5L, book)));
        when(books.findByIdForUpdate(10L)).thenReturn(Optional.of(book));
        assertThrows(BadRequestException.class, () -> service.approve(5L, librarian));
        assertEquals(1, book.getAvailableCopies());
        verify(borrowings, never()).save(any(Borrowing.class));
    }

    @Test
    @DisplayName("approve: an administrator may approve a request")
    void approve_adminAllowed() {
        Book book = TestData.book(10L, 3, 3);
        BorrowingRequest req = pending(5L, book);
        when(requests.findById(5L)).thenReturn(Optional.of(req));
        when(books.findByIdForUpdate(10L)).thenReturn(Optional.of(book));
        service.approve(5L, admin);
        assertEquals(RequestStatus.APPROVED, req.getStatus());
        assertEquals(admin, req.getProcessedBy());
        assertEquals(2, book.getAvailableCopies());
    }

    @Test
    @DisplayName("reject: unknown request id throws ResourceNotFoundException")
    void reject_unknownRequest() {
        when(requests.findById(5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.reject(5L, "reason", librarian));
    }

    @Test
    @DisplayName("reject: an already processed request throws ConflictException")
    void reject_notPending() {
        BorrowingRequest req = pending(5L, TestData.book(10L, 1, 1));
        req.setStatus(RequestStatus.APPROVED);
        when(requests.findById(5L)).thenReturn(Optional.of(req));
        assertThrows(ConflictException.class, () -> service.reject(5L, "reason", librarian));
        verify(requests, never()).save(any(BorrowingRequest.class));
    }

    @Test
    @DisplayName("reject: a null reason is stored as null")
    void reject_nullReason() {
        BorrowingRequest req = pending(5L, TestData.book(10L, 2, 2));
        when(requests.findById(5L)).thenReturn(Optional.of(req));
        service.reject(5L, null, librarian);
        assertEquals(RequestStatus.REJECTED, req.getStatus());
        assertNull(req.getRejectionReason());
        verify(notifications).notify(eq(student), eq("Your request for '" + req.getBook().getTitle() + "' was rejected."));
    }

    @Test
    @DisplayName("reject: a blank reason is stored as null")
    void reject_blankReason() {
        BorrowingRequest req = pending(5L, TestData.book(10L, 2, 2));
        when(requests.findById(5L)).thenReturn(Optional.of(req));
        service.reject(5L, "   ", librarian);
        assertNull(req.getRejectionReason());
        verify(notifications).notify(eq(student), anyString());
    }

    @Test
    @DisplayName("reject: the reason is trimmed and included in the notification")
    void reject_reasonTrimmed() {
        BorrowingRequest req = pending(5L, TestData.book(10L, 2, 2));
        when(requests.findById(5L)).thenReturn(Optional.of(req));
        service.reject(5L, "  Too many loans  ", admin);
        assertEquals("Too many loans", req.getRejectionReason());
        verify(notifications).notify(eq(student), eq("Your request for '" + req.getBook().getTitle()
                + "' was rejected. Reason: Too many loans"));
    }
}
