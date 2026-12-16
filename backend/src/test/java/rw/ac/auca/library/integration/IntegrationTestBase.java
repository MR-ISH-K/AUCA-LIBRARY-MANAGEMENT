package rw.ac.auca.library.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.BorrowingStatus;
import rw.ac.auca.library.entity.Category;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.BorrowingRepository;
import rw.ac.auca.library.repository.CategoryRepository;
import rw.ac.auca.library.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Shared setup for integration tests. They start the whole Spring application with the "test" profile,
 * which uses an in-memory H2 database, so your real PostgreSQL database is never touched.
 * Every test runs inside a transaction that is rolled back afterwards, so tests do not affect each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class IntegrationTestBase {

    protected static final String PASSWORD = "Password1!";

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected UserRepository users;
    @Autowired protected CategoryRepository categories;
    @Autowired protected BookRepository books;
    @Autowired protected BorrowingRepository borrowings;
    @Autowired protected PasswordEncoder encoder;

    // ---------- data helpers ----------

    protected User createUser(String email, Role role) {
        User u = new User();
        u.setFullName("Test " + role.name());
        u.setEmail(email);
        u.setStudentNumber(role == Role.STUDENT ? "SN-" + email : null);
        u.setPasswordHash(encoder.encode(PASSWORD));
        u.setRole(role);
        u.setActive(true);
        return users.save(u);
    }

    protected Category createCategory(String name) {
        Category c = new Category();
        c.setName(name);
        return categories.save(c);
    }

    protected Book createBook(String isbn, int copies) {
        Book b = new Book();
        b.setTitle("Title " + isbn);
        b.setAuthor("Author " + isbn);
        b.setIsbn(isbn);
        b.setCategory(categories.findAll().stream().findFirst().orElseGet(() -> createCategory("General")));
        b.setTotalCopies(copies);
        b.setAvailableCopies(copies);
        return books.save(b);
    }

    /** Creates an ACTIVE loan directly in the database (and takes one copy out of stock). */
    protected Borrowing createLoan(User student, Book book, LocalDate borrowDate, LocalDate dueDate) {
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        books.save(book);
        Borrowing b = new Borrowing();
        b.setStudent(student);
        b.setBook(book);
        b.setBorrowDate(borrowDate);
        b.setDueDate(dueDate);
        b.setStatus(BorrowingStatus.ACTIVE);
        return borrowings.save(b);
    }

    // ---------- HTTP helpers ----------

    protected String login(String email) throws Exception {
        String body = json.writeValueAsString(java.util.Map.of("email", email, "password", PASSWORD));
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }

    private ResultActions call(MockHttpServletRequestBuilder builder, String token) throws Exception {
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(builder);
    }

    protected ResultActions getReq(String url, String token) throws Exception {
        return call(get(url), token);
    }

    protected ResultActions postJson(String url, String token, String body) throws Exception {
        return call(post(url).contentType(MediaType.APPLICATION_JSON).content(body), token);
    }

    protected ResultActions putJson(String url, String token, String body) throws Exception {
        return call(put(url).contentType(MediaType.APPLICATION_JSON).content(body), token);
    }

    protected ResultActions deleteReq(String url, String token) throws Exception {
        return call(delete(url), token);
    }

    protected long idOf(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }
}
