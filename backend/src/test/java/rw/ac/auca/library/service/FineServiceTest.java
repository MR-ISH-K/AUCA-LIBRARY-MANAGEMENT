package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.entity.Borrowing;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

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
class FineServiceTest {

    @Mock FineRepository fines;
    @Mock FinePaymentRepository payments;
    @Mock NotificationService notifications;
    private FineService service;
    private final User student = TestData.user(1L, Role.STUDENT);
    private final User librarian = TestData.user(2L, Role.LIBRARIAN);

    @BeforeEach
    void setUp() {
        service = new FineService(fines, payments, notifications, TestData.CLOCK);
        when(fines.save(any(Fine.class))).thenAnswer(i -> i.getArgument(0));
        when(payments.save(any(FinePayment.class))).thenAnswer(i -> i.getArgument(0));
        when(payments.findByFineId(any())).thenReturn(Optional.empty());
    }

    private Fine fine(FineStatus status) {
        Borrowing b = new Borrowing();
        b.setId(7L);
        b.setStudent(student);
        b.setBook(TestData.book(10L, 1, 1));
        Fine f = new Fine();
        f.setId(3L);
        f.setBorrowing(b);
        f.setAmount(3000);
        f.setDaysOverdue(6);
        f.setStatus(status);
        when(fines.findById(3L)).thenReturn(Optional.of(f));
        return f;
    }

    @Test
    @DisplayName("REQ-24: recording a payment marks the fine PAID and stores a payment")
    void pay_success() {
        Fine f = fine(FineStatus.UNPAID);
        service.recordPayment(3L, librarian);
        assertEquals(FineStatus.PAID, f.getStatus());
        ArgumentCaptor<FinePayment> captor = ArgumentCaptor.forClass(FinePayment.class);
        verify(payments).save(captor.capture());
        assertEquals(3000, captor.getValue().getAmount());
        verify(notifications).notify(eq(student), anyString());
    }

    @Test
    @DisplayName("Duplicate fine payment is prevented")
    void pay_twice() {
        fine(FineStatus.PAID);
        assertThrows(ConflictException.class, () -> service.recordPayment(3L, librarian));
        verify(payments, never()).save(any(FinePayment.class));
    }

    @Test
    @DisplayName("A student cannot record fine payments")
    void pay_student_forbidden() {
        assertThrows(ForbiddenException.class, () -> service.recordPayment(3L, student));
    }

    @Test
    @DisplayName("Unknown fine gives not found")
    void pay_unknownFine() {
        when(fines.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.recordPayment(99L, librarian));
    }
}
