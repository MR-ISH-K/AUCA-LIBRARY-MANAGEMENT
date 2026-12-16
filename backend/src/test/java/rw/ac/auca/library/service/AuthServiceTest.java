package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.AuthDtos.AuthResponse;
import rw.ac.auca.library.dto.AuthDtos.LoginRequest;
import rw.ac.auca.library.dto.AuthDtos.RegisterRequest;
import rw.ac.auca.library.dto.UserDtos.UserResponse;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.repository.UserRepository;
import rw.ac.auca.library.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock UserRepository users;
    @Mock JwtService jwtService;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, encoder, jwtService);
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    private RegisterRequest registerRequest() {
        return new RegisterRequest("Jane Doe", "Jane@auca.ac.rw", "28001", "0788000000", "Password1!");
    }

    @Test
    @DisplayName("REQ-01: register creates a STUDENT with a hashed password")
    void register_createsStudentWithHashedPassword() {
        UserResponse response = service.register(registerRequest());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        User saved = captor.getValue();
        assertEquals(Role.STUDENT, saved.getRole());
        assertEquals("jane@auca.ac.rw", saved.getEmail());
        assertNotEquals("Password1!", saved.getPasswordHash());
        assertTrue(encoder.matches("Password1!", saved.getPasswordHash()));
        assertEquals(Role.STUDENT, response.role());
    }

    @Test
    @DisplayName("REQ-01: duplicate email is rejected")
    void register_duplicateEmail_throwsConflict() {
        when(users.existsByEmailIgnoreCase("jane@auca.ac.rw")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.register(registerRequest()));
        verify(users, never()).save(any(User.class));
    }

    @Test
    @DisplayName("REQ-01: duplicate student number is rejected")
    void register_duplicateStudentNumber_throwsConflict() {
        when(users.existsByStudentNumber("28001")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.register(registerRequest()));
    }

    @Test
    @DisplayName("REQ-02: login with correct password returns a token")
    void login_success() {
        User u = new User();
        u.setEmail("jane@auca.ac.rw");
        u.setPasswordHash(encoder.encode("Password1!"));
        u.setRole(Role.STUDENT);
        u.setActive(true);
        u.setFullName("Jane");
        when(users.findByEmailIgnoreCase("jane@auca.ac.rw")).thenReturn(Optional.of(u));
        when(jwtService.generateToken(u)).thenReturn("token-123");

        AuthResponse response = service.login(new LoginRequest("jane@auca.ac.rw", "Password1!"));

        assertEquals("token-123", response.token());
        assertEquals("jane@auca.ac.rw", response.user().email());
    }

    @Test
    @DisplayName("REQ-02: wrong password is rejected")
    void login_wrongPassword() {
        User u = new User();
        u.setEmail("jane@auca.ac.rw");
        u.setPasswordHash(encoder.encode("Password1!"));
        u.setRole(Role.STUDENT);
        u.setActive(true);
        when(users.findByEmailIgnoreCase("jane@auca.ac.rw")).thenReturn(Optional.of(u));
        assertThrows(BadCredentialsException.class,
                () -> service.login(new LoginRequest("jane@auca.ac.rw", "wrong")));
    }

    @Test
    @DisplayName("REQ-02: unknown email is rejected with the same message")
    void login_unknownEmail() {
        when(users.findByEmailIgnoreCase("nobody@auca.ac.rw")).thenReturn(Optional.empty());
        assertThrows(BadCredentialsException.class,
                () -> service.login(new LoginRequest("nobody@auca.ac.rw", "x")));
    }

    @Test
    @DisplayName("REQ-02: deactivated account cannot log in")
    void login_inactiveUser() {
        User u = new User();
        u.setEmail("jane@auca.ac.rw");
        u.setPasswordHash(encoder.encode("Password1!"));
        u.setRole(Role.STUDENT);
        u.setActive(false);
        when(users.findByEmailIgnoreCase("jane@auca.ac.rw")).thenReturn(Optional.of(u));
        assertThrows(BadCredentialsException.class,
                () -> service.login(new LoginRequest("jane@auca.ac.rw", "Password1!")));
    }
}
