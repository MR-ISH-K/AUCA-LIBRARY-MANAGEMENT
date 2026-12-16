package rw.ac.auca.library.dto;

import rw.ac.auca.library.entity.Notification;

import java.time.LocalDateTime;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationResponse(Long id, String message, boolean seen, LocalDateTime createdAt) {
        public static NotificationResponse from(Notification n) {
            return new NotificationResponse(n.getId(), n.getMessage(), n.isSeen(), n.getCreatedAt());
        }
    }
}
