package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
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
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.FineRepository;
import rw.ac.auca.library.repository.ReturnRecordRepository;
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
import java.util.List;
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
class BorrowingServiceTest {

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
    private final User librarian = TestData.user(2L, Role.LIBRARIAN);

    @BeforeEach
    void setUp() {
        service = new BorrowingService(borrowings, books, returnRecords, fines, settings, notifications,
                reservationService, mapper, TestData.CLOCK);
        when(settings.getFinePerDay()).thenReturn(500L);
        when(borrowings.save(any(Borrowing.class))).thenAnswer(i -> i.getArgument(0));
        when(books.save(any(Book.class))).thenAnswer(i -> i.getArgument(0));
        when(fines.save(any(Fine.class))).thenAnswer(i -> i.getArgument(0));
    }

    private Borrowing loan(Book book, LocalDate borrowDate, LocalDate dueDate) {
        Borrowing b = new Borrowing();
        b.setId(7L);
        b.setStudent(student);
        b.setBook(book);
        b.setBorrowDate(borrowDate);
        b.setDueDate(dueDate);
        b.setStatus(BorrowingStatus.ACTIVE);
        when(borrowings.findById(7L)).thenReturn(Optional.of(b));
        when(books.findByIdForUpdate(book.getId())).thenReturn(Optional.of(book));
        return b;
    }

    @Test
    @DisplayName("REQ-20/21: on-time return marks RETURNED and increases stock, no fine")
    void return_onTime() {
        Book book = TestData.book(10L, 3, 2);
        Borrowing b = loan(book, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 15)); // today = 10 March

        service.recordReturn(7L, null, librarian);

        assertEquals(BorrowingStatus.RETURNED, b.getStatus());
        assertEquals(TestData.TODAY, b.getReturnDate());
        assertEquals(3, book.getAvailableCopies());
        verify(returnRecords).save(any(ReturnRecord.class));
        verify(fines, never()).save(any(Fine.class));
        verify(reservationService).promoteNext(book);
    }

    @Test
    @DisplayName("REQ-23: late return creates an UNPAID fine = days late x daily rate")
    void return_late_createsFine() {
        Book book = TestData.book(10L, 3, 2);
        loan(book, LocalDate.of(2026, 2, 10), LocalDate.of(2026, 2, 24)); // 14 days late on 10 March

        service.recordReturn(7L, null, librarian);

        ArgumentCaptor<Fine> captor = ArgumentCaptor.forClass(Fine.class);
        verify(fines).save(captor.capture());
        Fine fine = captor.getValue();
        assertEquals(14, fine.getDaysOverdue());
        assertEquals(14 * 500L, fine.getAmount());
        assertEquals(FineStatus.UNPAID, fine.getStatus());
        verify(notifications).notify(eq(student), anyString());
    }

    @Test
    @DisplayName("Rule 8: the fine uses the configured daily rate")
    void return_late_usesConfiguredRate() {
        when(settings.getFinePerDay()).thenReturn(1000L);
        loan(TestData.book(10L, 1, 0), LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 8)); // 2 days late
        service.recordReturn(7L, null, librarian);
        ArgumentCaptor<Fine> captor = ArgumentCaptor.forClass(Fine.class);
        verify(fines).save(captor.capture());
        assertEquals(2000L, captor.getValue().getAmount());
    }

    @Test
    @DisplayName("Boundary: returned exactly on the due date - no fine")
    void return_onDueDate_noFine() {
        loan(TestData.book(10L, 1, 0), LocalDate.of(2026, 2, 24), TestData.TODAY);
        service.recordReturn(7L, null, librarian);
        verify(fines, never()).save(any(Fine.class));
    }

    @Test
    @DisplayName("Rule 6: a book cannot be returned twice")
    void return_twice_rejected() {
        Book book = TestData.book(10L, 3, 3);
        Borrowing b = loan(book, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 15));
        b.setStatus(BorrowingStatus.RETURNED);
        assertThrows(ConflictException.class, () -> service.recordReturn(7L, null, librarian));
        assertEquals(3, book.getAvailableCopies());
        verify(returnRecords, never()).save(any(ReturnRecord.class));
    }

    @Test
    @DisplayName("A return date in the future is rejected")
    void return_futureDate() {
        loan(TestData.book(10L, 1, 0), LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 15));
        assertThrows(BadRequestException.class, () -> service.recordReturn(7L, TestData.TODAY.plusDays(1), librarian));
    }

    @Test
    @DisplayName("A return date before the borrow date is rejected")
    void return_beforeBorrowDate() {
        loan(TestData.book(10L, 1, 0), LocalDate.of(2026, 3, 5), LocalDate.of(2026, 3, 19));
        assertThrows(BadRequestException.class, () -> service.recordReturn(7L, LocalDate.of(2026, 3, 1), librarian));
    }

    @Test
    @DisplayName("A librarian can back-date the return to avoid an unfair fine")
    void return_backdated() {
        Book book = TestData.book(10L, 1, 0);
        loan(book, LocalDate.of(2026, 2, 10), LocalDate.of(2026, 2, 24));
        service.recordReturn(7L, LocalDate.of(2026, 2, 24), librarian);
        verify(fines, never()).save(any(Fine.class));
    }

    @Test
    @DisplayName("Rule 14: a student cannot record returns")
    void return_student_forbidden() {
        assertThrows(ForbiddenException.class, () -> service.recordReturn(7L, null, student));
    }

    @Test
    @DisplayName("Rule 10: a student cannot open another student's borrowing record")
    void getForUser_otherStudent_forbidden() {
        loan(TestData.book(10L, 1, 0), LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 15));
        User other = TestData.user(99L, Role.STUDENT);
        assertThrows(ForbiddenException.class, () -> service.getForUser(7L, other));
    }

    @Test
    @DisplayName("REQ-22: overdue list asks the repository for ACTIVE loans due before today")
    void listOverdue() {
        when(borrowings.findOverdue(BorrowingStatus.ACTIVE, TestData.TODAY)).thenReturn(List.of());
        assertEquals(0, service.listOverdue().size());
        verify(borrowings).findOverdue(BorrowingStatus.ACTIVE, TestData.TODAY);
    }
}
