package com.insider.referral.notification;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.insider.referral.user.UserRepository;

/** Fans a persisted notification out to WebSocket, email and FCM push after the transaction commits. */
@Component
public class NotificationDispatcher {
    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);

    private final SimpMessagingTemplate ws;
    private final ObjectProvider<JavaMailSender> mail;
    private final PushSender push;
    private final DeviceTokenRepository devices;
    private final UserRepository users;
    private final boolean mailEnabled;
    private final String mailFrom;

    public NotificationDispatcher(SimpMessagingTemplate ws, ObjectProvider<JavaMailSender> mail, PushSender push,
                                  DeviceTokenRepository devices, UserRepository users,
                                  @Value("${app.mail.enabled:false}") boolean mailEnabled,
                                  @Value("${app.mail.from:no-reply@insider-referral.local}") String mailFrom) {
        this.ws = ws;
        this.mail = mail;
        this.push = push;
        this.devices = devices;
        this.users = users;
        this.mailEnabled = mailEnabled;
        this.mailFrom = mailFrom;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void dispatch(NotificationService.NotificationCreated e) {
        Map<String, Object> msg = new HashMap<>(e.payload());
        msg.put("id", e.notificationId());
        msg.put("type", e.type().name());
        try {
            ws.convertAndSendToUser(String.valueOf(e.userId()), "/queue/notifications", msg);
        } catch (RuntimeException ex) {
            log.warn("WebSocket delivery failed for user {}", e.userId(), ex);
        }

        Map<String, String> data = new HashMap<>();
        data.put("type", e.type().name());
        Object link = e.payload().get("link");
        if (link != null) data.put("link", link.toString());
        devices.findByUserId(e.userId()).forEach(d -> {
            try {
                push.send(d.getToken(), e.type().name(), data);
            } catch (RuntimeException ex) {
                log.warn("Push failed for device {}", d.getId(), ex);
            }
        });

        if (mailEnabled && e.type() != NotificationType.NEW_CHAT_MESSAGE) {
            JavaMailSender sender = mail.getIfAvailable();
            if (sender == null) return;
            users.findById(e.userId()).ifPresent(u -> {
                try {
                    SimpleMailMessage m = new SimpleMailMessage();
                    m.setFrom(mailFrom);
                    m.setTo(u.getEmail());
                    m.setSubject(EmailTemplates.subject(e.type(), u.getLocale()));
                    m.setText(EmailTemplates.body(e.type(), e.payload(), u.getLocale()));
                    sender.send(m);
                } catch (RuntimeException ex) {
                    log.warn("Email failed for user {}", e.userId(), ex);
                }
            });
        }
    }
}
