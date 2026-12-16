package rw.ac.auca.library.repository;

import rw.ac.auca.library.entity.FinePayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FinePaymentRepository extends JpaRepository<FinePayment, Long> {
    Optional<FinePayment> findByFineId(Long fineId);
}
