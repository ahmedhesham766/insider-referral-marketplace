package com.insider.referral.notification;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insider.referral.common.ApiException;

@Service
public class NotificationService {
    /** Published inside the transaction; delivered (WebSocket / email / push) only after commit. */
    public record NotificationCreated(Long notificationId, Long userId, NotificationType type, Map<String, Object> payload) {}

    private final NotificationRepository repo;
    private final ApplicationEventPublisher events;
    private final ObjectMapper mapper;
    private final Clock clock;

    public NotificationService(NotificationRepository repo, ApplicationEventPublisher events, ObjectMapper mapper, Clock clock) {
        this.repo = repo;
        this.events = events;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public void notify(Long userId, NotificationType type, Map<String, Object> payload) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        try {
            n.setPayloadJson(mapper.writeValueAsString(payload));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        n.setCreatedAt(Instant.now(clock));
        repo.save(n);
        events.publishEvent(new NotificationCreated(n.getId(), userId, type, payload));
    }

    @Transactional
    public void notifyAll(Collection<Long> userIds, NotificationType type, Map<String, Object> payload) {
        userIds.forEach(id -> notify(id, type, payload));
    }

    public List<Notification> list(Long userId, int page, int size) {
        return repo.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, Math.min(size, 100)));
    }

    public long unreadCount(Long userId) { return repo.countByUserIdAndReadAtIsNull(userId); }

    @Transactional
    public void markRead(Long userId, Long id) {
        Notification n = repo.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Notification"));
        if (n.getReadAt() == null) n.setReadAt(Instant.now(clock));
    }

    @Transactional
    public void markAllRead(Long userId) { repo.markAllRead(userId, Instant.now(clock)); }
}
