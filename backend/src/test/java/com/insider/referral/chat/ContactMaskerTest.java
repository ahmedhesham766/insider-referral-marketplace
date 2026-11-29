package com.insider.referral.chat;

import static com.insider.referral.chat.ContactMasker.MASK;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class ContactMaskerTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "call me 01012345678",
            "call me 010 1234 5678",
            "call me +20 101-234-5678",
            "call me (010) 123.45678",
            "كلمني على ٠١٠١٢٣٤٥٦٧٨",
            "call me ۰۱۰۱۲۳۴۵۶۷۸",
            "mail me at omar.adel+jobs@gmail.com",
            "mail me at omar (at) gmail (dot) com",
            "whatsapp https://wa.me/201012345678",
            "telegram t.me/omar_adel",
            "my profile linkedin.com/in/mona-hassan",
            "find me on https://www.instagram.com/someone",
    })
    void hidesContactDetails(String text) {
        String masked = ContactMasker.mask(text);
        assertThat(masked).contains(MASK);
        assertThat(masked).doesNotContainPattern("[0-9٠-٩۰-۹]{4}");
        assertThat(masked).doesNotContain("@gmail").doesNotContain("mona-hassan").doesNotContain("omar_adel");
    }

    @Test
    void leavesNormalConversationAlone() {
        String text = "Apply on the site first, then tell me. Job ID 4521, salary ~ 25000 EGP, 5+ years. تمام؟";
        assertThat(ContactMasker.mask(text)).isEqualTo(text);
    }

    @Test
    void keepsTheRestOfTheMessage() {
        assertThat(ContactMasker.mask("Done! my number is 01012345678 thanks"))
                .isEqualTo("Done! my number is " + MASK + " thanks");
    }

    @Test
    void nullAndEmptyAreSafe() {
        assertThat(ContactMasker.mask(null)).isNull();
        assertThat(ContactMasker.mask("")).isEmpty();
    }
}
