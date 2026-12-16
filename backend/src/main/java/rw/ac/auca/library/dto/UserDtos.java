package rw.ac.auca.library.dto;

import rw.ac.auca.library.entity.Role;
import rw.ac.auca.library.entity.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserResponse(Long id, String fullName, String email, String studentNumber, String phone,
                               Role role, boolean active, LocalDateTime createdAt) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getStudentNumber(),
                    u.getPhone(), u.getRole(), u.isActive(), u.getCreatedAt());
        }
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 100) String fullName,
            @Size(max = 30) String phone) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 100) String newPassword) {
    }

    public record AdminCreateUserRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Email String email,
            @Size(max = 30) String studentNumber,
            @Size(max = 30) String phone,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotNull Role role) {
    }

    public record RoleChangeRequest(@NotNull Role role) {
    }

    public record ActiveChangeRequest(@NotNull Boolean active) {
    }
}
