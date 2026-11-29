package com.insider.referral.chat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Spec 6.5: hide phone numbers, emails and off-platform contact links in chat so the deal stays
 * on the platform (and anonymous referrers can't be identified through it).
 * Deliberately aggressive: a long digit run like "2023-2024" is masked too; that's the cheaper mistake.
 */
public final class ContactMasker {
    public static final String MASK = "[hidden]";

    private static final String DIGIT = "[0-9٠-٩۰-۹]";

    private static final Pattern EMAIL = Pattern.compile(
            "[\\p{L}0-9._%+-]+\\s*(@|\\(at\\)|\\[at\\])\\s*[\\p{L}0-9-]+(\\s*(\\.|\\(dot\\)|\\[dot\\])\\s*[\\p{L}0-9-]+)+",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern LINK = Pattern.compile(
            "(https?://)?(www\\.)?(wa\\.me|api\\.whatsapp\\.com|chat\\.whatsapp\\.com|t\\.me|telegram\\.me|"
                    + "linkedin\\.com/in|[a-z]{2}\\.linkedin\\.com/in|facebook\\.com|fb\\.com|m\\.me|instagram\\.com)"
                    + "(/[^\\s]*)?",
            Pattern.CASE_INSENSITIVE);

    /** A run that starts and ends with a digit, may contain separators; masked if it holds 8+ digits. */
    private static final Pattern NUMBER_RUN = Pattern.compile("\\+?" + DIGIT + "(?:[\\s\\-.()/]{0,3}" + DIGIT + ")+");

    private ContactMasker() {}

    public static String mask(String text) {
        if (text == null || text.isEmpty()) return text;
        String s = EMAIL.matcher(text).replaceAll(MASK);
        s = LINK.matcher(s).replaceAll(MASK);
        Matcher m = NUMBER_RUN.matcher(s);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            long digits = m.group().codePoints().filter(cp -> Character.isDigit(cp)).count();
            m.appendReplacement(out, digits >= 8 ? Matcher.quoteReplacement(MASK) : Matcher.quoteReplacement(m.group()));
        }
        m.appendTail(out);
        return out.toString();
    }
}
