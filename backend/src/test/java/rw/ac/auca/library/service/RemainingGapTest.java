package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.dto.BorrowingDtos.BorrowingResponse;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.BorrowingRequestRepository;
import rw.ac.auca.library.repository.FineRepository;
import rw.ac.auca.library.repository.ReservationRepository;
import rw.ac.auca.library.util.FineCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Closes the last five NOT COVERED cells of Appendix I. */
class RemainingGapTest {

    private final LocalDate due = LocalDate.of(2026, 3, 10);

    @Test
    @DisplayName("FineCalculator: returned the day before the due date, no fine")
    void fine_dayBeforeDue() {
        assertEquals(0, FineCalculator.daysOverdue(due, due.minusDays(1)));
        assertEquals(0, FineCalculator.calculate(due, due.minusDays(1), 500));
    }

    @Test
    @DisplayName("FineCalculator: zero daily rate gives zero fine even when late")
    void fine_zeroRate() {
        assertEquals(5, FineCalculator.daysOverdue(due, due.plusDays(5)));
        assertEquals(0, FineCalculator.calculate(due, due.plusDays(5), 0));
    }

    @Test
    @DisplayName("FineCalculator: null dates raise NullPointerException")
    void fine_nullArguments() {
        assertThrows(NullPointerException.class, () -> FineCalculator.daysOverdue(null, due));
        assertThrows(NullPointerException.class, () -> FineCalculator.daysOverdue(due, null));
        assertThrows(NullPointerException.class, () -> FineCalculator.calculate(null, due, 100));
    }

    @Test
    @DisplayName("listMine: student with no requests gets an empty list")
    void listMine_empty() {
        BorrowingRequestRepository requests = mock(BorrowingRequestRepository.class);
        User student = TestData.user(1L, Role.STUDENT);
        when(requests.findByStudentIdOrderByRequestedAtDesc(1L)).thenReturn(List.of());
        BorrowingRequestService service = new BorrowingRequestService(requests,
                mock(BorrowingRepository.class), mock(BookRepository.class), mock(ReservationRepository.class),
                mock(SettingsService.class), mock(NotificationService.class), mock(BorrowingMapper.class),
                TestData.CLOCK);
        assertTrue(service.listMine(student).isEmpty());
    }

    @Test
    @DisplayName("BorrowingMapper: unsaved borrowing (null id) has no fine and the repository is not asked")
    void mapper_nullId() {
        FineRepository fines = mock(FineRepository.class);
        SettingsService settings = mock(SettingsService.class);
        BorrowingMapper mapper = new BorrowingMapper(fines, settings, TestData.CLOCK);
        Book book = TestData.book(10L, 1, 1);
        User student = TestData.user(1L, Role.STUDENT);
        Borrowing b = new Borrowing();
        b.setBook(book);
        b.setStudent(student);
        b.setBorrowDate(TestData.TODAY);
        b.setDueDate(TestData.TODAY.plusDays(14));
        b.setStatus(BorrowingStatus.ACTIVE);

        BorrowingResponse r = mapper.toResponse(b);

        assertNull(r.id());
        assertNull(r.fineId());
        verify(fines, never()).findByBorrowingId(anyLong());
    }
}
