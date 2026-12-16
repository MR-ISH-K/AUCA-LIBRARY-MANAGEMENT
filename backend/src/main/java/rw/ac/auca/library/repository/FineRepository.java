package rw.ac.auca.library.repository;

import rw.ac.auca.library.entity.Fine;
import rw.ac.auca.library.entity.FineStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FineRepository extends JpaRepository<Fine, Long> {
    Optional<Fine> findByBorrowingId(Long borrowingId);
    List<Fine> findByBorrowingStudentIdOrderByCreatedAtDesc(Long studentId);
    List<Fine> findByStatusOrderByCreatedAtDesc(FineStatus status);
    List<Fine> findAllByOrderByCreatedAtDesc();

    @Query("select coalesce(sum(f.amount), 0L) from Fine f where f.status = :status")
    long sumAmountByStatus(@Param("status") FineStatus status);
}
