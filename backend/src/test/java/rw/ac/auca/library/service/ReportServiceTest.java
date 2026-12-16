package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.dto.ReportDtos.InventoryReport;
import rw.ac.auca.library.dto.ReportDtos.LibraryStats;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.FineStatus;
import rw.ac.auca.library.entity.RequestStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.BorrowingRequestRepository;
import rw.ac.auca.library.repository.FineRepository;
import rw.ac.auca.library.repository.ReservationRepository;
import rw.ac.auca.library.repository.UserRepository;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReportServiceTest {

    @Mock UserRepository users;
    @Mock BookRepository books;
    @Mock BorrowingRepository borrowings;
    @Mock BorrowingRequestRepository requests;
    @Mock FineRepository fines;
    @Mock ReservationRepository reservations;
    @Mock BorrowingMapper mapper;
    private ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService(users, books, borrowings, requests, fines, reservations, mapper, TestData.CLOCK);
    }

    @Test
    @DisplayName("REQ-32: statistics come from repository counts, not hardcoded numbers")
    void stats() {
        when(users.countByRole(Role.STUDENT)).thenReturn(120L);
        when(users.countByRole(Role.LIBRARIAN)).thenReturn(3L);
        when(books.countByActiveTrue()).thenReturn(50L);
        when(books.sumTotalCopies()).thenReturn(200L);
        when(books.sumAvailableCopies()).thenReturn(150L);
        when(borrowings.countByStatus(BorrowingStatus.ACTIVE)).thenReturn(50L);
        when(requests.countByStatus(RequestStatus.PENDING)).thenReturn(4L);
        when(borrowings.countOverdue(BorrowingStatus.ACTIVE, TestData.TODAY)).thenReturn(6L);
        when(fines.sumAmountByStatus(FineStatus.UNPAID)).thenReturn(12500L);
        when(reservations.count()).thenReturn(9L);

        LibraryStats s = service.stats();

        assertEquals(120, s.totalStudents());
        assertEquals(3, s.totalLibrarians());
        assertEquals(50, s.totalBooks());
        assertEquals(200, s.totalCopies());
        assertEquals(150, s.availableCopies());
        assertEquals(50, s.currentlyBorrowed());
        assertEquals(4, s.pendingRequests());
        assertEquals(6, s.overdueBooks());
        assertEquals(12500, s.outstandingFines());
        assertEquals(9, s.totalReservations());
    }

    @Test
    @DisplayName("REQ-29: borrowing report without dates covers all time")
    void borrowingReport_defaultsDates() {
        when(borrowings.findByBorrowDateBetweenOrderByBorrowDateDesc(LocalDate.of(1970, 1, 1), LocalDate.of(9999, 12, 31)))
                .thenReturn(List.of());
        assertEquals(0, service.borrowingReport(null, null).totalBorrowings());
    }

    @Test
    @DisplayName("REQ-29: borrowing report passes the chosen dates to the repository")
    void borrowingReport_withDates() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 3, 1);
        when(borrowings.findByBorrowDateBetweenOrderByBorrowDateDesc(from, to)).thenReturn(List.of());
        service.borrowingReport(from, to);
        verify(borrowings).findByBorrowDateBetweenOrderByBorrowDateDesc(from, to);
    }

    @Test
    @DisplayName("REQ-30: overdue report asks for ACTIVE loans past their due date")
    void overdueReport() {
        when(borrowings.findOverdue(BorrowingStatus.ACTIVE, TestData.TODAY)).thenReturn(List.of());
        assertEquals(0, service.overdueReport().totalOverdue());
    }

    @Test
    @DisplayName("REQ-31: inventory report adds up total, available and borrowed copies")
    void inventoryReport() {
        Book a = TestData.book(1L, 5, 3);
        Book b = TestData.book(2L, 2, 2);
        when(books.findByActiveTrueOrderByTitleAsc()).thenReturn(List.of(a, b));
        InventoryReport r = service.inventoryReport();
        assertEquals(2, r.totalTitles());
        assertEquals(7, r.totalCopies());
        assertEquals(5, r.availableCopies());
        assertEquals(2, r.borrowedCopies());
    }
}
