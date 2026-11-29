package com.insider.referral.notification;

import java.util.Map;

/** Minimal bilingual email copy. Replace with Thymeleaf templates when design is ready. */
final class EmailTemplates {
    private EmailTemplates() {}

    static String subject(NotificationType type, String locale) {
        boolean ar = "ar".equals(locale);
        return switch (type) {
            case NEW_OPPORTUNITY_MATCH -> ar ? "فرصة جديدة مناسبة ليك" : "A new opportunity matches your interests";
            case NEW_OPPORTUNITY_IN_COMPANY -> ar ? "فرصة جديدة في شركتك" : "New opportunity at your company";
            case NEW_REQUEST -> ar ? "طلب ريفيرال جديد" : "New referral request";
            case REQUEST_STATUS_CHANGED -> ar ? "تحديث في حالة الطلب" : "Your request status changed";
            case REQUEST_EXPIRING_SOON -> ar ? "طلب هينتهي قريب" : "A request is about to expire";
            case NEW_CHAT_MESSAGE -> ar ? "رسالة جديدة" : "New message";
            case PAYMENT_DUE, PAYMENT_REMINDER -> ar ? "مطلوب الدفع" : "Payment due";
            case PAYMENT_MARKED_PAID -> ar ? "المرشح بلّغ إنه دفع" : "The candidate marked the payment as sent";
            case PAYMENT_CONFIRMED -> ar ? "الدفع اتأكد" : "Payment confirmed";
            case PAYOUT_SENT -> ar ? "نصيبك اتحوّل" : "Your payout was sent";
            case COMMISSION_DUE -> ar ? "عمولة مستحقة" : "Commission due";
            case COMMISSION_OVERDUE -> ar ? "العمولة متأخرة" : "Commission overdue";
            case COMMISSION_CONFIRMED -> ar ? "العمولة اتأكدت" : "Commission confirmed";
            case NEW_PROOF -> ar ? "إثبات جديد على الطلب" : "New proof on your request";
            case VERIFICATION_APPROVED -> ar ? "تم توثيق حسابك" : "Your profile is verified";
            case VERIFICATION_REJECTED -> ar ? "لم يتم توثيق حسابك" : "Verification rejected";
            case REPORT_OUTCOME -> ar ? "نتيجة البلاغ" : "Report outcome";
            case ACCOUNT_BLOCKED -> ar ? "تم إيقاف حسابك" : "Your account was blocked";
        };
    }

    static String body(NotificationType type, Map<String, Object> payload, String locale) {
        StringBuilder sb = new StringBuilder(subject(type, locale)).append("\n\n");
        payload.forEach((k, v) -> { if (!"link".equals(k)) sb.append(k).append(": ").append(v).append('\n'); });
        Object link = payload.get("link");
        if (link != null) sb.append('\n').append(link);
        return sb.toString();
    }
}
