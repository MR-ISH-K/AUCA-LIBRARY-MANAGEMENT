package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.dto.FineDtos.FineResponse;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.Fine;
import rw.ac.auca.library.entity.FinePayment;
import rw.ac.auca.library.entity.FineStatus;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.repository.FinePaymentRepository;
import rw.ac.auca.library.repository.FineRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FineServiceGapTest {

    @Mock FineRepository fines;
    @Mock FinePaymentRepository payments;
    @Mock NotificationService notifications;
    private FineService service;
    private final User student = TestData.user(1L, Role.STUDENT);
    private final User admin = TestData.user(4L, Role.ADMIN);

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
        return f;
    }

    @Test
    @DisplayName("listAll with null status returns every fine")
    void listAll_nullStatus() {
        when(fines.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(fine(FineStatus.UNPAID)));
        List<FineResponse> result = service.listAll(null);
        assertEquals(1, result.size());
        verify(fines, never()).findByStatusOrderByCreatedAtDesc(any());
    }

    @Test
    @DisplayName("listAll with a status filters by that status")
    void listAll_withStatus() {
        when(fines.findByStatusOrderByCreatedAtDesc(FineStatus.PAID)).thenReturn(List.of(fine(FineStatus.PAID)));
        List<FineResponse> result = service.listAll(FineStatus.PAID);
        assertEquals(1, result.size());
        assertEquals(FineStatus.PAID, result.get(0).status());
        verify(fines, never()).findAllByOrderByCreatedAtDesc();
    }

    @Test
    @DisplayName("REQ-24: an ADMIN actor can record a payment")
    void pay_adminAllowed() {
        Fine f = fine(FineStatus.UNPAID);
        when(fines.findById(3L)).thenReturn(Optional.of(f));
        service.recordPayment(3L, admin);
        assertEquals(FineStatus.PAID, f.getStatus());
        verify(notifications).notify(eq(student), anyString());
    }
}
