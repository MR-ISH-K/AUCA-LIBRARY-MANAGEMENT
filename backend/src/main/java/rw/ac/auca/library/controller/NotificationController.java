package rw.ac.auca.library.controller;

import rw.ac.auca.library.dto.NotificationDtos.NotificationResponse;
import rw.ac.auca.library.service.CurrentUserService;
import rw.ac.auca.library.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;
    private final CurrentUserService currentUser;

    public NotificationController(NotificationService service, CurrentUserService currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<NotificationResponse> list() {
        return service.listFor(currentUser.get());
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount() {
        return Map.of("count", service.unreadCount(currentUser.get()));
    }

    @PostMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id) {
        return service.markRead(id, currentUser.get());
    }

    @PostMapping("/read-all")
    public Map<String, String> markAllRead() {
        service.markAllRead(currentUser.get());
        return Map.of("message", "All notifications marked as read.");
    }
}
