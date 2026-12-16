package rw.ac.auca.library.integration;

import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** FR-01 User management: REQ-01 to REQ-05 plus role-based access. */
class AuthAndUserIntegrationTest extends IntegrationTestBase {

    private static final String REGISTER_BODY =
            "{\"fullName\":\"Jane Doe\",\"email\":\"jane@auca.ac.rw\",\"studentNumber\":\"28001\",\"password\":\"Password1!\"}";

    @Test
    @DisplayName("REQ-01: registration creates a STUDENT and stores a BCrypt hash")
    void register_andLogin() throws Exception {
        postJson("/api/auth/register", null, REGISTER_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"));

        User saved = users.findByEmailIgnoreCase("jane@auca.ac.rw").orElseThrow();
        assertNotEquals("Password1!", saved.getPasswordHash());
        assertEquals(true, encoder.matches("Password1!", saved.getPasswordHash()));

        postJson("/api/auth/login", null, "{\"email\":\"jane@auca.ac.rw\",\"password\":\"Password1!\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("jane@auca.ac.rw"));
    }

    @Test
    @DisplayName("Security: public registration cannot create an administrator")
    void register_cannotChooseRole() throws Exception {
        String body = "{\"fullName\":\"Evil\",\"email\":\"evil@auca.ac.rw\",\"password\":\"Password1!\",\"role\":\"ADMIN\"}";
        postJson("/api/auth/register", null, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    @DisplayName("REQ-01: duplicate email gives 409")
    void register_duplicate() throws Exception {
        postJson("/api/auth/register", null, REGISTER_BODY).andExpect(status().isCreated());
        postJson("/api/auth/register", null, REGISTER_BODY.replace("28001", "28002")).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("REQ-01: invalid input gives 400")
    void register_validation() throws Exception {
        postJson("/api/auth/register", null, "{\"fullName\":\"\",\"email\":\"not-an-email\",\"password\":\"123\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("REQ-02: wrong password gives 401")
    void login_wrongPassword() throws Exception {
        createUser("s@auca.ac.rw", Role.STUDENT);
        postJson("/api/auth/login", null, "{\"email\":\"s@auca.ac.rw\",\"password\":\"WrongPass1\"}")
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Security: protected endpoints need a token (401 without one)")
    void protectedEndpoint_withoutToken() throws Exception {
        getReq("/api/users/me", null).andExpect(status().isUnauthorized());
        getReq("/api/users/me", "not.a.valid.token").andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("REQ-03: logout endpoint responds OK for a logged-in user")
    void logout() throws Exception {
        createUser("s@auca.ac.rw", Role.STUDENT);
        postJson("/api/auth/logout", login("s@auca.ac.rw"), "{}").andExpect(status().isOk());
    }

    @Test
    @DisplayName("REQ-04: a user can view and update their profile")
    void profile() throws Exception {
        createUser("s@auca.ac.rw", Role.STUDENT);
        String token = login("s@auca.ac.rw");
        getReq("/api/users/me", token).andExpect(status().isOk()).andExpect(jsonPath("$.email").value("s@auca.ac.rw"));
        putJson("/api/users/me", token, "{\"fullName\":\"New Name\",\"phone\":\"0788123456\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("New Name"))
                .andExpect(jsonPath("$.phone").value("0788123456"));
    }

    @Test
    @DisplayName("Rule 14: students cannot use administrator endpoints")
    void student_cannotAccessAdmin() throws Exception {
        createUser("s@auca.ac.rw", Role.STUDENT);
        getReq("/api/admin/users", login("s@auca.ac.rw")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Rule 14: librarians cannot use administrator endpoints")
    void librarian_cannotAccessAdmin() throws Exception {
        createUser("l@auca.ac.rw", Role.LIBRARIAN);
        getReq("/api/admin/users", login("l@auca.ac.rw")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Admin creates a librarian, who can then log in; admin can change roles")
    void admin_managesUsers() throws Exception {
        createUser("a@auca.ac.rw", Role.ADMIN);
        String admin = login("a@auca.ac.rw");

        postJson("/api/admin/users", admin,
                "{\"fullName\":\"New Lib\",\"email\":\"newlib@auca.ac.rw\",\"password\":\"Password1!\",\"role\":\"LIBRARIAN\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("LIBRARIAN"));
        login("newlib@auca.ac.rw");

        User student = createUser("s@auca.ac.rw", Role.STUDENT);
        putJson("/api/admin/users/" + student.getId() + "/role", admin, "{\"role\":\"LIBRARIAN\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("LIBRARIAN"));
        getReq("/api/admin/users?role=LIBRARIAN", admin).andExpect(status().isOk());
    }

    @Test
    @DisplayName("A deactivated account's token stops working immediately")
    void deactivatedUser_isLockedOut() throws Exception {
        createUser("a@auca.ac.rw", Role.ADMIN);
        User student = createUser("s@auca.ac.rw", Role.STUDENT);
        String studentToken = login("s@auca.ac.rw");
        putJson("/api/admin/users/" + student.getId() + "/active", login("a@auca.ac.rw"), "{\"active\":false}")
                .andExpect(status().isOk());
        getReq("/api/users/me", studentToken).andExpect(status().isUnauthorized());
    }
}
