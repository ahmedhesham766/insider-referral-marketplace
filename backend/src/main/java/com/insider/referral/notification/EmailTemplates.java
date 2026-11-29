package com.insider.referral.notification;

import java.util.Map;

import org.springframework.web.util.HtmlUtils;

/** Bilingual HTML email (RTL for Arabic) with a button to the relevant page, plus a plain-text alternative. */
final class EmailTemplates {
    private EmailTemplates() {}

    static String subject(NotificationType type, String locale) {
        return NotificationTexts.title(type, locale);
    }

    static String text(NotificationType type, Map<String, Object> payload, String locale, String url) {
        return NotificationTexts.title(type, locale) + "\n\n" + NotificationTexts.body(type, payload, locale)
                + (url == null ? "" : "\n\n" + url);
    }

    static String html(NotificationType type, Map<String, Object> payload, String locale, String url) {
        boolean ar = !"en".equals(locale);
        String dir = ar ? "rtl" : "ltr";
        String font = ar ? "Cairo, Tahoma, Arial, sans-serif" : "Inter, Arial, sans-serif";
        String title = HtmlUtils.htmlEscape(NotificationTexts.title(type, locale));
        String body = HtmlUtils.htmlEscape(NotificationTexts.body(type, payload, locale));
        String brand = ar ? "ريفيرال من جوه" : "Insider Referral";
        String cta = ar ? "افتح" : "Open";
        String footer = ar ? "مش بتشتري ريفيرال… بتشتري رأي حد من جوه." : "Get reviewed by an insider. Get referred if you're a match.";
        String button = url == null ? "" : """
                <p style="margin:24px 0 0"><a href="%s" style="background:#0f6b5c;color:#fff;text-decoration:none;
                padding:10px 22px;border-radius:8px;font-weight:600;display:inline-block">%s</a></p>"""
                .formatted(HtmlUtils.htmlEscape(url), cta);
        return """
                <!doctype html>
                <html lang="%s" dir="%s"><body style="margin:0;background:#f6f7f9;font-family:%s;color:#16181d">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0"><tr><td align="center" style="padding:24px 12px">
                <table role="presentation" width="560" cellpadding="0" cellspacing="0" style="max-width:560px;background:#fff;
                border:1px solid #e3e6eb;border-radius:12px"><tr><td dir="%s" style="padding:28px;text-align:%s">
                <div style="font-weight:700;color:#0f6b5c;margin-bottom:16px">%s</div>
                <h1 style="font-size:20px;margin:0 0 10px">%s</h1>
                <p style="font-size:15px;line-height:1.6;margin:0">%s</p>%s
                </td></tr></table>
                <p style="color:#5d6472;font-size:12px;margin-top:16px">%s</p>
                </td></tr></table></body></html>"""
                .formatted(ar ? "ar" : "en", dir, font, dir, ar ? "right" : "left", brand, title, body, button, footer);
    }
}
