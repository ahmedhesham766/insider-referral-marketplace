package com.insider.referral.security;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.insider.referral.user.Normalizers;
import com.insider.referral.user.Role;
import com.insider.referral.user.User;
import com.insider.referral.user.UserRepository;

/** Admins can't self-register (spec 2). The first admin comes from ADMIN_EMAIL / ADMIN_PASSWORD. */
@Component
public class AdminSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final String email;
    private final String password;

    public AdminSeeder(UserRepository users, PasswordEncoder encoder, Clock clock,
                       @Value("${app.admin.email:}") String email,
                       @Value("${app.admin.password:}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.clock = clock;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank() || users.existsByEmailIgnoreCase(email)) return;
        User admin = new User();
        admin.setRole(Role.ADMIN);
        admin.setApprovalStatus(com.insider.referral.user.User.Approval.APPROVED);
        admin.setEmail(Normalizers.email(email));
        admin.setPasswordHash(encoder.encode(password));
        admin.setCreatedAt(Instant.now(clock));
        users.save(admin);
        log.info("Seeded admin account {}", email);
    }
}
