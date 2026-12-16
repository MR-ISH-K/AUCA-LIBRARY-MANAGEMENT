package rw.ac.auca.library.integration;

import rw.ac.auca.library.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** FR-02 Book management and FR-03 Category management: REQ-06 to REQ-14. */
class CatalogIntegrationTest extends IntegrationTestBase {

    private String librarian;
    private String student;

    @BeforeEach
    void setUp() throws Exception {
        createUser("l@auca.ac.rw", Role.LIBRARIAN);
        createUser("s@auca.ac.rw", Role.STUDENT);
        librarian = login("l@auca.ac.rw");
        student = login("s@auca.ac.rw");
    }

    private long newCategory(String name) throws Exception {
        return idOf(postJson("/api/categories", librarian, "{\"name\":\"" + name + "\"}").andExpect(status().isCreated()));
    }

    private String bookJson(String title, String isbn, long categoryId, int copies) {
        return "{\"title\":\"" + title + "\",\"author\":\"Some Author\",\"isbn\":\"" + isbn + "\",\"publisher\":\"Pub\","
                + "\"publicationYear\":2020,\"categoryId\":" + categoryId + ",\"description\":\"d\",\"totalCopies\":" + copies + "}";
    }

    @Test
    @DisplayName("REQ-06: librarian adds a book; availableCopies equals totalCopies")
    void addBook() throws Exception {
        long cat = newCategory("Computer Science");
        postJson("/api/books", librarian, bookJson("Clean Code", "9780132350884", cat, 3))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalCopies").value(3))
                .andExpect(jsonPath("$.availableCopies").value(3))
                .andExpect(jsonPath("$.categoryName").value("Computer Science"));
    }

    @Test
    @DisplayName("Rule 14: a student cannot add books (403)")
    void student_cannotAddBook() throws Exception {
        long cat = newCategory("Computer Science");
        postJson("/api/books", student, bookJson("X", "111", cat, 1)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Adding a book without logging in gives 401")
    void anonymous_cannotAddBook() throws Exception {
        postJson("/api/books", null, bookJson("X", "111", 1, 1)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("REQ-06: duplicate ISBN gives 409")
    void duplicateIsbn() throws Exception {
        long cat = newCategory("Computer Science");
        postJson("/api/books", librarian, bookJson("A", "111", cat, 1)).andExpect(status().isCreated());
        postJson("/api/books", librarian, bookJson("B", "111", cat, 1)).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("REQ-07: librarian updates a book")
    void updateBook() throws Exception {
        long cat = newCategory("Computer Science");
        long id = idOf(postJson("/api/books", librarian, bookJson("Old Title", "111", cat, 2)));
        putJson("/api/books/" + id, librarian, bookJson("New Title", "111", cat, 5))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New Title"))
                .andExpect(jsonPath("$.totalCopies").value(5));
    }

    @Test
    @DisplayName("REQ-08: removed book disappears from the catalogue but stays in the database (soft delete)")
    void removeBook() throws Exception {
        long cat = newCategory("Computer Science");
        long id = idOf(postJson("/api/books", librarian, bookJson("Gone", "111", cat, 2)));
        deleteReq("/api/books/" + id, librarian).andExpect(status().isNoContent());
        getReq("/api/books/" + id, null).andExpect(status().isNotFound());
        getReq("/api/books", null).andExpect(jsonPath("$", hasSize(0)));
        org.junit.jupiter.api.Assertions.assertTrue(books.findById(id).isPresent());
        org.junit.jupiter.api.Assertions.assertFalse(books.findById(id).get().isActive());
    }

    @Test
    @DisplayName("REQ-09/10: public search by title, author and ISBN; availableOnly filter")
    void searchBooks() throws Exception {
        long cat = newCategory("Computer Science");
        postJson("/api/books", librarian, bookJson("Java Programming", "978111", cat, 2));
        long id2 = idOf(postJson("/api/books", librarian, bookJson("Python Basics", "978222", cat, 1)));
        books.findById(id2).ifPresent(b -> {
            b.setAvailableCopies(0);
            books.save(b);
        });

        getReq("/api/books?q=java", null).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        getReq("/api/books?q=SOME AUTHOR", null).andExpect(jsonPath("$", hasSize(2)));
        getReq("/api/books?q=978222", null).andExpect(jsonPath("$", hasSize(1)));
        getReq("/api/books?availableOnly=true", null).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Java Programming"));
        getReq("/api/books?q=nothing-matches", null).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("REQ-11/12/13: category create, update, delete")
    void categoryCrud() throws Exception {
        long cat = newCategory("Theology");
        putJson("/api/categories/" + cat, librarian, "{\"name\":\"Religion\",\"description\":\"d\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Religion"));
        postJson("/api/categories", librarian, "{\"name\":\"Religion\"}").andExpect(status().isConflict());
        deleteReq("/api/categories/" + cat, librarian).andExpect(status().isNoContent());
        getReq("/api/categories", null).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("REQ-13: a category with books cannot be deleted")
    void deleteCategoryWithBooks() throws Exception {
        long cat = newCategory("Business");
        postJson("/api/books", librarian, bookJson("Marketing", "111", cat, 1));
        deleteReq("/api/categories/" + cat, librarian).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("REQ-14: view the books of one category (public)")
    void booksInCategory() throws Exception {
        long cs = newCategory("Computer Science");
        long biz = newCategory("Business");
        postJson("/api/books", librarian, bookJson("A", "111", cs, 1));
        postJson("/api/books", librarian, bookJson("B", "222", biz, 1));
        getReq("/api/categories/" + cs + "/books", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("A"));
    }
}
