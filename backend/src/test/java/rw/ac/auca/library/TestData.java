package rw.ac.auca.library;

import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Category;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Small helpers that build test objects, plus a fixed clock so dates are predictable. */
public final class TestData {

    public static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-10T08:00:00Z"), ZoneOffset.UTC);
    public static final LocalDate TODAY = LocalDate.of(2026, 3, 10);

    private TestData() {
    }

    public static User user(Long id, Role role) {
        User u = new User();
        u.setId(id);
        u.setFullName("User " + id);
        u.setEmail("user" + id + "@auca.ac.rw");
        u.setStudentNumber(role == Role.STUDENT ? "S" + id : null);
        u.setPasswordHash("hash");
        u.setRole(role);
        u.setActive(true);
        return u;
    }

    public static Category category(Long id, String name) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        return c;
    }

    public static Book book(Long id, int total, int available) {
        Book b = new Book();
        b.setId(id);
        b.setTitle("Book " + id);
        b.setAuthor("Author");
        b.setIsbn("ISBN-" + id);
        b.setCategory(category(1L, "Computer Science"));
        b.setTotalCopies(total);
        b.setAvailableCopies(available);
        b.setActive(true);
        return b;
    }
}
