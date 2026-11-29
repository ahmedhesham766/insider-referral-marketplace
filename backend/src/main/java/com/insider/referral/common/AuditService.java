package com.insider.referral.common;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Records every admin action (spec 7, 11). */
@Service
public class AuditService {
    private final AuditLogRepository repo;
    private final ObjectMapper mapper;
    private final Clock clock;

    public AuditService(AuditLogRepository repo, ObjectMapper mapper, Clock clock) {
        this.repo = repo;
        this.mapper = mapper;
        this.clock = clock;
    }

    public void log(Long actorId, String action, String entity, Long entityId, Map<String, ?> data) {
        AuditLog log = new AuditLog();
        log.setActorId(actorId);
        log.setAction(action);
        log.setEntity(entity);
        log.setEntityId(entityId);
        try {
            log.setDataJson(data == null ? null : mapper.writeValueAsString(data));
        } catch (JsonProcessingException e) {
            log.setDataJson(String.valueOf(data));
        }
        log.setCreatedAt(Instant.now(clock));
        repo.save(log);
    }
}
