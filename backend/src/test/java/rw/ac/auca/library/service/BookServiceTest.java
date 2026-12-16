package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.dto.CatalogDtos.BookRequest;
import rw.ac.auca.library.dto.CatalogDtos.BookResponse;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.exception.BadRequestException;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.CategoryRepository;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookServiceTest {

    @Mock BookRepository books;
    @Mock CategoryRepository categories;
    @Mock BorrowingRepository borrowings;
    private BookService service;

    @BeforeEach
    void setUp() {
        service = new BookService(books, categories, borrowings);
        when(categories.findById(1L)).thenReturn(Optional.of(TestData.category(1L, "Computer Science")));
        when(books.save(any(Book.class))).thenAnswer(i -> i.getArgument(0));
    }

    private BookRequest request(String isbn, int copies) {
        return new BookRequest("Clean Code", "Robert Martin", isbn, "Prentice Hall", 2008, 1L, "desc", copies);
    }

    @Test
    @DisplayName("REQ-06: add a book - available copies start equal to total copies")
    void create_setsAvailableEqualToTotal() {
        BookResponse r = service.create(request("111", 5));
        assertEquals(5, r.totalCopies());
        assertEquals(5, r.availableCopies());
        assertTrue(r.available());
    }

    @Test
    @DisplayName("REQ-06: duplicate ISBN is rejected")
    void create_duplicateIsbn() {
        when(books.existsByIsbn("111")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.create(request("111", 2)));
        verify(books, never()).save(any(Book.class));
    }

    @Test
    @DisplayName("REQ-06: unknown category is rejected")
    void create_unknownCategory() {
        BookRequest bad = new BookRequest("T", "A", "222", null, null, 99L, null, 1);
        assertThrows(BadRequestException.class, () -> service.create(bad));
    }

    @Test
    @DisplayName("REQ-07: update keeps borrowed copies out of the available count")
    void update_adjustsAvailableCopies() {
        Book existing = TestData.book(1L, 5, 3); // 2 copies are out
        existing.setIsbn("111");
        when(books.findById(1L)).thenReturn(Optional.of(existing));
        BookResponse r = service.update(1L, request("111", 8));
        assertEquals(8, r.totalCopies());
        assertEquals(6, r.availableCopies());
    }

    @Test
    @DisplayName("REQ-07: total copies cannot go below the number currently borrowed")
    void update_totalBelowBorrowed() {
        Book existing = TestData.book(1L, 5, 3);
        existing.setIsbn("111");
        when(books.findById(1L)).thenReturn(Optional.of(existing));
        assertThrows(BadRequestException.class, () -> service.update(1L, request("111", 1)));
    }

    @Test
    @DisplayName("REQ-08: remove is a soft delete (active=false)")
    void delete_isSoftDelete() {
        Book existing = TestData.book(1L, 2, 2);
        when(books.findById(1L)).thenReturn(Optional.of(existing));
        when(borrowings.countByBookIdAndStatus(1L, BorrowingStatus.ACTIVE)).thenReturn(0L);
        service.delete(1L);
        assertFalse(existing.isActive());
        verify(books, never()).delete(any(Book.class));
    }

    @Test
    @DisplayName("REQ-08: a book with copies still borrowed cannot be removed")
    void delete_withActiveLoans() {
        Book existing = TestData.book(1L, 2, 1);
        when(books.findById(1L)).thenReturn(Optional.of(existing));
        when(borrowings.countByBookIdAndStatus(1L, BorrowingStatus.ACTIVE)).thenReturn(1L);
        assertThrows(ConflictException.class, () -> service.delete(1L));
        assertTrue(existing.isActive());
    }

    @Test
    @DisplayName("REQ-09: search builds a case-insensitive pattern for title, author and ISBN")
    void search_usesLowerCasePattern() {
        when(books.search("%java%", 0L, false)).thenReturn(List.of(TestData.book(1L, 1, 1)));
        assertEquals(1, service.search("  JAVA ", 0L, false).size());
    }

    @Test
    @DisplayName("REQ-10: availableOnly filter is passed through")
    void search_availableOnly() {
        when(books.search("%%", 0L, true)).thenReturn(List.of());
        assertEquals(0, service.search(null, 0L, true).size());
        verify(books).search("%%", 0L, true);
    }

    @Test
    @DisplayName("A removed book is not found")
    void get_inactiveBook() {
        Book removed = TestData.book(1L, 1, 1);
        removed.setActive(false);
        when(books.findById(1L)).thenReturn(Optional.of(removed));
        assertThrows(ResourceNotFoundException.class, () -> service.get(1L));
    }
}
