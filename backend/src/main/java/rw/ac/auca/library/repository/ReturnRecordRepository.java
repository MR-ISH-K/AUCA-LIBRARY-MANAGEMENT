package rw.ac.auca.library.repository;

import rw.ac.auca.library.entity.ReturnRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReturnRecordRepository extends JpaRepository<ReturnRecord, Long> {
    Optional<ReturnRecord> findByBorrowingId(Long borrowingId);
}
