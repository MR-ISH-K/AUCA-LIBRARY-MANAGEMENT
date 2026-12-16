package rw.ac.auca.library.repository;

import rw.ac.auca.library.entity.Reservation;
import rw.ac.auca.library.entity.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByStudentIdOrderByReservedAtDesc(Long studentId);
    List<Reservation> findAllByOrderByReservedAtDesc();
    boolean existsByStudentIdAndBookIdAndStatusIn(Long studentId, Long bookId, Collection<ReservationStatus> statuses);
    long countByBookIdAndStatus(Long bookId, ReservationStatus status);
    Optional<Reservation> findFirstByBookIdAndStatusOrderByReservedAtAsc(Long bookId, ReservationStatus status);
    Optional<Reservation> findFirstByStudentIdAndBookIdAndStatus(Long studentId, Long bookId, ReservationStatus status);
}
