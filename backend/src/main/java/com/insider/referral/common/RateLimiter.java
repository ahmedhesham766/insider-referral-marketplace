package com.insider.referral.common;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Fixed-window rate limiting for OTP, login and request creation (spec 13).
 * {@code app.rate-limit.store}: {@code db} (default, shared by every backend instance) or {@code memory}.
 */
public interface RateLimiter {
    /** @throws ApiException 429 RATE_LIMITED when {@code key} was used more than {@code max} times in the window. */
    void check(String key, int max, Duration window);

    static ApiException limited() {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Too many attempts, try again later");
    }

    /** Single-instance limiter (tests, local dev). */
    class InMemory implements RateLimiter {
        private record Window(long startMillis, int count) {}

        private final Map<String, Window> windows = new ConcurrentHashMap<>();
        private final Clock clock;

        public InMemory(Clock clock) { this.clock = clock; }

        @Override
        public void check(String key, int max, Duration window) {
            long now = clock.millis();
            Window w = windows.compute(key, (k, old) ->
                    old == null || now - old.startMillis() >= window.toMillis()
                            ? new Window(now, 1)
                            : new Window(old.startMillis(), old.count() + 1));
            if (w.count() > max) throw limited();
        }
    }

    /**
     * PostgreSQL-backed limiter: one atomic upsert per check, committed in its own transaction so an attempt
     * still counts when the caller's transaction rolls back (e.g. a failed login).
     */
    class Jdbc implements RateLimiter {
        private final JdbcTemplate jdbc;
        private final TransactionTemplate tx;
        private final Clock clock;

        public Jdbc(JdbcTemplate jdbc, PlatformTransactionManager txm, Clock clock) {
            this.jdbc = jdbc;
            this.tx = new TransactionTemplate(txm);
            this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            this.clock = clock;
        }

        @Override
        public void check(String key, int max, Duration window) {
            Instant now = Instant.now(clock);
            Timestamp nowTs = Timestamp.from(now);
            Timestamp expired = Timestamp.from(now.minus(window));
            Integer count = tx.execute(s -> jdbc.queryForObject("""
                    insert into rate_limits(key, window_start, count) values (?, ?, 1)
                    on conflict (key) do update set
                      count = case when rate_limits.window_start <= ? then 1 else rate_limits.count + 1 end,
                      window_start = case when rate_limits.window_start <= ? then excluded.window_start
                                          else rate_limits.window_start end
                    returning count
                    """, Integer.class, key, nowTs, expired, expired));
            if (count != null && count > max) throw limited();
        }

        @Scheduled(cron = "0 30 3 * * *", zone = "Africa/Cairo")
        public void purge() {
            jdbc.update("delete from rate_limits where window_start < ?", Timestamp.from(Instant.now(clock).minus(Duration.ofDays(2))));
        }
    }

    @Configuration
    class Config {
        @Bean
        RateLimiter rateLimiter(@Value("${app.rate-limit.store:db}") String store, JdbcTemplate jdbc,
                                PlatformTransactionManager txm, Clock clock) {
            return "memory".equals(store) ? new InMemory(clock) : new Jdbc(jdbc, txm, clock);
        }
    }
}
