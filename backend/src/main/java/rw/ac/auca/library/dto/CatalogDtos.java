package rw.ac.auca.library.dto;

import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Category;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record CategoryRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description) {
    }

    public record CategoryResponse(Long id, String name, String description, long bookCount) {
        public static CategoryResponse from(Category c, long bookCount) {
            return new CategoryResponse(c.getId(), c.getName(), c.getDescription(), bookCount);
        }
    }

    public record BookRequest(
            @NotBlank @Size(max = 255) String title,
            @NotBlank @Size(max = 255) String author,
            @NotBlank @Size(max = 30) String isbn,
            @Size(max = 255) String publisher,
            @Min(1000) @Max(2100) Integer publicationYear,
            @NotNull Long categoryId,
            @Size(max = 2000) String description,
            @NotNull @Min(1) @Max(1000) Integer totalCopies) {
    }

    public record BookResponse(Long id, String title, String author, String isbn, String publisher,
                               Integer publicationYear, Long categoryId, String categoryName, String description,
                               int totalCopies, int availableCopies, LocalDate dateAdded, boolean available) {
        public static BookResponse from(Book b) {
            return new BookResponse(b.getId(), b.getTitle(), b.getAuthor(), b.getIsbn(), b.getPublisher(),
                    b.getPublicationYear(), b.getCategory().getId(), b.getCategory().getName(), b.getDescription(),
                    b.getTotalCopies(), b.getAvailableCopies(), b.getDateAdded(), b.getAvailableCopies() > 0);
        }
    }
}
