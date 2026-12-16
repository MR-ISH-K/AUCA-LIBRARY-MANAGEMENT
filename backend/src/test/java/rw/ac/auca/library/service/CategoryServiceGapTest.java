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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CategoryServiceGapTest {

    @Mock CategoryRepository categories;
    @Mock BookRepository books;
    private CategoryService service;

    @BeforeEach
    void setUp() {
        service = new CategoryService(categories, books);
        when(categories.save(any(Category.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    @DisplayName("update: renaming to another existing name is rejected with message")
    void update_duplicateName() {
        Category existing = TestData.category(1L, "Old");
        when(categories.findById(1L)).thenReturn(Optional.of(existing));
        when(categories.existsByNameIgnoreCase("Taken")).thenReturn(true);
        ConflictException ex = assertThrows(ConflictException.class,
                () -> service.update(1L, new CategoryRequest("Taken", null)));
        assertEquals("A category named 'Taken' already exists.", ex.getMessage());
        verify(categories, never()).save(any(Category.class));
    }

    @Test
    @DisplayName("update: same name ignoring case skips the duplicate check")
    void update_sameNameDifferentCase() {
        Category existing = TestData.category(1L, "Old");
        when(categories.findById(1L)).thenReturn(Optional.of(existing));
        when(categories.existsByNameIgnoreCase("OLD")).thenReturn(true);
        assertEquals("OLD", service.update(1L, new CategoryRequest("OLD", "d")).name());
    }

    @Test
    @DisplayName("update: unknown category throws ResourceNotFoundException")
    void update_unknown() {
        when(categories.findById(9L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.update(9L, new CategoryRequest("X", null)));
    }

    @Test
    @DisplayName("delete: unknown category throws ResourceNotFoundException")
    void delete_unknown() {
        when(categories.findById(9L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.delete(9L));
        verify(categories, never()).delete(any(Category.class));
    }

    @Test
    @DisplayName("list: empty repository gives an empty list")
    void list_empty() {
        when(categories.findAllByOrderByNameAsc()).thenReturn(List.of());
        assertTrue(service.list().isEmpty());
    }

    @Test
    @DisplayName("list: non-empty repository maps every category")
    void list_nonEmpty() {
        when(categories.findAllByOrderByNameAsc())
                .thenReturn(List.of(TestData.category(1L, "A"), TestData.category(2L, "B")));
        when(books.countByCategoryId(1L)).thenReturn(3L);
        List<CategoryResponse> result = service.list();
        assertEquals(2, result.size());
        assertEquals("A", result.get(0).name());
        assertEquals("B", result.get(1).name());
    }
}
