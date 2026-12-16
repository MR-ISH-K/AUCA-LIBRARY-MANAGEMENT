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

/** FR-05 Returns and fines: REQ-20 to REQ-24. */
class ReturnsFinesIntegrationTest extends IntegrationTestBase {

    private User student;
    private String studentToken;
    private String librarian;
    private Book book;

    @BeforeEach
    void setUp() throws Exception {
        student = createUser("s@auca.ac.rw", Role.STUDENT);
        createUser("l@auca.ac.rw", Role.LIBRARIAN);
        studentToken = login("s@auca.ac.rw");
        librarian = login("l@auca.ac.rw");
        book = createBook("111", 2);
    }

    @Test
    @DisplayName("REQ-20/21: on-time return restores stock and creates no fine")
    void returnOnTime() throws Exception {
        Borrowing loan = createLoan(student, book, LocalDate.now().minusDays(3), LocalDate.now().plusDays(11));
        postJson("/api/borrowings/" + loan.getId() + "/return", librarian, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.fineId").doesNotExist());
        assertEquals(2, books.findById(book.getId()).orElseThrow().getAvailableCopies());
        getReq("/api/fines/my", studentToken).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("REQ-22: an overdue loan appears in the overdue list with an estimated fine")
    void overdueList() throws Exception {
        createLoan(student, book, LocalDate.now().minusDays(20), LocalDate.now().minusDays(6));
        getReq("/api/borrowings/overdue", librarian)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].overdue").value(true))
                .andExpect(jsonPath("$[0].daysOverdue").value(6))
                .andExpect(jsonPath("$[0].estimatedFine").value(3000));
        getReq("/api/borrowings/overdue", studentToken).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("REQ-23: late return creates a fine = 6 days x 500 RWF")
    void lateReturn_createsFine() throws Exception {
        Borrowing loan = createLoan(student, book, LocalDate.now().minusDays(20), LocalDate.now().minusDays(6));
        postJson("/api/borrowings/" + loan.getId() + "/return", librarian, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fineAmount").value(3000))
                .andExpect(jsonPath("$.fineStatus").value("UNPAID"));
        getReq("/api/fines/my", studentToken)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].amount").value(3000))
                .andExpect(jsonPath("$[0].daysOverdue").value(6));
    }

    @Test
    @DisplayName("REQ-23: the fine follows the rate configured by the administrator")
    void fineUsesConfiguredRate() throws Exception {
        createUser("a@auca.ac.rw", Role.ADMIN);
        putJson("/api/settings", login("a@auca.ac.rw"), "{\"loanDays\":14,\"finePerDay\":1000}").andExpect(status().isOk());
        Borrowing loan = createLoan(student, book, LocalDate.now().minusDays(10), LocalDate.now().minusDays(2));
        postJson("/api/borrowings/" + loan.getId() + "/return", librarian, "{}")
                .andExpect(jsonPath("$.fineAmount").value(2000));
    }

    @Test
    @DisplayName("Rule 6: returning the same loan twice gives 409 and stock is not increased twice")
    void doubleReturn() throws Exception {
        Borrowing loan = createLoan(student, book, LocalDate.now().minusDays(3), LocalDate.now().plusDays(11));
        postJson("/api/borrowings/" + loan.getId() + "/return", librarian, "{}").andExpect(status().isOk());
        postJson("/api/borrowings/" + loan.getId() + "/return", librarian, "{}").andExpect(status().isConflict());
        assertEquals(2, books.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    @DisplayName("Rule 14: a student cannot record a return (403)")
    void studentCannotReturn() throws Exception {
        Borrowing loan = createLoan(student, book, LocalDate.now().minusDays(3), LocalDate.now().plusDays(11));
        postJson("/api/borrowings/" + loan.getId() + "/return", studentToken, "{}").andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("REQ-24: librarian records the fine payment; paying twice gives 409")
    void payFine() throws Exception {
        Borrowing loan = createLoan(student, book, LocalDate.now().minusDays(20), LocalDate.now().minusDays(6));
        postJson("/api/borrowings/" + loan.getId() + "/return", librarian, "{}").andExpect(status().isOk());
        long fineId = json.readTree(getReq("/api/fines?status=UNPAID", librarian).andReturn().getResponse()
                .getContentAsString()).get(0).get("id").asLong();

        postJson("/api/fines/" + fineId + "/pay", librarian, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paidAt").isNotEmpty());
        postJson("/api/fines/" + fineId + "/pay", librarian, "{}").andExpect(status().isConflict());
        getReq("/api/fines?status=UNPAID", librarian).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("Rule 14: a student cannot record a fine payment (403)")
    void studentCannotPay() throws Exception {
        postJson("/api/fines/1/pay", studentToken, "{}").andExpect(status().isForbidden());
    }
}
