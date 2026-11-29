package com.insider.referral.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Runs a scheduled job on one backend instance at a time, using a PostgreSQL session advisory lock.
 * Other instances skip the run instead of waiting, so reminders and resets never go out twice.
 */
@Component
public class JobLock {
    private static final Logger log = LoggerFactory.getLogger(JobLock.class);

    private final JdbcTemplate jdbc;

    public JobLock(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void runExclusive(String jobName, Runnable job) {
        long key = jobName.hashCode();
        jdbc.execute((ConnectionCallback<Void>) con -> {
            boolean locked;
            try (var st = con.prepareStatement("select pg_try_advisory_lock(?)")) {
                st.setLong(1, key);
                try (var rs = st.executeQuery()) {
                    locked = rs.next() && rs.getBoolean(1);
                }
            }
            if (!locked) {
                log.debug("Job {} is running on another instance, skipping", jobName);
                return null;
            }
            try {
                job.run();
            } finally {
                try (var st = con.prepareStatement("select pg_advisory_unlock(?)")) {
                    st.setLong(1, key);
                    st.execute();
                }
            }
            return null;
        });
    }
}
