package rw.ac.auca.library.service;

import rw.ac.auca.library.TestData;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";

    @Test
    @DisplayName("A generated token can be read back")
    void roundTrip() {
        JwtService jwt = new JwtService(SECRET, 30);
        String token = jwt.generateToken(TestData.user(1L, Role.STUDENT));
        assertEquals("user1@auca.ac.rw", jwt.extractEmail(token));
    }

    @Test
    @DisplayName("A tampered token is rejected")
    void tampered() {
        JwtService jwt = new JwtService(SECRET, 30);
        String token = jwt.generateToken(TestData.user(1L, Role.STUDENT));
        assertThrows(JwtException.class, () -> jwt.extractEmail(token + "x"));
    }

    @Test
    @DisplayName("A token signed with a different secret is rejected")
    void wrongSecret() {
        String token = new JwtService("another-secret-another-secret-123456", 30)
                .generateToken(TestData.user(1L, Role.STUDENT));
        assertThrows(JwtException.class, () -> new JwtService(SECRET, 30).extractEmail(token));
    }

    @Test
    @DisplayName("An expired token is rejected")
    void expired() {
        JwtService jwt = new JwtService(SECRET, -1);
        String token = jwt.generateToken(TestData.user(1L, Role.STUDENT));
        assertThrows(JwtException.class, () -> jwt.extractEmail(token));
    }

    @Test
    @DisplayName("A secret shorter than 32 characters is refused at start-up")
    void shortSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtService("short", 30));
    }
}
