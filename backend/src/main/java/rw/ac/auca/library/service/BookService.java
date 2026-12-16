package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.CatalogDtos.BookRequest;
import rw.ac.auca.library.dto.CatalogDtos.BookResponse;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.Category;
import rw.ac.auca.library.exception.BadRequestException;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Book catalogue management and search (REQ-06 to REQ-10). */
@Service
public class BookService {

    private final BookRepository books;
    private final CategoryRepository categories;
    private final BorrowingRepository borrowings;

    public BookService(BookRepository books, CategoryRepository categories, BorrowingRepository borrowings) {
        this.books = books;
        this.categories = categories;
        this.borrowings = borrowings;
    }

    /** Search by title, author or ISBN. categoryId = 0 means "all categories". */
    @Transactional(readOnly = true)
    public List<BookResponse> search(String query, long categoryId, boolean availableOnly) {
        String pattern = "%" + (query == null ? "" : query.trim().toLowerCase()) + "%";
        return books.search(pattern, categoryId, availableOnly).stream().map(BookResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BookResponse get(Long id) {
        return BookResponse.from(findActive(id));
    }

    @Transactional
    public BookResponse create(BookRequest request) {
        String isbn = request.isbn().trim();
        if (books.existsByIsbn(isbn)) {
            throw new ConflictException("A book with ISBN " + isbn + " already exists.");
        }
        Book book = new Book();
        apply(book, request);
        book.setIsbn(isbn);
        book.setTotalCopies(request.totalCopies());
        book.setAvailableCopies(request.totalCopies());
        book.setDateAdded(LocalDate.now());
        book.setActive(true);
        return BookResponse.from(books.save(book));
    }

    @Transactional
    public BookResponse update(Long id, BookRequest request) {
        Book book = findActive(id);
        String isbn = request.isbn().trim();
        if (!book.getIsbn().equals(isbn) && books.existsByIsbn(isbn)) {
            throw new ConflictException("A book with ISBN " + isbn + " already exists.");
        }
        int borrowedCopies = book.getTotalCopies() - book.getAvailableCopies();
        if (request.totalCopies() < borrowedCopies) {
            throw new BadRequestException("Total copies cannot be lower than the " + borrowedCopies
                    + " copies that are currently borrowed.");
        }
        apply(book, request);
        book.setIsbn(isbn);
        book.setTotalCopies(request.totalCopies());
        book.setAvailableCopies(request.totalCopies() - borrowedCopies);
        return BookResponse.from(books.save(book));
    }

    /** Soft delete: the book disappears from the catalogue but all borrowing history is kept. */
    @Transactional
    public void delete(Long id) {
        Book book = findActive(id);
        if (borrowings.countByBookIdAndStatus(id, BorrowingStatus.ACTIVE) > 0) {
            throw new ConflictException("This book has copies that are still borrowed. Record their return first.");
        }
        book.setActive(false);
        books.save(book);
    }

    private Book findActive(Long id) {
        return books.findById(id).filter(Book::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found"));
    }

    private void apply(Book book, BookRequest r) {
        Category category = categories.findById(r.categoryId())
                .orElseThrow(() -> new BadRequestException("The selected category does not exist."));
        book.setTitle(r.title().trim());
        book.setAuthor(r.author().trim());
        book.setPublisher(r.publisher());
        book.setPublicationYear(r.publicationYear());
        book.setCategory(category);
        book.setDescription(r.description());
    }
}
