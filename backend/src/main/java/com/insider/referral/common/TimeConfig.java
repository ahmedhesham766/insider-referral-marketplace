package com.insider.referral.common;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {
    public static final ZoneId CAIRO = ZoneId.of("Africa/Cairo");

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
