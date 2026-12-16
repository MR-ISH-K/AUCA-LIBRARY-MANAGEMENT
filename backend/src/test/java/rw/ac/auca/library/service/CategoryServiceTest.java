package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.dto.CatalogDtos.CategoryRequest;
import rw.ac.auca.library.dto.CatalogDtos.CategoryResponse;
import rw.ac.auca.library.entity.Category;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.BookRepository;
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
class CategoryServiceTest {

    @Mock CategoryRepository categories;
    @Mock BookRepository books;
    private CategoryService service;

    @BeforeEach
    void setUp() {
        service = new CategoryService(categories, books);
        when(categories.save(any(Category.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    @DisplayName("REQ-11: create a category")
    void create() {
        CategoryResponse r = service.create(new CategoryRequest("  Theology ", "Religion"));
        assertEquals("Theology", r.name());
    }

    @Test
    @DisplayName("REQ-11: duplicate category name is rejected")
    void create_duplicate() {
        when(categories.existsByNameIgnoreCase("Theology")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.create(new CategoryRequest("Theology", null)));
    }

    @Test
    @DisplayName("REQ-12: update a category name")
    void update() {
        Category existing = TestData.category(1L, "Old");
        when(categories.findById(1L)).thenReturn(Optional.of(existing));
        assertEquals("New", service.update(1L, new CategoryRequest("New", "d")).name());
    }

    @Test
    @DisplayName("REQ-13: remove an empty category")
    void delete_empty() {
        Category existing = TestData.category(1L, "Empty");
        when(categories.findById(1L)).thenReturn(Optional.of(existing));
        when(books.countByCategoryId(1L)).thenReturn(0L);
        service.delete(1L);
        verify(categories).delete(existing);
    }

    @Test
    @DisplayName("REQ-13: a category that still has books cannot be removed")
    void delete_withBooks() {
        Category existing = TestData.category(1L, "Busy");
        when(categories.findById(1L)).thenReturn(Optional.of(existing));
        when(books.countByCategoryId(1L)).thenReturn(3L);
        assertThrows(ConflictException.class, () -> service.delete(1L));
        verify(categories, never()).delete(any(Category.class));
    }

    @Test
    @DisplayName("Unknown category id gives not found")
    void find_unknown() {
        when(categories.findById(9L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.find(9L));
    }
}
