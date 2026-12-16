package rw.ac.auca.library.service;

import rw.ac.auca.library.dto.NotificationDtos.NotificationResponse;
import rw.ac.auca.library.entity.Notification;
import rw.ac.auca.library.entity.User;
import rw.ac.auca.library.exception.ResourceNotFoundException;
import rw.ac.auca.library.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** In-app notifications shown on the user's dashboard. */
@Service
public class NotificationService {

    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional
    public void notify(User user, String message) {
        Notification n = new Notification();
        n.setUser(user);
        n.setMessage(message);
        notifications.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listFor(User user) {
        return notifications.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(User user) {
        return notifications.countByUserIdAndSeenFalse(user.getId());
    }

    @Transactional
    public NotificationResponse markRead(Long id, User user) {
        Notification n = notifications.findById(id)
                .filter(x -> x.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        n.setSeen(true);
        return NotificationResponse.from(notifications.save(n));
    }

    @Transactional
    public void markAllRead(User user) {
        List<Notification> list = notifications.findByUserIdOrderByCreatedAtDesc(user.getId());
        list.forEach(n -> n.setSeen(true));
        notifications.saveAll(list);
    }
}
