package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.UserDtos.AdminCreateUserRequest;
import rw.ac.auca.library.dto.UserDtos.ChangePasswordRequest;
import rw.ac.auca.library.dto.UserDtos.UpdateProfileRequest;
import rw.ac.auca.library.dto.UserDtos.UserResponse;
import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.BadRequestException;
import rw.ac.auca.library.exception.ConflictException;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Profile (REQ-04) and administrator user management. */
@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse updateProfile(User current, UpdateProfileRequest request) {
        current.setFullName(request.fullName().trim());
        current.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        return UserResponse.from(users.save(current));
    }

    @Transactional
    public void changePassword(User current, ChangePasswordRequest request) {
        if (!passwordEncoder.matches(request.currentPassword(), current.getPasswordHash())) {
            throw new BadRequestException("Your current password is incorrect.");
        }
        current.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        users.save(current);
    }

    // ---------------- administrator functions ----------------

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(Role role) {
        List<User> list = role == null ? users.findAllByOrderByFullNameAsc() : users.findByRoleOrderByFullNameAsc(role);
        return list.stream().map(UserResponse::from).toList();
    }

    /** Only administrators reach this method. It is the ONLY way to create librarians and administrators. */
    @Transactional
    public UserResponse createUser(AdminCreateUserRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        String studentNumber = request.studentNumber() == null || request.studentNumber().isBlank()
                ? null : request.studentNumber().trim();
        if (studentNumber != null && users.existsByStudentNumber(studentNumber)) {
            throw new ConflictException("An account with this student number already exists.");
        }
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setStudentNumber(studentNumber);
        user.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setActive(true);
        return UserResponse.from(users.save(user));
    }

    @Transactional
    public UserResponse changeRole(Long id, Role newRole, User admin) {
        User target = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (target.getId().equals(admin.getId())) {
            throw new BadRequestException("You cannot change your own role.");
        }
        target.setRole(newRole);
        return UserResponse.from(users.save(target));
    }

    @Transactional
    public UserResponse setActive(Long id, boolean active, User admin) {
        User target = users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (target.getId().equals(admin.getId())) {
            throw new BadRequestException("You cannot deactivate your own account.");
        }
        target.setActive(active);
        return UserResponse.from(users.save(target));
    }
}
