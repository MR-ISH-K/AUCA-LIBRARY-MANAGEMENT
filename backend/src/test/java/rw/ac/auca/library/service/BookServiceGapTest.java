package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.dto.CatalogDtos.BookRequest;
import rw.ac.auca.library.dto.CatalogDtos.BookResponse;
import rw.ac.auca.library.entity.Book;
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

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookServiceGapTest {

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

    private BookRequest request(String isbn, int copies, long categoryId) {
        return new BookRequest("Clean Code", "Robert Martin", isbn, "Prentice Hall", 2008, categoryId, "desc", copies);
    }

    private Book existing(String isbn) {
        Book book = TestData.book(1L, 5, 3);
        book.setIsbn(isbn);
        return book;
    }

    @Test
    @DisplayName("U4: update to an ISBN used by another book is rejected")
    void update_changedIsbnAlreadyExists() {
        when(books.findById(1L)).thenReturn(Optional.of(existing("111")));
        when(books.existsByIsbn("222")).thenReturn(true);
        ConflictException e = assertThrows(ConflictException.class,
                () -> service.update(1L, request("222", 5, 1L)));
        assertEquals("A book with ISBN 222 already exists.", e.getMessage());
        verify(books, never()).save(any(Book.class));
    }

    @Test
    @DisplayName("U5: update to a new unused ISBN succeeds")
    void update_changedIsbnFree() {
        when(books.findById(1L)).thenReturn(Optional.of(existing("111")));
        when(books.existsByIsbn("222")).thenReturn(false);
        BookResponse r = service.update(1L, request("222", 5, 1L));
        assertEquals("222", r.isbn());
    }

    @Test
    @DisplayName("U6: update with an unknown category is rejected")
    void update_unknownCategory() {
        when(books.findById(1L)).thenReturn(Optional.of(existing("111")));
        BadRequestException e = assertThrows(BadRequestException.class,
                () -> service.update(1L, request("111", 5, 99L)));
        assertEquals("The selected category does not exist.", e.getMessage());
    }

    @Test
    @DisplayName("U3: update of a missing book is not found")
    void update_missingBook() {
        when(books.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.update(1L, request("111", 5, 1L)));
    }

    @Test
    @DisplayName("X3: delete of a missing book is not found")
    void delete_missingBook() {
        when(books.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.delete(1L));
    }

    @Test
    @DisplayName("G2: get returns the active book")
    void get_activeBook() {
        when(books.findById(1L)).thenReturn(Optional.of(existing("111")));
        BookResponse r = service.get(1L);
        assertEquals("111", r.isbn());
        assertEquals(5, r.totalCopies());
    }

    @Test
    @DisplayName("D7: get with an absent repository result is not found")
    void get_missingBook() {
        when(books.findById(1L)).thenReturn(Optional.empty());
        ResourceNotFoundException e = assertThrows(ResourceNotFoundException.class, () -> service.get(1L));
        assertEquals("Book not found", e.getMessage());
    }
}
