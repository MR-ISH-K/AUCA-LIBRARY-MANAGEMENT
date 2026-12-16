package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.BorrowingDtos.BorrowingResponse;
import rw.ac.auca.library.dto.CatalogDtos.BookResponse;
import rw.ac.auca.library.dto.ReportDtos.BorrowingReport;
import rw.ac.auca.library.dto.ReportDtos.InventoryReport;
import rw.ac.auca.library.dto.ReportDtos.LibraryStats;
import rw.ac.auca.library.dto.ReportDtos.OverdueReport;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** All numbers come from real database records (REQ-29 to REQ-32). */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final UserRepository users;
    private final BookRepository books;
    private final BorrowingRepository borrowings;
    private final BorrowingRequestRepository requests;
    private final FineRepository fines;
    private final ReservationRepository reservations;
    private final BorrowingMapper mapper;
    private final Clock clock;

    public ReportService(UserRepository users, BookRepository books, BorrowingRepository borrowings,
                         BorrowingRequestRepository requests, FineRepository fines,
                         ReservationRepository reservations, BorrowingMapper mapper, Clock clock) {
        this.users = users;
        this.books = books;
        this.borrowings = borrowings;
        this.requests = requests;
        this.fines = fines;
        this.reservations = reservations;
        this.mapper = mapper;
        this.clock = clock;
    }

    /** REQ-32 */
    public LibraryStats stats() {
        LocalDate today = LocalDate.now(clock);
        return new LibraryStats(
                users.countByRole(Role.STUDENT),
                users.countByRole(Role.LIBRARIAN),
                books.countByActiveTrue(),
                books.sumTotalCopies(),
                books.sumAvailableCopies(),
                borrowings.countByStatus(BorrowingStatus.ACTIVE),
                requests.countByStatus(RequestStatus.PENDING),
                borrowings.countOverdue(BorrowingStatus.ACTIVE, today),
                fines.sumAmountByStatus(FineStatus.UNPAID),
                reservations.count());
    }

    /** REQ-29: loans started between two dates (both optional). */
    public BorrowingReport borrowingReport(LocalDate from, LocalDate to) {
        LocalDate start = from == null ? LocalDate.of(1970, 1, 1) : from;
        LocalDate end = to == null ? LocalDate.of(9999, 12, 31) : to;
        List<BorrowingResponse> items = borrowings.findByBorrowDateBetweenOrderByBorrowDateDesc(start, end)
                .stream().map(mapper::toResponse).toList();
        long active = items.stream().filter(i -> i.status() == BorrowingStatus.ACTIVE).count();
        return new BorrowingReport(from, to, items.size(), active, items.size() - active, items);
    }

    /** REQ-30 */
    public OverdueReport overdueReport() {
        LocalDate today = LocalDate.now(clock);
        List<BorrowingResponse> items = borrowings.findOverdue(BorrowingStatus.ACTIVE, today)
                .stream().map(mapper::toResponse).toList();
        long totalFines = items.stream().mapToLong(BorrowingResponse::estimatedFine).sum();
        return new OverdueReport(today, items.size(), totalFines, items);
    }

    /** REQ-31 */
    public InventoryReport inventoryReport() {
        List<BookResponse> items = books.findByActiveTrueOrderByTitleAsc().stream().map(BookResponse::from).toList();
        long total = items.stream().mapToLong(BookResponse::totalCopies).sum();
        long available = items.stream().mapToLong(BookResponse::availableCopies).sum();
        return new InventoryReport(items.size(), total, available, total - available, items);
    }
}
