package rw.ac.auca.library.config;

import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Category;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.repository.BookRepository;
import rw.ac.auca.library.repository.CategoryRepository;
import rw.ac.auca.library.repository.UserRepository;
import rw.ac.auca.library.service.SettingsService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Inserts sample data for local development ONLY when the tables are empty.
 * It never overwrites or deletes anything. Turn it off with app.seed.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private final UserRepository users;
    private final CategoryRepository categories;
    private final BookRepository books;
    private final PasswordEncoder encoder;
    private final SettingsService settings;

    public DataSeeder(UserRepository users, CategoryRepository categories, BookRepository books,
                      PasswordEncoder encoder, SettingsService settings) {
        this.users = users;
        this.categories = categories;
        this.books = books;
        this.encoder = encoder;
        this.settings = settings;
    }

    @Override
    public void run(String... args) {
        if (users.count() == 0) {
            createUser("System Administrator", "admin@auca.ac.rw", null, Role.ADMIN, "Admin@12345");
            createUser("Grace Librarian", "librarian@auca.ac.rw", null, Role.LIBRARIAN, "Librarian@12345");
            createUser("Sample Student", "student@auca.ac.rw", "28244", Role.STUDENT, "Student@12345");
        }
        if (categories.count() == 0) {
            Map<String, Category> cat = new LinkedHashMap<>();
            String[][] names = {
                    {"Computer Science", "Programming, algorithms and software engineering"},
                    {"Information Technology", "Networks, systems and IT management"},
                    {"Business", "Management, marketing and entrepreneurship"},
                    {"Mathematics", "Pure and applied mathematics"},
                    {"Accounting", "Financial and managerial accounting"},
                    {"Theology", "Religion, ministry and Christian living"},
                    {"Engineering", "Engineering principles and design"},
                    {"Literature", "Novels, plays and poetry"},
                    {"Research", "Research methods and academic writing"}};
            for (String[] n : names) {
                Category c = new Category();
                c.setName(n[0]);
                c.setDescription(n[1]);
                cat.put(n[0], categories.save(c));
            }
            if (books.count() == 0) {
                book(cat.get("Computer Science"), "Introduction to Algorithms", "Cormen, Leiserson, Rivest, Stein", "9780262046305", "MIT Press", 2022, 4, "A comprehensive introduction to modern algorithms.");
                book(cat.get("Computer Science"), "Clean Code", "Robert C. Martin", "9780132350884", "Prentice Hall", 2008, 3, "A handbook of agile software craftsmanship.");
                book(cat.get("Computer Science"), "Operating System Concepts", "Silberschatz, Galvin, Gagne", "9781119456339", "Wiley", 2018, 2, "Core concepts of operating systems.");
                book(cat.get("Information Technology"), "Computer Networking: A Top-Down Approach", "Kurose and Ross", "9780136681557", "Pearson", 2021, 3, "Networking explained from the application layer down.");
                book(cat.get("Business"), "Principles of Marketing", "Kotler and Armstrong", "9780135766934", "Pearson", 2020, 2, "Foundations of modern marketing.");
                book(cat.get("Mathematics"), "Calculus: Early Transcendentals", "James Stewart", "9781285741550", "Cengage", 2015, 3, "A standard calculus textbook.");
                book(cat.get("Accounting"), "Financial Accounting", "Weygandt, Kimmel, Kieso", "9781119491996", "Wiley", 2018, 2, "Introduction to financial accounting.");
                book(cat.get("Theology"), "Steps to Christ", "Ellen G. White", "9780816300001", "Pacific Press", 1892, 1, "Sample book with ONE copy: use it to test reservations.");
                book(cat.get("Engineering"), "Engineering Mechanics: Statics", "R. C. Hibbeler", "9780133918922", "Pearson", 2016, 2, "Statics for engineering students.");
                book(cat.get("Literature"), "Things Fall Apart", "Chinua Achebe", "9780385474542", "Anchor Books", 1958, 3, "A classic African novel.");
                book(cat.get("Research"), "Research Methods for Business Students", "Saunders, Lewis, Thornhill", "9781292208787", "Pearson", 2019, 2, "A guide to planning and writing research.");
            }
        }
        // Make sure the two configurable values exist in the database (loan days / fine per day).
        settings.update(settings.getLoanDays(), settings.getFinePerDay());
    }

    private void createUser(String name, String email, String studentNumber, Role role, String password) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setStudentNumber(studentNumber);
        u.setRole(role);
        u.setPasswordHash(encoder.encode(password));
        u.setActive(true);
        users.save(u);
    }

    private void book(Category category, String title, String author, String isbn, String publisher,
                      int year, int copies, String description) {
        Book b = new Book();
        b.setCategory(category);
        b.setTitle(title);
        b.setAuthor(author);
        b.setIsbn(isbn);
        b.setPublisher(publisher);
        b.setPublicationYear(year);
        b.setTotalCopies(copies);
        b.setAvailableCopies(copies);
        b.setDescription(description);
        books.save(b);
    }
}
