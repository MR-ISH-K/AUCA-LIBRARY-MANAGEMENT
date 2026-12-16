package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.dto.UserDtos.AdminCreateUserRequest;
import rw.ac.auca.library.dto.UserDtos.ChangePasswordRequest;
import rw.ac.auca.library.dto.UserDtos.UpdateProfileRequest;
import rw.ac.auca.library.dto.UserDtos.UserResponse;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.BadRequestException;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceTest {

    @Mock UserRepository users;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(users, encoder);
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    @DisplayName("REQ-04: student can update profile name and phone")
    void updateProfile() {
        User student = TestData.user(1L, Role.STUDENT);
        UserResponse r = service.updateProfile(student, new UpdateProfileRequest("New Name", "0788111111"));
        assertEquals("New Name", r.fullName());
        assertEquals("0788111111", r.phone());
    }

    @Test
    @DisplayName("REQ-04: password change needs the correct current password")
    void changePassword_wrongCurrent() {
        User student = TestData.user(1L, Role.STUDENT);
        student.setPasswordHash(encoder.encode("OldPassword1"));
        assertThrows(BadRequestException.class,
                () -> service.changePassword(student, new ChangePasswordRequest("wrong", "NewPassword1")));
    }

    @Test
    @DisplayName("REQ-04: password change stores a new hash")
    void changePassword_success() {
        User student = TestData.user(1L, Role.STUDENT);
        student.setPasswordHash(encoder.encode("OldPassword1"));
        service.changePassword(student, new ChangePasswordRequest("OldPassword1", "NewPassword1"));
        assertTrue(encoder.matches("NewPassword1", student.getPasswordHash()));
    }

    @Test
    @DisplayName("Admin can create a librarian account")
    void adminCreatesLibrarian() {
        UserResponse r = service.createUser(new AdminCreateUserRequest(
                "Lib Rarian", "lib@auca.ac.rw", null, null, "Password123", Role.LIBRARIAN));
        assertEquals(Role.LIBRARIAN, r.role());
    }

    @Test
    @DisplayName("Admin cannot create a user with a duplicate email")
    void adminCreate_duplicateEmail() {
        when(users.existsByEmailIgnoreCase("lib@auca.ac.rw")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.createUser(new AdminCreateUserRequest(
                "Lib Rarian", "lib@auca.ac.rw", null, null, "Password123", Role.LIBRARIAN)));
    }

    @Test
    @DisplayName("Admin can change another user's role")
    void changeRole() {
        User admin = TestData.user(1L, Role.ADMIN);
        User target = TestData.user(2L, Role.STUDENT);
        when(users.findById(2L)).thenReturn(Optional.of(target));
        assertEquals(Role.LIBRARIAN, service.changeRole(2L, Role.LIBRARIAN, admin).role());
    }

    @Test
    @DisplayName("Admin cannot change their own role")
    void changeOwnRole_rejected() {
        User admin = TestData.user(1L, Role.ADMIN);
        when(users.findById(1L)).thenReturn(Optional.of(admin));
        assertThrows(BadRequestException.class, () -> service.changeRole(1L, Role.STUDENT, admin));
    }

    @Test
    @DisplayName("Admin can deactivate a user but not themselves")
    void setActive() {
        User admin = TestData.user(1L, Role.ADMIN);
        User target = TestData.user(2L, Role.STUDENT);
        when(users.findById(2L)).thenReturn(Optional.of(target));
        when(users.findById(1L)).thenReturn(Optional.of(admin));
        assertFalse(service.setActive(2L, false, admin).active());
        assertThrows(BadRequestException.class, () -> service.setActive(1L, false, admin));
    }
}
