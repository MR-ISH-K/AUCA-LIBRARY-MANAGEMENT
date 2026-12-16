package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.BorrowingDtos.BorrowingRequestResponse;
import rw.ac.auca.library.dto.BorrowingDtos.BorrowingResponse;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.BorrowingRequest;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.RequestStatus;
import rw.ac.auca.library.entity.ReservationStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.BadRequestException;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ForbiddenException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.BorrowingRequestRepository;
import rw.ac.auca.library.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Borrowing requests and their approval or rejection (REQ-15 to REQ-19). */
@Service
public class BorrowingRequestService {

    private final BorrowingRequestRepository requests;
    private final BorrowingRepository borrowings;
    private final BookRepository books;
    private final ReservationRepository reservations;
    private final SettingsService settings;
    private final NotificationService notifications;
    private final BorrowingMapper mapper;
    private final Clock clock;

    public BorrowingRequestService(BorrowingRequestRepository requests, BorrowingRepository borrowings,
                                   BookRepository books, ReservationRepository reservations,
                                   SettingsService settings, NotificationService notifications,
                                   BorrowingMapper mapper, Clock clock) {
        this.requests = requests;
        this.borrowings = borrowings;
        this.books = books;
        this.reservations = reservations;
        this.settings = settings;
        this.notifications = notifications;
        this.mapper = mapper;
        this.clock = clock;
    }

    /** REQ-15: a student asks to borrow an available book. The request starts as PENDING. */
    @Transactional
    public BorrowingRequestResponse create(User student, Long bookId) {
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Only students can submit borrowing requests.");
        }
        Book book = books.findById(bookId).filter(Book::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found"));
        if (book.getAvailableCopies() <= 0) {
            throw new BadRequestException("No copies of this book are available. You can reserve it instead.");
        }
        if (requests.existsByStudentIdAndBookIdAndStatus(student.getId(), bookId, RequestStatus.PENDING)) {
            throw new ConflictException("You already have a pending request for this book.");
        }
        if (borrowings.existsByStudentIdAndBookIdAndStatus(student.getId(), bookId, BorrowingStatus.ACTIVE)) {
            throw new ConflictException("You are already borrowing this book.");
        }
        BorrowingRequest request = new BorrowingRequest();
        request.setStudent(student);
        request.setBook(book);
        request.setStatus(RequestStatus.PENDING);
        request.setRequestedAt(LocalDateTime.now(clock));
        BorrowingRequest saved = requests.save(request);

        // If the student was waiting in the reservation queue for this book, that reservation is now used.
        reservations.findFirstByStudentIdAndBookIdAndStatus(student.getId(), bookId, ReservationStatus.READY)
                .ifPresent(r -> {
                    r.setStatus(ReservationStatus.FULFILLED);
                    reservations.save(r);
                });
        return BorrowingRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<BorrowingRequestResponse> listMine(User student) {
        return requests.findByStudentIdOrderByRequestedAtDesc(student.getId()).stream()
                .map(BorrowingRequestResponse::from).toList();
    }

    /** REQ-19 (librarian side). status = null means all requests. */
    @Transactional(readOnly = true)
    public List<BorrowingRequestResponse> listAll(RequestStatus status) {
        List<BorrowingRequest> list = status == null
                ? requests.findAllByOrderByRequestedAtDesc()
                : requests.findByStatusOrderByRequestedAtAsc(status);
        return list.stream().map(BorrowingRequestResponse::from).toList();
    }

    /**
     * REQ-16 + REQ-18: approve. All of this happens in ONE transaction:
     * check copies, decrease availability, create the loan with its due date, mark the request APPROVED.
     */
    @Transactional
    public BorrowingResponse approve(Long requestId, User actor) {
        requireStaff(actor);
        BorrowingRequest request = findPending(requestId);

        // Lock the book row so two approvals cannot take the last copy at the same time.
        Book book = books.findByIdForUpdate(request.getBook().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Book not found"));
        if (!book.isActive()) {
            throw new BadRequestException("This book has been removed from the catalogue.");
        }
        if (book.getAvailableCopies() <= 0) {
            throw new BadRequestException("No copies are available, so this request cannot be approved.");
        }
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        books.save(book);

        LocalDate today = LocalDate.now(clock);
        Borrowing borrowing = new Borrowing();
        borrowing.setStudent(request.getStudent());
        borrowing.setBook(book);
        borrowing.setRequest(request);
        borrowing.setBorrowDate(today);
        borrowing.setDueDate(today.plusDays(settings.getLoanDays()));
        borrowing.setStatus(BorrowingStatus.ACTIVE);
        borrowing.setApprovedBy(actor);
        Borrowing saved = borrowings.save(borrowing);

        request.setStatus(RequestStatus.APPROVED);
        request.setProcessedBy(actor);
        request.setProcessedAt(LocalDateTime.now(clock));
        requests.save(request);

        notifications.notify(request.getStudent(), "Your request for '" + book.getTitle()
                + "' was approved. Please return it by " + saved.getDueDate() + ".");
        return mapper.toResponse(saved);
    }

    /** REQ-17: reject a pending request. */
    @Transactional
    public BorrowingRequestResponse reject(Long requestId, String reason, User actor) {
        requireStaff(actor);
        BorrowingRequest request = findPending(requestId);
        request.setStatus(RequestStatus.REJECTED);
        request.setProcessedBy(actor);
        request.setProcessedAt(LocalDateTime.now(clock));
        request.setRejectionReason(reason == null || reason.isBlank() ? null : reason.trim());
        BorrowingRequest saved = requests.save(request);
        notifications.notify(request.getStudent(), "Your request for '" + request.getBook().getTitle()
                + "' was rejected." + (saved.getRejectionReason() == null ? "" : " Reason: " + saved.getRejectionReason()));
        return BorrowingRequestResponse.from(saved);
    }

    private BorrowingRequest findPending(Long id) {
        BorrowingRequest request = requests.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowing request not found"));
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new ConflictException("This request has already been " + request.getStatus().name().toLowerCase() + ".");
        }
        return request;
    }

    private void requireStaff(User actor) {
        if (actor.getRole() != Role.LIBRARIAN && actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only librarians or administrators can process borrowing requests.");
        }
    }
}
