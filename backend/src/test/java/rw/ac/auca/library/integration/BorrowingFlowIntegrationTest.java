package rw.ac.auca.library.integration;

import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** FR-04 Book borrowing: REQ-15 to REQ-19. */
class BorrowingFlowIntegrationTest extends IntegrationTestBase {

    private User student1;
    private User student2;
    private String s1;
    private String s2;
    private String librarian;
    private String admin;
    private Book book;

    @BeforeEach
    void setUp() throws Exception {
        student1 = createUser("s1@auca.ac.rw", Role.STUDENT);
        student2 = createUser("s2@auca.ac.rw", Role.STUDENT);
        createUser("l@auca.ac.rw", Role.LIBRARIAN);
        createUser("a@auca.ac.rw", Role.ADMIN);
        s1 = login("s1@auca.ac.rw");
        s2 = login("s2@auca.ac.rw");
        librarian = login("l@auca.ac.rw");
        admin = login("a@auca.ac.rw");
        book = createBook("111", 2);
    }

    private long request(String token, Book b) throws Exception {
        return idOf(postJson("/api/borrowing-requests", token, "{\"bookId\":" + b.getId() + "}").andExpect(status().isCreated()));
    }

    @Test
    @DisplayName("REQ-15: student submits a request - it is PENDING and stock is unchanged")
    void studentRequests() throws Exception {
        postJson("/api/borrowing-requests", s1, "{\"bookId\":" + book.getId() + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
        assertEquals(2, books.findById(book.getId()).orElseThrow().getAvailableCopies());
        getReq("/api/borrowing-requests/my", s1).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("Rule 1: a librarian cannot submit a borrowing request (403)")
    void librarianCannotRequest() throws Exception {
        postJson("/api/borrowing-requests", librarian, "{\"bookId\":" + book.getId() + "}").andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("A student cannot send two pending requests for the same book (409)")
    void duplicateRequest() throws Exception {
        request(s1, book);
        postJson("/api/borrowing-requests", s1, "{\"bookId\":" + book.getId() + "}").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("REQ-16/18 + Rule 4: approval creates a loan with a due date and decreases available copies")
    void approve() throws Exception {
        long requestId = request(s1, book);
        postJson("/api/borrowing-requests/" + requestId + "/approve", librarian, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.dueDate").value(LocalDate.now().plusDays(14).toString()));
        assertEquals(1, books.findById(book.getId()).orElseThrow().getAvailableCopies());

        // student sees it in the borrowing records (REQ-19) and a notification arrives
        getReq("/api/borrowings/my", s1).andExpect(jsonPath("$", hasSize(1)));
        getReq("/api/notifications", s1).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("Rule 2: a student cannot approve a request (403)")
    void studentCannotApprove() throws Exception {
        long requestId = request(s1, book);
        postJson("/api/borrowing-requests/" + requestId + "/approve", s2, "{}").andExpect(status().isForbidden());
        postJson("/api/borrowing-requests/" + requestId + "/approve", s1, "{}").andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Rule 2: an administrator can approve")
    void adminCanApprove() throws Exception {
        long requestId = request(s1, book);
        postJson("/api/borrowing-requests/" + requestId + "/approve", admin, "{}").andExpect(status().isOk());
    }

    @Test
    @DisplayName("A request cannot be approved twice (409)")
    void approveTwice() throws Exception {
        long requestId = request(s1, book);
        postJson("/api/borrowing-requests/" + requestId + "/approve", librarian, "{}").andExpect(status().isOk());
        postJson("/api/borrowing-requests/" + requestId + "/approve", librarian, "{}").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Rule 3: when copies run out, approval fails and a new request is refused")
    void noCopiesLeft() throws Exception {
        Book single = createBook("222", 1);
        long r1 = request(s1, single);
        long r2 = request(s2, single); // both requested while 1 copy was available
        postJson("/api/borrowing-requests/" + r1 + "/approve", librarian, "{}").andExpect(status().isOk());
        postJson("/api/borrowing-requests/" + r2 + "/approve", librarian, "{}").andExpect(status().isBadRequest());
        assertEquals(0, books.findById(single.getId()).orElseThrow().getAvailableCopies());
        postJson("/api/borrowing-requests", s2, "{\"bookId\":" + single.getId() + "}").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("REQ-17: rejection keeps stock and stores the reason")
    void reject() throws Exception {
        long requestId = request(s1, book);
        postJson("/api/borrowing-requests/" + requestId + "/reject", librarian, "{\"reason\":\"Reference only\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Reference only"));
        assertEquals(2, books.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    @DisplayName("Librarian lists pending requests")
    void librarianListsPending() throws Exception {
        request(s1, book);
        getReq("/api/borrowing-requests?status=PENDING", librarian).andExpect(jsonPath("$", hasSize(1)));
        getReq("/api/borrowing-requests", s1).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("REQ-18: the administrator can change the loan period")
    void adminChangesLoanPeriod() throws Exception {
        putJson("/api/settings", admin, "{\"loanDays\":7,\"finePerDay\":600}").andExpect(status().isOk());
        putJson("/api/settings", librarian, "{\"loanDays\":7,\"finePerDay\":600}").andExpect(status().isForbidden());
        long requestId = request(s1, book);
        postJson("/api/borrowing-requests/" + requestId + "/approve", librarian, "{}")
                .andExpect(jsonPath("$.dueDate").value(LocalDate.now().plusDays(7).toString()));
    }

    @Test
    @DisplayName("Rule 10: a student cannot open another student's borrowing record")
    void privacy() throws Exception {
        Borrowing loan = createLoan(student1, book, LocalDate.now(), LocalDate.now().plusDays(14));
        getReq("/api/borrowings/" + loan.getId(), s1).andExpect(status().isOk());
        getReq("/api/borrowings/" + loan.getId(), s2).andExpect(status().isForbidden());
        getReq("/api/borrowings/" + loan.getId(), librarian).andExpect(status().isOk());
        getReq("/api/borrowings/my", s2).andExpect(jsonPath("$", hasSize(0)));
    }
}
