package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.CatalogDtos.CategoryRequest;
import rw.ac.auca.library.dto.CatalogDtos.CategoryResponse;
import rw.ac.auca.library.entity.Category;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Category management (REQ-11 to REQ-14). */
@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final BookRepository books;

    public CategoryService(CategoryRepository categories, BookRepository books) {
        this.categories = categories;
        this.books = books;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list() {
        return categories.findAllByOrderByNameAsc().stream()
                .map(c -> CategoryResponse.from(c, books.countByCategoryId(c.getId())))
                .toList();
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categories.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A category named '" + name + "' already exists.");
        }
        Category c = new Category();
        c.setName(name);
        c.setDescription(request.description());
        return CategoryResponse.from(categories.save(c), 0);
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category c = find(id);
        String name = request.name().trim();
        if (!c.getName().equalsIgnoreCase(name) && categories.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A category named '" + name + "' already exists.");
        }
        c.setName(name);
        c.setDescription(request.description());
        return CategoryResponse.from(categories.save(c), books.countByCategoryId(id));
    }

    @Transactional
    public void delete(Long id) {
        Category c = find(id);
        if (books.countByCategoryId(id) > 0) {
            throw new ConflictException("This category still has books. Move or remove them first.");
        }
        categories.delete(c);
    }

    @Transactional(readOnly = true)
    public Category find(Long id) {
        return categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }
}
