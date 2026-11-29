package com.insider.referral.user;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * SMS gateway for phone OTP (spec 3.1). Pick one with {@code app.sms.provider}:
 * <ul>
 *   <li>{@code log} (default, development): prints the message to the log.</li>
 *   <li>{@code twilio}: Twilio Messages API ({@code app.sms.twilio.account-sid / auth-token / from}).</li>
 *   <li>{@code http}: POSTs {@code {"to","text","sender"}} as JSON with a bearer token to {@code app.sms.http.url} —
 *       the shape most Egyptian SMS gateways accept, or a thin adapter in front of one.</li>
 * </ul>
 */
public interface SmsSender {
    void send(String phone, String text);

    @Configuration
    class Config {
        private static final Logger log = LoggerFactory.getLogger(SmsSender.class);

        @Bean
        SmsSender smsSender(@Value("${app.sms.provider:log}") String provider,
                            @Value("${app.sms.twilio.account-sid:}") String sid,
                            @Value("${app.sms.twilio.auth-token:}") String token,
                            @Value("${app.sms.twilio.from:}") String from,
                            @Value("${app.sms.http.url:}") String httpUrl,
                            @Value("${app.sms.http.token:}") String httpToken,
                            @Value("${app.sms.sender-name:InsiderRef}") String senderName,
                            ObjectMapper mapper) {
            HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            return switch (provider) {
                case "twilio" -> {
                    require(!sid.isBlank() && !token.isBlank() && !from.isBlank(), "app.sms.twilio.* must be set");
                    String auth = Base64.getEncoder().encodeToString((sid + ":" + token).getBytes(StandardCharsets.UTF_8));
                    URI uri = URI.create("https://api.twilio.com/2010-04-01/Accounts/" + sid + "/Messages.json");
                    yield (phone, text) -> {
                        String form = "To=" + enc(phone) + "&From=" + enc(from) + "&Body=" + enc(text);
                        send(http, HttpRequest.newBuilder(uri).header("Authorization", "Basic " + auth)
                                .header("Content-Type", "application/x-www-form-urlencoded")
                                .POST(HttpRequest.BodyPublishers.ofString(form)).build());
                    };
                }
                case "http" -> {
                    require(!httpUrl.isBlank(), "app.sms.http.url must be set");
                    URI uri = URI.create(httpUrl);
                    yield (phone, text) -> {
                        try {
                            String json = mapper.writeValueAsString(Map.of("to", phone, "text", text, "sender", senderName));
                            var b = HttpRequest.newBuilder(uri).header("Content-Type", "application/json")
                                    .POST(HttpRequest.BodyPublishers.ofString(json));
                            if (!httpToken.isBlank()) b.header("Authorization", "Bearer " + httpToken);
                            send(http, b.build());
                        } catch (java.io.IOException e) {
                            throw new IllegalStateException(e);
                        }
                    };
                }
                case "log" -> {
                    log.warn("SMS provider is 'log': OTP codes are only printed to the log (development only)");
                    yield (phone, text) -> log.warn("[DEV SMS] to {}: {}", phone, text);
                }
                default -> throw new IllegalStateException("Unknown app.sms.provider: " + provider);
            };
        }

        private static void send(HttpClient http, HttpRequest req) {
            try {
                HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() >= 300) {
                    log.error("SMS gateway answered {}: {}", res.statusCode(), res.body());
                    throw new IllegalStateException("SMS could not be sent");
                }
            } catch (java.io.IOException e) {
                throw new IllegalStateException("SMS gateway unreachable", e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }

        private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

        private static void require(boolean ok, String message) {
            if (!ok) throw new IllegalStateException(message);
        }
    }
}
