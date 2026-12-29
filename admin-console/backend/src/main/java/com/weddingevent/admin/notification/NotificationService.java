package com.weddingevent.admin.notification;

import com.weddingevent.admin.security.CurrentStudio;
import com.weddingevent.common.domain.Notification;
import com.weddingevent.common.exception.ResourceNotFoundException;
import com.weddingevent.common.repository.NotificationRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    public record NotificationDto(String id, String title, String description, Instant createdAt, boolean read) {
        static NotificationDto of(Notification n) {
            return new NotificationDto(n.getId().toString(), n.getTitle(), n.getDescription(), n.getCreatedAt(), n.isRead());
        }
    }

    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> latest(UUID userId) {
        return notifications.findLatestFor(CurrentStudio.require(), userId).stream().map(NotificationDto::of).toList();
    }

    /** Called by other services when something needs the team's attention; everyone in the current studio sees it */
    @Transactional
    public void notify(String title, String description) {
        save(null, title, description);
    }

    /** Only these accounts see it (CR-22), each with its own read mark. Nulls and {@code actorId}, who did it, are skipped */
    @Transactional
    public void notifyUsers(Stream<UUID> recipients, UUID actorId, String title, String description) {
        recipients.filter(id -> id != null && !id.equals(actorId)).distinct().forEach(id -> save(id, title, description));
    }

    private static final int DESCRIPTION_MAX = 500;

    private void save(UUID recipientUserId, String title, String description) {
        Notification n = new Notification();
        n.setRecipientUserId(recipientUserId);
        n.setStudioId(CurrentStudio.require());
        n.setTitle(title);
        // the column holds 500 characters; long user text (a session's work, CR-33) is cut, not refused
        n.setDescription(description.length() <= DESCRIPTION_MAX ? description : description.substring(0, DESCRIPTION_MAX - 1) + "…");
        notifications.save(n);
    }

    @Transactional
    public void markRead(UUID id, UUID userId) {
        notifications.findOneFor(id, CurrentStudio.require(), userId).orElseThrow(() -> new ResourceNotFoundException("thông báo", id)).setRead(true);
    }

    @Transactional
    public void markAllRead(UUID userId) {
        notifications.markAllRead(CurrentStudio.require(), userId);
    }
}
