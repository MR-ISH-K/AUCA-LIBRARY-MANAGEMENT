package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.FineRepository;
import rw.ac.auca.library.repository.ReturnRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BorrowingServiceGapTest {

    @Mock BorrowingRepository borrowings;
    @Mock BookRepository books;
    @Mock ReturnRecordRepository returnRecords;
    @Mock FineRepository fines;
    @Mock SettingsService settings;
    @Mock NotificationService notifications;
    @Mock ReservationService reservationService;
    @Mock BorrowingMapper mapper;

    private BorrowingService service;
    private final User student = TestData.user(1L, Role.STUDENT);
    private final User admin = TestData.user(3L, Role.ADMIN);
    private final User librarian = TestData.user(2L, Role.LIBRARIAN);

    @BeforeEach
    void setUp() {
        service = new BorrowingService(borrowings, books, returnRecords, fines, settings, notifications,
                reservationService, mapper, TestData.CLOCK);
        when(settings.getFinePerDay()).thenReturn(500L);
        when(borrowings.save(any(Borrowing.class))).thenAnswer(i -> i.getArgument(0));
        when(books.save(any(Book.class))).thenAnswer(i -> i.getArgument(0));
    }

    private Borrowing loan(Book book) {
        Borrowing b = new Borrowing();
        b.setId(7L);
        b.setStudent(student);
        b.setBook(book);
        b.setBorrowDate(LocalDate.of(2026, 3, 1));
        b.setDueDate(LocalDate.of(2026, 3, 15));
        b.setStatus(BorrowingStatus.ACTIVE);
        when(borrowings.findById(7L)).thenReturn(Optional.of(b));
        return b;
    }

    @Test
    @DisplayName("listAll with null status returns all records newest first")
    void listAll_nullStatus_usesAllQuery() {
        Borrowing b = new Borrowing();
        when(borrowings.findAllByOrderByBorrowDateDesc()).thenReturn(List.of(b));

        service.listAll(null);

        verify(borrowings).findAllByOrderByBorrowDateDesc();
        verify(borrowings, never()).findByStatusOrderByDueDateAsc(any());
        verify(mapper).toResponse(b);
    }

    @Test
    @DisplayName("listAll with a status filters by that status")
    void listAll_withStatus_usesStatusQuery() {
        Borrowing b = new Borrowing();
        when(borrowings.findByStatusOrderByDueDateAsc(BorrowingStatus.ACTIVE)).thenReturn(List.of(b));

        service.listAll(BorrowingStatus.ACTIVE);

        verify(borrowings).findByStatusOrderByDueDateAsc(BorrowingStatus.ACTIVE);
        verify(borrowings, never()).findAllByOrderByBorrowDateDesc();
        verify(mapper).toResponse(b);
    }

    @Test
    @DisplayName("getForUser: unknown borrowing id throws ResourceNotFoundException")
    void getForUser_missing_notFound() {
        when(borrowings.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> service.getForUser(99L, student));

        assertEquals("Borrowing record not found", ex.getMessage());
    }

    @Test
    @DisplayName("recordReturn: unknown borrowing id throws ResourceNotFoundException")
    void return_missingBorrowing_notFound() {
        when(borrowings.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> service.recordReturn(99L, null, librarian));

        assertEquals("Borrowing record not found", ex.getMessage());
    }

    @Test
    @DisplayName("recordReturn: missing book row throws ResourceNotFoundException and records nothing")
    void return_missingBook_notFound() {
        Book book = TestData.book(10L, 3, 2);
        loan(book);
        when(books.findByIdForUpdate(10L)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> service.recordReturn(7L, null, librarian));

        assertEquals("Book not found", ex.getMessage());
        verify(returnRecords, never()).save(any());
    }

    @Test
    @DisplayName("recordReturn: an ADMIN actor may record a return")
    void return_adminActor_recorded() {
        Book book = TestData.book(10L, 3, 2);
        Borrowing b = loan(book);
        when(books.findByIdForUpdate(10L)).thenReturn(Optional.of(book));

        service.recordReturn(7L, null, admin);

        assertEquals(BorrowingStatus.RETURNED, b.getStatus());
        assertEquals(3, book.getAvailableCopies());
    }
}
