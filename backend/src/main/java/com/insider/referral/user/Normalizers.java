package com.insider.referral.user;

import java.util.Locale;

import com.insider.referral.common.ApiException;

/** Canonical forms so uniqueness + blacklist checks can't be dodged with formatting tricks. */
public final class Normalizers {
    private Normalizers() {}

    /** "https://www.LinkedIn.com/in/John-Doe/?x=1" -> "linkedin.com/in/john-doe" */
    public static String linkedin(String url) {
        if (url == null || url.isBlank()) return null;
        String s = url.trim().toLowerCase(Locale.ROOT);
        s = s.replaceFirst("^https?://", "").replaceFirst("^(www\\.|[a-z]{2}\\.)", "");
        int q = s.indexOf('?');
        if (q >= 0) s = s.substring(0, q);
        int h = s.indexOf('#');
        if (h >= 0) s = s.substring(0, h);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        if (!s.matches("linkedin\\.com/(in|company)/[^/\\s]+")) {
            throw ApiException.badRequest("INVALID_LINKEDIN_URL", "LinkedIn URL must look like linkedin.com/in/<name>");
        }
        return s;
    }

    /** Egyptian mobile numbers to E.164: "010 1234 5678" -> "+201012345678". */
    public static String phone(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String s = raw.replaceAll("[\\s\\-()]", "");
        if (s.startsWith("00")) s = "+" + s.substring(2);
        if (s.matches("01\\d{9}")) s = "+2" + s;
        if (s.matches("20\\d{10}")) s = "+" + s;
        if (!s.matches("\\+\\d{8,15}")) {
            throw ApiException.badRequest("INVALID_PHONE", "Invalid phone number");
        }
        return s;
    }

    public static String email(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
