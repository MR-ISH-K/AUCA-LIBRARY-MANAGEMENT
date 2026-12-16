package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.dto.UserDtos.AdminCreateUserRequest;
import rw.ac.auca.library.dto.UserDtos.UpdateProfileRequest;
import rw.ac.auca.library.dto.UserDtos.UserResponse;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceGapTest {

    @Mock UserRepository users;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(users, encoder);
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    @DisplayName("updateProfile: null phone is stored as null")
    void updateProfile_nullPhone() {
        User student = TestData.user(1L, Role.STUDENT);
        UserResponse r = service.updateProfile(student, new UpdateProfileRequest("New Name", null));
        assertNull(r.phone());
    }

    @Test
    @DisplayName("updateProfile: blank phone is stored as null")
    void updateProfile_blankPhone() {
        User student = TestData.user(1L, Role.STUDENT);
        UserResponse r = service.updateProfile(student, new UpdateProfileRequest("New Name", "   "));
        assertNull(r.phone());
    }

    @Test
    @DisplayName("listUsers: null role returns all users")
    void listUsers_allRoles() {
        User student = TestData.user(2L, Role.STUDENT);
        when(users.findAllByOrderByFullNameAsc()).thenReturn(List.of(student));
        List<UserResponse> result = service.listUsers(null);
        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).id());
    }

    @Test
    @DisplayName("listUsers: a role filters users by that role")
    void listUsers_byRole() {
        User librarian = TestData.user(3L, Role.LIBRARIAN);
        when(users.findByRoleOrderByFullNameAsc(Role.LIBRARIAN)).thenReturn(List.of(librarian));
        List<UserResponse> result = service.listUsers(Role.LIBRARIAN);
        assertEquals(1, result.size());
        assertEquals(Role.LIBRARIAN, result.get(0).role());
    }

    @Test
    @DisplayName("createUser: duplicate student number is rejected")
    void createUser_duplicateStudentNumber() {
        when(users.existsByStudentNumber("S123")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.createUser(new AdminCreateUserRequest(
                "Stu Dent", "stu@auca.ac.rw", "S123", null, "Password123", Role.STUDENT)));
    }

    @Test
    @DisplayName("createUser: unique student number and phone are trimmed and saved")
    void createUser_withStudentNumberAndPhone() {
        UserResponse r = service.createUser(new AdminCreateUserRequest(
                "Stu Dent", "stu@auca.ac.rw", " S123 ", " 0788222222 ", "Password123", Role.STUDENT));
        assertEquals("S123", r.studentNumber());
        assertEquals("0788222222", r.phone());
    }

    @Test
    @DisplayName("createUser: blank student number and blank phone are stored as null")
    void createUser_blankStudentNumberAndPhone() {
        UserResponse r = service.createUser(new AdminCreateUserRequest(
                "Lib Rarian", "lib@auca.ac.rw", "  ", "  ", "Password123", Role.LIBRARIAN));
        assertNull(r.studentNumber());
        assertNull(r.phone());
    }

    @Test
    @DisplayName("changeRole: unknown user id throws ResourceNotFoundException")
    void changeRole_notFound() {
        User admin = TestData.user(1L, Role.ADMIN);
        when(users.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.changeRole(99L, Role.LIBRARIAN, admin));
    }

    @Test
    @DisplayName("setActive: unknown user id throws ResourceNotFoundException")
    void setActive_notFound() {
        User admin = TestData.user(1L, Role.ADMIN);
        when(users.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.setActive(99L, false, admin));
    }
}
