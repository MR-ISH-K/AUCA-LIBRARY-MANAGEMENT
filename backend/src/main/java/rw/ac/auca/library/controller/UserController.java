package rw.ac.auca.library.controller;

import rw.ac.auca.library.dto.UserDtos.ChangePasswordRequest;
import rw.ac.auca.library.dto.UserDtos.UpdateProfileRequest;
import rw.ac.auca.library.dto.UserDtos.UserResponse;
import rw.ac.auca.library.service.CurrentUserService;
import rw.ac.auca.library.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final CurrentUserService currentUser;
    private final UserService userService;

    public UserController(CurrentUserService currentUser, UserService userService) {
        this.currentUser = currentUser;
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me() {
        return UserResponse.from(currentUser.get());
    }

    @PutMapping
    public UserResponse update(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(currentUser.get(), request);
    }

    @PutMapping("/password")
    public Map<String, String> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(currentUser.get(), request);
        return Map.of("message", "Password changed.");
    }
}
