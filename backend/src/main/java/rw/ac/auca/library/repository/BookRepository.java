package rw.ac.auca.library.repository;

import rw.ac.auca.library.entity.Book;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    @Query("""
            select b from Book b
            where b.active = true
              and (lower(b.title) like :q or lower(b.author) like :q or lower(b.isbn) like :q)
              and (:categoryId = 0L or b.category.id = :categoryId)
              and (:availableOnly = false or b.availableCopies > 0)
            order by b.title
            """)
    List<Book> search(@Param("q") String q,
                      @Param("categoryId") long categoryId,
                      @Param("availableOnly") boolean availableOnly);

    /** Locks the row so two librarians cannot hand out the last copy at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Book b where b.id = :id")
    Optional<Book> findByIdForUpdate(@Param("id") Long id);

    boolean existsByIsbn(String isbn);
    long countByCategoryId(Long categoryId);
    long countByActiveTrue();
    List<Book> findByActiveTrueOrderByTitleAsc();

    @Query("select coalesce(sum(b.totalCopies), 0L) from Book b where b.active = true")
    long sumTotalCopies();

    @Query("select coalesce(sum(b.availableCopies), 0L) from Book b where b.active = true")
    long sumAvailableCopies();
}
