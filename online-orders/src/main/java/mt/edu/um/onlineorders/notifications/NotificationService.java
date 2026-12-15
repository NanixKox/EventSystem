package mt.edu.um.onlineorders.notifications;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * W wersji event-driven ten serwis odbieral zdarzenia z Kafki (@KafkaListener).
 * W monolicie inne serwisy wywoluja store(...) bezposrednio.
 */
@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public List<NotificationResponse> findAll() {
        return repository.findAll().stream().map(NotificationResponse::from).toList();
    }

    @Transactional
    public void store(String type, String aggregateId, String message) {
        NotificationEntity entity = new NotificationEntity();
        entity.setType(type);
        entity.setAggregateId(aggregateId);
        entity.setMessage(message);
        entity.setCreatedAt(Instant.now());
        repository.save(entity);
    }
}
