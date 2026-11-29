package com.insider.referral.notification;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Mobile push. Production implementation wraps the Firebase Admin SDK (FCM covers
 * Android and iOS/APNs); the default logs so local dev needs no Firebase project.
 * The data map carries a deep link, e.g. {"link": "/requests/42/chat"}.
 */
public interface PushSender {
    void send(String deviceToken, String title, Map<String, String> data);

    @Configuration
    class DefaultConfig {
        private static final Logger log = LoggerFactory.getLogger(PushSender.class);

        @Bean
        @ConditionalOnMissingBean(PushSender.class)
        PushSender loggingPushSender() {
            return (token, title, data) -> log.debug("[DEV PUSH] {} -> {} {}", token, title, data);
        }
    }
}
