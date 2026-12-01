package com.insider.referral.it;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.insider.referral.mail.Mailer;

/** Keeps sent account emails in memory (tests and the dev server read the links from here). */
@TestConfiguration(proxyBeanMethods = false)
public class TestMailbox {
    public record Mail(String to, String subject, String text) {}

    public static final List<Mail> SENT = new CopyOnWriteArrayList<>();
    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");

    @Bean
    @Primary
    Mailer capturingMailer() {
        return (to, subject, text, html) -> SENT.add(new Mail(to, subject, text));
    }

    /** The newest email to that address with that subject. */
    public static Optional<Mail> last(String to, String subject) {
        for (int i = SENT.size() - 1; i >= 0; i--) {
            Mail m = SENT.get(i);
            if (m.to().equalsIgnoreCase(to) && m.subject().equals(subject)) return Optional.of(m);
        }
        return Optional.empty();
    }

    /** The token from the link in that email. */
    public static String token(String to, String subject) {
        Mail m = last(to, subject).orElseThrow(() -> new AssertionError("no \"" + subject + "\" email to " + to));
        Matcher x = TOKEN.matcher(m.text());
        if (!x.find()) throw new AssertionError("no link in " + m.text());
        return x.group(1);
    }
}
