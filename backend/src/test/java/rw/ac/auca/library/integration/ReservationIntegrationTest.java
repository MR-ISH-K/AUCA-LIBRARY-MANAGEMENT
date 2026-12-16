package rw.ac.auca.library.integration;

import rw.ac.auca.library.entity.Book;
import rw.ac.auca.library.entity.Borrowing;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** FR-06 Reservations and notifications: REQ-25 to REQ-28. */
class ReservationIntegrationTest extends IntegrationTestBase {

    private User holder;
    private String waiting1;
    private String waiting2;
    private String librarian;
    private Book book;
    private Borrowing loan;

    @BeforeEach
    void setUp() throws Exception {
        holder = createUser("holder@auca.ac.rw", Role.STUDENT);
        createUser("w1@auca.ac.rw", Role.STUDENT);
        createUser("w2@auca.ac.rw", Role.STUDENT);
        createUser("l@auca.ac.rw", Role.LIBRARIAN);
        waiting1 = login("w1@auca.ac.rw");
        waiting2 = login("w2@auca.ac.rw");
        librarian = login("l@auca.ac.rw");
        book = createBook("111", 1);
        loan = createLoan(holder, book, LocalDate.now().minusDays(2), LocalDate.now().plusDays(12)); // 0 copies left
    }

    @Test
    @DisplayName("REQ-25/27: reserve an unavailable book and see it in 'my reservations'")
    void reserve() throws Exception {
        postJson("/api/reservations", waiting1, "{\"bookId\":" + book.getId() + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WAITING"));
        getReq("/api/reservations/my", waiting1).andExpect(jsonPath("$", hasSize(1)));
        getReq("/api/reservations/my", waiting2).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("REQ-25: an available book cannot be reserved (400)")
    void reserveAvailableBook() throws Exception {
        Book free = createBook("222", 2);
        postJson("/api/reservations", waiting1, "{\"bookId\":" + free.getId() + "}").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Duplicate reservation gives 409")
    void duplicateReservation() throws Exception {
        postJson("/api/reservations", waiting1, "{\"bookId\":" + book.getId() + "}").andExpect(status().isCreated());
        postJson("/api/reservations", waiting1, "{\"bookId\":" + book.getId() + "}").andExpect(status().isConflict());
    }

    @Test
    @DisplayName("REQ-26 + Rules 9/10: students cancel their own reservation but not someone else's")
    void cancel() throws Exception {
        long id = idOf(postJson("/api/reservations", waiting1, "{\"bookId\":" + book.getId() + "}"));
        postJson("/api/reservations/" + id + "/cancel", waiting2, "{}").andExpect(status().isForbidden());
        postJson("/api/reservations/" + id + "/cancel", waiting1, "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("REQ-28: when the book is returned, the FIRST student in the queue is notified")
    void returnNotifiesFirstInQueue() throws Exception {
        postJson("/api/reservations", waiting1, "{\"bookId\":" + book.getId() + "}").andExpect(status().isCreated());
        Thread.sleep(5); // make sure the second reservation is clearly later
        postJson("/api/reservations", waiting2, "{\"bookId\":" + book.getId() + "}").andExpect(status().isCreated());

        postJson("/api/borrowings/" + loan.getId() + "/return", librarian, "{}").andExpect(status().isOk());

        getReq("/api/reservations/my", waiting1).andExpect(jsonPath("$[0].status").value("READY"));
        getReq("/api/reservations/my", waiting2).andExpect(jsonPath("$[0].status").value("WAITING"));
        getReq("/api/notifications", waiting1)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].message").value(containsString("now available")));
        getReq("/api/notifications", waiting2).andExpect(jsonPath("$", hasSize(0)));
        getReq("/api/notifications/unread-count", waiting1).andExpect(jsonPath("$.count").value(1));
    }

    @Test
    @DisplayName("Notifications can be marked as read, and only by their owner")
    void markNotificationRead() throws Exception {
        postJson("/api/reservations", waiting1, "{\"bookId\":" + book.getId() + "}");
        postJson("/api/borrowings/" + loan.getId() + "/return", librarian, "{}");
        long nid = json.readTree(getReq("/api/notifications", waiting1).andReturn().getResponse()
                .getContentAsString()).get(0).get("id").asLong();
        postJson("/api/notifications/" + nid + "/read", waiting2, "{}").andExpect(status().isNotFound());
        postJson("/api/notifications/" + nid + "/read", waiting1, "{}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.seen").value(true));
        getReq("/api/notifications/unread-count", waiting1).andExpect(jsonPath("$.count").value(0));
    }
}
