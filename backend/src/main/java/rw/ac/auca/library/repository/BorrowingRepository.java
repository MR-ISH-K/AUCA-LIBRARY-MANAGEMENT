package rw.ac.auca.library.repository;

import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.BorrowingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BorrowingRepository extends JpaRepository<Borrowing, Long> {
    List<Borrowing> findByStudentIdOrderByBorrowDateDesc(Long studentId);
    List<Borrowing> findByStatusOrderByDueDateAsc(BorrowingStatus status);
    List<Borrowing> findAllByOrderByBorrowDateDesc();
    List<Borrowing> findByBorrowDateBetweenOrderByBorrowDateDesc(LocalDate from, LocalDate to);
    boolean existsByStudentIdAndBookIdAndStatus(Long studentId, Long bookId, BorrowingStatus status);
    long countByStatus(BorrowingStatus status);
    long countByBookIdAndStatus(Long bookId, BorrowingStatus status);

    @Query("select b from Borrowing b where b.status = :status and b.dueDate < :today order by b.dueDate")
    List<Borrowing> findOverdue(@Param("status") BorrowingStatus status, @Param("today") LocalDate today);

    @Query("select count(b) from Borrowing b where b.status = :status and b.dueDate < :today")
    long countOverdue(@Param("status") BorrowingStatus status, @Param("today") LocalDate today);
}
