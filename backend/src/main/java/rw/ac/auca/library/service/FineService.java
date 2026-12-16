package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.FineDtos.FineResponse;
import rw.ac.auca.library.entity.Fine;
import rw.ac.auca.library.entity.FinePayment;
import rw.ac.auca.library.entity.FineStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ForbiddenException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.FinePaymentRepository;
import rw.ac.auca.library.repository.FineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Fines and fine payments (REQ-23, REQ-24). */
@Service
public class FineService {

    private final FineRepository fines;
    private final FinePaymentRepository payments;
    private final NotificationService notifications;
    private final Clock clock;

    public FineService(FineRepository fines, FinePaymentRepository payments,
                       NotificationService notifications, Clock clock) {
        this.fines = fines;
        this.payments = payments;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<FineResponse> listMine(User student) {
        return fines.findByBorrowingStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<FineResponse> listAll(FineStatus status) {
        List<Fine> list = status == null ? fines.findAllByOrderByCreatedAtDesc()
                : fines.findByStatusOrderByCreatedAtDesc(status);
        return list.stream().map(this::toResponse).toList();
    }

    /** REQ-24: record that the student paid. A fine can only be paid once. */
    @Transactional
    public FineResponse recordPayment(Long fineId, User actor) {
        if (actor.getRole() != Role.LIBRARIAN && actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only librarians or administrators can record fine payments.");
        }
        Fine fine = fines.findById(fineId).orElseThrow(() -> new ResourceNotFoundException("Fine not found"));
        if (fine.getStatus() == FineStatus.PAID) {
            throw new ConflictException("This fine has already been paid.");
        }
        FinePayment payment = new FinePayment();
        payment.setFine(fine);
        payment.setAmount(fine.getAmount());
        payment.setPaidAt(LocalDateTime.now(clock));
        payment.setRecordedBy(actor);
        payments.save(payment);

        fine.setStatus(FineStatus.PAID);
        Fine saved = fines.save(fine);
        notifications.notify(saved.getBorrowing().getStudent(),
                "Your payment of " + saved.getAmount() + " RWF was recorded. Thank you.");
        return toResponse(saved);
    }

    private FineResponse toResponse(Fine f) {
        LocalDateTime paidAt = payments.findByFineId(f.getId()).map(FinePayment::getPaidAt).orElse(null);
        User student = f.getBorrowing().getStudent();
        return new FineResponse(f.getId(), f.getBorrowing().getId(), f.getBorrowing().getBook().getTitle(),
                student.getId(), student.getFullName(), student.getStudentNumber(), f.getAmount(),
                f.getDaysOverdue(), f.getStatus(), f.getCreatedAt(), paidAt);
    }
}
