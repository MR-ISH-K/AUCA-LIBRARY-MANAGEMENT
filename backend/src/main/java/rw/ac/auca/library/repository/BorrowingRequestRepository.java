package rw.ac.auca.library.repository;

import rw.ac.auca.library.entity.BorrowingRequest;
import rw.ac.auca.library.entity.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BorrowingRequestRepository extends JpaRepository<BorrowingRequest, Long> {
    List<BorrowingRequest> findByStudentIdOrderByRequestedAtDesc(Long studentId);
    List<BorrowingRequest> findByStatusOrderByRequestedAtAsc(RequestStatus status);
    List<BorrowingRequest> findAllByOrderByRequestedAtDesc();
    boolean existsByStudentIdAndBookIdAndStatus(Long studentId, Long bookId, RequestStatus status);
    long countByStatus(RequestStatus status);
}
