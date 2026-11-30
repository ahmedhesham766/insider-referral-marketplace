package com.insider.referral.notification;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Arabic / English text for push notifications and emails (the web app renders in-app text itself).
 * Placeholders like {amount} are filled from the notification payload.
 */
public final class NotificationTexts {
    private NotificationTexts() {}

    private record Text(String titleEn, String titleAr, String bodyEn, String bodyAr) {}

    private static final Map<NotificationType, Text> TEXTS = Map.ofEntries(
            Map.entry(NotificationType.NEW_OPPORTUNITY_MATCH, new Text("A new opportunity for you", "فرصة جديدة ليك",
                    "{title} at {company}", "{title} في {company}")),
            Map.entry(NotificationType.NEW_OPPORTUNITY_IN_COMPANY, new Text("New opportunity at your company", "فرصة جديدة في شركتك",
                    "{title} at {company}. Want to offer a referral? Set your price.", "{title} في {company}. عايز تعمل ريفيرال؟ حط سعرك.")),
            Map.entry(NotificationType.NEW_REQUEST, new Text("New referral request", "طلب ريفيرال جديد",
                    "Someone asked you to review their CV for {opportunityTitle}.", "حد طلب منك تراجع الـ CV بتاعه لوظيفة {opportunityTitle}.")),
            Map.entry(NotificationType.REQUEST_STATUS_CHANGED, new Text("Request update", "تحديث في الطلب",
                    "Request #{requestId} is now: {toLabel}", "طلب رقم {requestId} بقى: {toLabel}")),
            Map.entry(NotificationType.REQUEST_EXPIRING_SOON, new Text("A request is about to expire", "طلب هينتهي قريب",
                    "Request #{requestId} expires in 24 hours. Please respond.", "طلب رقم {requestId} هينتهي خلال 24 ساعة. رد عليه من فضلك.")),
            Map.entry(NotificationType.NEW_CHAT_MESSAGE, new Text("New message", "رسالة جديدة",
                    "New messages ({count}) on request #{requestId}.", "{count} رسالة جديدة على طلب رقم {requestId}.")),
            Map.entry(NotificationType.PAYMENT_DUE, new Text("Payment due", "مطلوب الدفع",
                    "Congrats on the interview! {amount} EGP is due for request #{requestId}.", "مبروك على الانترفيو! مطلوب {amount} ج.م للطلب رقم {requestId}.")),
            Map.entry(NotificationType.PAYMENT_REMINDER, new Text("Payment reminder", "تذكير بالدفع",
                    "{amount} EGP is still due for request #{requestId}.", "لسه مطلوب {amount} ج.م للطلب رقم {requestId}.")),
            Map.entry(NotificationType.PAYMENT_MARKED_PAID, new Text("Payment sent", "المرشح دفع",
                    "The candidate says they sent {amount} EGP for request #{requestId}. Please check and confirm.",
                    "المرشح بيقول إنه حوّل {amount} ج.م للطلب رقم {requestId}. اتأكد وأكّد.")),
            Map.entry(NotificationType.PAYMENT_CONFIRMED, new Text("Payment confirmed", "الدفع اتأكد",
                    "Payment for request #{requestId} is confirmed. Thank you!", "الدفع للطلب رقم {requestId} اتأكد. شكراً!")),
            Map.entry(NotificationType.PAYOUT_SENT, new Text("Your payout was sent", "نصيبك اتحوّل",
                    "{amount} EGP was sent to you (reference {reference}).", "اتحوّلك {amount} ج.م (رقم العملية {reference}).")),
            Map.entry(NotificationType.COMMISSION_DUE, new Text("Commission due", "عمولة مستحقة",
                    "Platform commission of {amount} EGP is due.", "عمولة المنصة {amount} ج.م مستحقة.")),
            Map.entry(NotificationType.COMMISSION_OVERDUE, new Text("Commission overdue", "العمولة متأخرة",
                    "Your commission of {amount} EGP is overdue. You can't accept new requests until it's paid.",
                    "عمولتك {amount} ج.م متأخرة. مش هتقدر تقبل طلبات جديدة لحد ما تدفعها.")),
            Map.entry(NotificationType.COMMISSION_CONFIRMED, new Text("Commission confirmed", "العمولة اتأكدت",
                    "We received your commission of {amount} EGP. Thank you!", "استلمنا عمولتك {amount} ج.م. شكراً!")),
            Map.entry(NotificationType.NEW_PROOF, new Text("New proof", "إثبات جديد",
                    "A new proof was added to request #{requestId}.", "اتضاف إثبات جديد على طلب رقم {requestId}.")),
            Map.entry(NotificationType.VERIFICATION_APPROVED, new Text("You're verified", "حسابك اتوثّق",
                    "Your profile is verified. You can now post opportunities and accept requests.", "البروفايل بتاعك اتوثّق. تقدر تنشر فرص وتقبل طلبات دلوقتي.")),
            Map.entry(NotificationType.VERIFICATION_REJECTED, new Text("Verification rejected", "التوثيق اترفض",
                    "Your verification was rejected: {reason}", "التوثيق اترفض: {reason}")),
            Map.entry(NotificationType.REPORT_OUTCOME, new Text("Report resolved", "البلاغ اتحل",
                    "A report on request #{requestId} was resolved.", "بلاغ على طلب رقم {requestId} اتحل.")),
            Map.entry(NotificationType.ACCOUNT_BLOCKED, new Text("Account blocked", "الحساب اتوقف",
                    "Your account was blocked. Reason: {reason}", "حسابك اتوقف. السبب: {reason}")));

    private static final Map<String, String[]> STATUS = Map.ofEntries(
            Map.entry("REQUESTED", new String[] {"Requested", "اتطلب"}),
            Map.entry("UNDER_REVIEW", new String[] {"Under review", "تحت المراجعة"}),
            Map.entry("ACCEPTED", new String[] {"Accepted", "اتقبل"}),
            Map.entry("REFERRED", new String[] {"Referred to HR", "اتبعت للـ HR"}),
            Map.entry("INTERVIEW_SCHEDULED", new String[] {"Interview", "انترفيو"}),
            Map.entry("PAID", new String[] {"Paid", "اتدفع"}),
            Map.entry("COMPLETED", new String[] {"Completed", "خلص"}),
            Map.entry("REJECTED", new String[] {"Not a match", "مش مناسب"}),
            Map.entry("EXPIRED", new String[] {"Expired", "انتهى"}),
            Map.entry("CLOSED_BY_REFERRER", new String[] {"Closed by referrer", "اتقفل من الموظف"}),
            Map.entry("OPPORTUNITY_DELETED", new String[] {"Opportunity removed", "الفرصة اتشالت"}),
            Map.entry("NOT_SELECTED", new String[] {"Not selected", "متاخدش"}),
            Map.entry("CANCELLED", new String[] {"Cancelled", "اتلغى"}));

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)}");

    public static String title(NotificationType type, String locale) {
        Text t = TEXTS.get(type);
        if (t == null) return ar(locale) ? "تحديث" : "Update";
        return ar(locale) ? t.titleAr() : t.titleEn();
    }

    public static String body(NotificationType type, Map<String, Object> payload, String locale) {
        Text t = TEXTS.get(type);
        if (t == null) return "";
        String template = ar(locale) ? t.bodyAr() : t.bodyEn();
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String key = m.group(1);
            Object v;
            if (key.equals("toLabel")) {
                String[] label = STATUS.get(String.valueOf(payload.get("to")));
                v = label == null ? payload.get("to") : label[ar(locale) ? 1 : 0];
            } else {
                v = payload.get(key);
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(v == null ? "" : String.valueOf(v)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static boolean ar(String locale) { return !"en".equals(locale); }
}
