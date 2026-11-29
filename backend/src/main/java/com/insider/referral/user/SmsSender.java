package com.insider.referral.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Pluggable SMS gateway. The default dev implementation just logs the code. */
public interface SmsSender {
    void send(String phone, String text);

    @Configuration
    class DefaultConfig {
        private static final Logger log = LoggerFactory.getLogger(SmsSender.class);

        @Bean
        @ConditionalOnMissingBean(SmsSender.class)
        SmsSender loggingSmsSender() {
            return (phone, text) -> log.warn("[DEV SMS] to {}: {}", phone, text);
        }
    }
}
