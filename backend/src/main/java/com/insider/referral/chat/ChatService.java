package com.insider.referral.chat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.insider.referral.common.ApiException;
import com.insider.referral.common.RateLimiter;
import com.insider.referral.file.FileService;
import com.insider.referral.file.StoredFile;
import com.insider.referral.notification.NotificationService;
import com.insider.referral.notification.NotificationType;
import com.insider.referral.request.ActorType;
import com.insider.referral.request.ReferralRequest;
import com.insider.referral.request.ReferralRequestService;
import com.insider.referral.request.ReferralRequestService.Actor;
import com.insider.referral.request.RequestStatus;

/**
 * Spec 6.5: 1:1 chat per request. Opens once the referrer opens the request to review it (so they can ask
 * questions or say "apply on the company site first" before deciding), writable while the request is live,
 * readable forever after. Messages are masked before storage; the other side gets them over
 * WebSocket at /user/queue/chat. Sender identity is expressed as a role, never a user id.
 */
@Service
public class ChatService {
    /** Statuses in which both parties can still write. */
    static final Set<RequestStatus> WRITABLE =
            EnumSet.of(RequestStatus.UNDER_REVIEW, RequestStatus.ACCEPTED, RequestStatus.REFERRED,
                    RequestStatus.INTERVIEW_SCHEDULED, RequestStatus.PAID);

    public record ChatMessageDto(Long id, Long requestId, ActorType senderRole, boolean mine, String body,
                                 Long attachmentFileId, Instant createdAt) {}

    public record SendMessage(String body, Long attachmentFileId) {}

    record ChatMessageSent(Long recipientId, ChatMessageDto forRecipient) {}

    private final ChatMessageRepository messages;
    private final ReferralRequestService requests;
    private final FileService files;
    private final NotificationService notifications;
    private final ApplicationEventPublisher events;
    private final SimpMessagingTemplate ws;
    private final RateLimiter rateLimiter;
    private final Clock clock;

    public ChatService(ChatMessageRepository messages, ReferralRequestService requests, FileService files,
                       NotificationService notifications, ApplicationEventPublisher events, SimpMessagingTemplate ws,
                       RateLimiter rateLimiter, Clock clock) {
        this.messages = messages;
        this.requests = requests;
        this.files = files;
        this.notifications = notifications;
        this.events = events;
        this.ws = ws;
        this.rateLimiter = rateLimiter;
        this.clock = clock;
    }

    @Transactional
    public ChatMessageDto send(Actor actor, Long requestId, SendMessage body) {
        if (actor.type() == ActorType.SYSTEM) throw ApiException.forbidden("Not allowed");
        boolean admin = actor.type() == ActorType.ADMIN;
        ReferralRequest r = requests.getVisible(requestId, actor);
        // Admins can always write (spec 7: "contact both parties via an admin message"), even after the request ended.
        if (!admin && !WRITABLE.contains(r.getStatus())) {
            throw ApiException.conflict("CHAT_CLOSED", "Chat is open from the referrer's review until the request ends");
        }
        String text = body.body() == null ? null : body.body().strip();
        if ((text == null || text.isEmpty()) && body.attachmentFileId() == null) {
            throw ApiException.badRequest("EMPTY_MESSAGE", "Write something or attach a file");
        }
        if (text != null && text.length() > 4000) throw ApiException.badRequest("MESSAGE_TOO_LONG", "Message too long");
        rateLimiter.check("chat:" + actor.userId(), 30, Duration.ofMinutes(1));
        if (body.attachmentFileId() != null) {
            StoredFile f = files.requireOwnedAny(body.attachmentFileId(), actor.userId());
            if (f.getPurpose() != StoredFile.Purpose.CHAT_ATTACHMENT && f.getPurpose() != StoredFile.Purpose.PROOF) {
                throw ApiException.badRequest("UNSUPPORTED_FILE", "Attach an image or PDF uploaded for chat");
            }
        }

        ChatMessage m = new ChatMessage();
        m.setRequestId(requestId);
        m.setSenderId(actor.userId());
        // Admin text is not masked: the platform may legitimately share its own contact details.
        m.setBody(text == null || text.isEmpty() ? null : admin ? text : ContactMasker.mask(text));
        m.setAttachmentFileId(body.attachmentFileId());
        m.setCreatedAt(Instant.now(clock));
        messages.save(m);

        List<Long> recipients = switch (actor.type()) {
            case CANDIDATE -> List.of(r.getReferrerId());
            case REFERRER -> List.of(r.getCandidateId());
            default -> List.of(r.getCandidateId(), r.getReferrerId());
        };
        for (Long recipient : recipients) {
            notifications.notify(recipient, NotificationType.NEW_CHAT_MESSAGE,
                    Map.of("requestId", requestId, "fromPlatform", admin, "link", "/requests/" + requestId + "/chat"));
            events.publishEvent(new ChatMessageSent(recipient, toDto(m, r, recipient)));
        }
        return toDto(m, r, actor.userId());
    }

    /** Readable by both parties once the referrer opened the request (forever after), and by admins (disputes). */
    public List<ChatMessageDto> list(Actor actor, Long requestId, Long afterId) {
        ReferralRequest r = requests.getVisible(requestId, actor);
        if (actor.type() != ActorType.ADMIN && r.getStatus() == RequestStatus.REQUESTED) {
            throw ApiException.conflict("CHAT_NOT_OPEN", "Chat opens when the referrer opens the request");
        }
        List<ChatMessage> list = afterId == null
                ? messages.findByRequestIdOrderByCreatedAtAscIdAsc(requestId)
                : messages.findAfter(requestId, afterId);
        return list.stream().map(m -> toDto(m, r, actor.userId())).toList();
    }

    private static ChatMessageDto toDto(ChatMessage m, ReferralRequest r, Long viewerId) {
        ActorType role = m.getSenderId().equals(r.getCandidateId()) ? ActorType.CANDIDATE
                : m.getSenderId().equals(r.getReferrerId()) ? ActorType.REFERRER : ActorType.ADMIN;
        return new ChatMessageDto(m.getId(), m.getRequestId(), role, m.getSenderId().equals(viewerId), m.getBody(),
                m.getAttachmentFileId(), m.getCreatedAt());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void deliver(ChatMessageSent e) {
        ws.convertAndSendToUser(String.valueOf(e.recipientId()), "/queue/chat", e.forRecipient());
    }
}
