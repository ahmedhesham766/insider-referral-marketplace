package com.insider.referral.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class NotificationTextsTest {

    @Test
    void everyTypeHasArabicAndEnglishText() {
        for (NotificationType t : NotificationType.values()) {
            assertThat(NotificationTexts.title(t, "en")).as(t.name()).isNotBlank().isNotEqualTo("Update");
            assertThat(NotificationTexts.title(t, "ar")).as(t.name()).isNotBlank().isNotEqualTo("تحديث");
            assertThat(NotificationTexts.body(t, Map.of(), "ar")).as(t.name()).isNotBlank();
        }
    }

    @Test
    void fillsPlaceholdersAndLocalizesStatus() {
        Map<String, Object> p = Map.of("requestId", 42, "to", "REFERRED");
        assertThat(NotificationTexts.body(NotificationType.REQUEST_STATUS_CHANGED, p, "en")).isEqualTo("Request #42 is now: Referred to HR");
        assertThat(NotificationTexts.body(NotificationType.REQUEST_STATUS_CHANGED, p, "ar")).isEqualTo("طلب رقم 42 بقى: اتبعت للـ HR");
        assertThat(NotificationTexts.body(NotificationType.PAYMENT_DUE, Map.of("amount", 250, "requestId", 7), "en"))
                .contains("250 EGP").contains("#7");
    }

    @Test
    void emailIsRtlForArabicAndEscapesUserText() {
        String html = EmailTemplates.html(NotificationType.VERIFICATION_REJECTED, Map.of("reason", "<script>x</script>"),
                "ar", "https://app.test/referrer/verification");
        assertThat(html).contains("dir=\"rtl\"").contains("https://app.test/referrer/verification")
                .doesNotContain("<script>").contains("&lt;script&gt;");
        assertThat(EmailTemplates.html(NotificationType.PAYMENT_DUE, Map.of(), "en", null)).contains("dir=\"ltr\"");
    }
}
