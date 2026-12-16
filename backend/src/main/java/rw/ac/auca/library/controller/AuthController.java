package rw.ac.auca.library.controller;

import rw.ac.auca.library.dto.AuthDtos.AuthResponse;
import rw.ac.auca.library.dto.AuthDtos.LoginRequest;
import rw.ac.auca.library.dto.AuthDtos.RegisterRequest;
import rw.ac.auca.library.dto.UserDtos.UserResponse;
import rw.ac.auca.library.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** JWT tokens are stateless: logging out means the client forgets the token (REQ-03). */
    @PostMapping("/logout")
    public Map<String, String> logout() {
        return Map.of("message", "Logged out successfully.");
    }
}
