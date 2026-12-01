package com.insider.referral.profile;

import java.util.Locale;
import java.util.regex.Pattern;

import com.insider.referral.common.ApiException;

/**
 * The name InstaPay shows before a transfer: first name in full, the other names as their first letter and stars,
 * e.g. {@code AHMED R**** J****}. The payer compares it with what InstaPay shows, so they know the money goes to the
 * right person.
 */
public final class InstapayName {
    private static final Pattern FORMAT = Pattern.compile("[A-Z]{2,30}( [A-Z]\\*{1,20}){1,4}");

    private InstapayName() {}

    /** Upper-cased, single-spaced; null for blank. Throws INVALID_INSTAPAY_NAME if it isn't in InstaPay's format. */
    public static String normalize(String raw) {
        if (raw == null) return null;
        String s = raw.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        if (s.isEmpty()) return null;
        if (!FORMAT.matcher(s).matches()) {
            throw ApiException.badRequest("INVALID_INSTAPAY_NAME", "Write the name as InstaPay shows it, e.g. AHMED R**** J****");
        }
        return s;
    }
}
