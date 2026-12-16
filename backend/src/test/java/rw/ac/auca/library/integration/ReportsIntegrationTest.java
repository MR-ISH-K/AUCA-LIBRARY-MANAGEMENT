package rw.ac.auca.library.integration;

import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** FR-07 Library reports: REQ-29 to REQ-32. Numbers must match the real database records. */
class ReportsIntegrationTest extends IntegrationTestBase {

    private String librarian;
    private String admin;
    private String student;

    @BeforeEach
    void setUp() throws Exception {
        User s = createUser("s@auca.ac.rw", Role.STUDENT);
        createUser("s2@auca.ac.rw", Role.STUDENT);
        createUser("l@auca.ac.rw", Role.LIBRARIAN);
        createUser("a@auca.ac.rw", Role.ADMIN);
        student = login("s@auca.ac.rw");
        librarian = login("l@auca.ac.rw");
        admin = login("a@auca.ac.rw");

        Book b1 = createBook("111", 3);
        Book b2 = createBook("222", 2);
        createLoan(s, b1, LocalDate.now().minusDays(20), LocalDate.now().minusDays(6));  // overdue
        createLoan(s, b2, LocalDate.now().minusDays(2), LocalDate.now().plusDays(12));   // on time
    }

    @Test
    @DisplayName("REQ-32: statistics reflect the actual records")
    void stats() throws Exception {
        getReq("/api/reports/stats", admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudents").value(2))
                .andExpect(jsonPath("$.totalLibrarians").value(1))
                .andExpect(jsonPath("$.totalBooks").value(2))
                .andExpect(jsonPath("$.totalCopies").value(5))
                .andExpect(jsonPath("$.availableCopies").value(3))
                .andExpect(jsonPath("$.currentlyBorrowed").value(2))
                .andExpect(jsonPath("$.overdueBooks").value(1))
                .andExpect(jsonPath("$.pendingRequests").value(0))
                .andExpect(jsonPath("$.outstandingFines").value(0))
                .andExpect(jsonPath("$.totalReservations").value(0));
    }

    @Test
    @DisplayName("Rule 14: students cannot open reports (403)")
    void studentForbidden() throws Exception {
        getReq("/api/reports/stats", student).andExpect(status().isForbidden());
        getReq("/api/reports/inventory", student).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("REQ-29: borrowing report can be filtered by date")
    void borrowingReport() throws Exception {
        getReq("/api/reports/borrowing", librarian)
                .andExpect(jsonPath("$.totalBorrowings").value(2))
                .andExpect(jsonPath("$.stillActive").value(2));
        String from = LocalDate.now().minusDays(5).toString();
        String to = LocalDate.now().toString();
        getReq("/api/reports/borrowing?from=" + from + "&to=" + to, librarian)
                .andExpect(jsonPath("$.totalBorrowings").value(1))
                .andExpect(jsonPath("$.items", hasSize(1)));
    }

    @Test
    @DisplayName("REQ-30: overdue report lists only overdue loans with estimated fines")
    void overdueReport() throws Exception {
        getReq("/api/reports/overdue", librarian)
                .andExpect(jsonPath("$.totalOverdue").value(1))
                .andExpect(jsonPath("$.totalEstimatedFines").value(3000));
    }

    @Test
    @DisplayName("REQ-31: inventory report adds up copies")
    void inventoryReport() throws Exception {
        getReq("/api/reports/inventory", librarian)
                .andExpect(jsonPath("$.totalTitles").value(2))
                .andExpect(jsonPath("$.totalCopies").value(5))
                .andExpect(jsonPath("$.availableCopies").value(3))
                .andExpect(jsonPath("$.borrowedCopies").value(2));
    }
}
