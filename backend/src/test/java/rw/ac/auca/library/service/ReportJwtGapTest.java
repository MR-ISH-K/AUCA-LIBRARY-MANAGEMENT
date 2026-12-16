package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.dto.BorrowingDtos.BorrowingResponse;
import rw.ac.auca.library.dto.ReportDtos.BorrowingReport;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.BorrowingRequestRepository;
import rw.ac.auca.library.repository.FineRepository;
import rw.ac.auca.library.repository.ReservationRepository;
import rw.ac.auca.library.repository.UserRepository;
import rw.ac.auca.library.security.JwtService;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReportJwtGapTest {

    @Mock UserRepository users;
    @Mock BookRepository books;
    @Mock BorrowingRepository borrowings;
    @Mock BorrowingRequestRepository requests;
    @Mock FineRepository fines;
    @Mock ReservationRepository reservations;
    @Mock BorrowingMapper mapper;
    @Mock Borrowing activeLoan;
    @Mock Borrowing returnedLoan;
    private ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService(users, books, borrowings, requests, fines, reservations, mapper, TestData.CLOCK);
    }

    private static BorrowingResponse response(BorrowingStatus status) {
        return new BorrowingResponse(1L, 1L, "Title", "Author", 1L, "Student", "S1",
                TestData.TODAY, TestData.TODAY.plusDays(14), null, status, false, 0, 0, null, null, null);
    }

    @Test
    @DisplayName("REQ-29: borrowing report counts ACTIVE and returned loans separately")
    void borrowingReport_countsActiveAndReturned() {
        when(borrowings.findByBorrowDateBetweenOrderByBorrowDateDesc(LocalDate.of(1970, 1, 1), LocalDate.of(9999, 12, 31)))
                .thenReturn(List.of(activeLoan, returnedLoan));
        when(mapper.toResponse(activeLoan)).thenReturn(response(BorrowingStatus.ACTIVE));
        when(mapper.toResponse(returnedLoan)).thenReturn(response(BorrowingStatus.RETURNED));

        BorrowingReport report = service.borrowingReport(null, null);

        assertEquals(2, report.totalBorrowings());
        assertEquals(1, report.stillActive());
        assertEquals(1, report.returned());
    }

    @Test
    @DisplayName("REQ-29: only 'from' given, 'to' defaults to the far future")
    void borrowingReport_onlyFrom() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        when(borrowings.findByBorrowDateBetweenOrderByBorrowDateDesc(from, LocalDate.of(9999, 12, 31)))
                .thenReturn(List.of());
        service.borrowingReport(from, null);
        verify(borrowings).findByBorrowDateBetweenOrderByBorrowDateDesc(from, LocalDate.of(9999, 12, 31));
    }

    @Test
    @DisplayName("REQ-29: only 'to' given, 'from' defaults to 1970-01-01")
    void borrowingReport_onlyTo() {
        LocalDate to = LocalDate.of(2026, 3, 1);
        when(borrowings.findByBorrowDateBetweenOrderByBorrowDateDesc(LocalDate.of(1970, 1, 1), to))
                .thenReturn(List.of());
        service.borrowingReport(null, to);
        verify(borrowings).findByBorrowDateBetweenOrderByBorrowDateDesc(LocalDate.of(1970, 1, 1), to);
    }

    @Test
    @DisplayName("A null JWT secret is rejected")
    void nullSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtService(null, 30));
    }
}
