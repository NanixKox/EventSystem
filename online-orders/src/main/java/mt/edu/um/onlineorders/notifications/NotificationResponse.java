package mt.edu.um.onlineorders.notifications;

import java.time.Instant;

public record NotificationResponse(Long id, String type, String aggregateId, String message, Instant createdAt) {

    public static NotificationResponse from(NotificationEntity e) {
        return new NotificationResponse(e.getId(), e.getType(), e.getAggregateId(), e.getMessage(), e.getCreatedAt());
    }
}
