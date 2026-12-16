package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.AuthDtos.RegisterRequest;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceGapTest {

    @Mock UserRepository users;
    @Mock JwtService jwtService;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, encoder, jwtService);
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    private User registerAndCapture(RegisterRequest request) {
        service.register(request);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("D3a/R4: null student number and phone are saved as null without a student number lookup")
    void register_nullStudentNumberAndPhone_savedAsNull() {
        User saved = registerAndCapture(new RegisterRequest("Jane Doe", "jane@auca.ac.rw", null, null, "Password1!"));

        assertNull(saved.getStudentNumber());
        assertNull(saved.getPhone());
        assertEquals(Role.STUDENT, saved.getRole());
        verify(users, never()).existsByStudentNumber(anyString());
    }

    @Test
    @DisplayName("D3b/D3c/R4: blank student number and phone are saved as null without a student number lookup")
    void register_blankStudentNumberAndPhone_savedAsNull() {
        User saved = registerAndCapture(new RegisterRequest("Jane Doe", "jane@auca.ac.rw", "   ", "  ", "Password1!"));

        assertNull(saved.getStudentNumber());
        assertNull(saved.getPhone());
        verify(users, never()).existsByStudentNumber(anyString());
    }

    @Test
    @DisplayName("D3c: padded student number and phone are trimmed before saving")
    void register_paddedStudentNumberAndPhone_trimmed() {
        User saved = registerAndCapture(new RegisterRequest("Jane Doe", "jane@auca.ac.rw", " 28001 ", " 0788000000 ", "Password1!"));

        assertEquals("28001", saved.getStudentNumber());
        assertEquals("0788000000", saved.getPhone());
        verify(users).existsByStudentNumber("28001");
    }
}
