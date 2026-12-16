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
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registration and login (REQ-01, REQ-02). */
@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** Public registration ALWAYS creates a STUDENT. Nobody can make themselves librarian or admin here. */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        String studentNumber = blankToNull(request.studentNumber());
        if (studentNumber != null && users.existsByStudentNumber(studentNumber)) {
            throw new ConflictException("An account with this student number already exists.");
        }
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setStudentNumber(studentNumber);
        user.setPhone(blankToNull(request.phone()));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.STUDENT);
        user.setActive(true);
        return UserResponse.from(users.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));
        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password.");
        }
        return new AuthResponse(jwtService.generateToken(user), UserResponse.from(user));
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
