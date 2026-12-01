package com.insider.referral.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.insider.referral.common.ApiException;

class InstapayNameTest {

    @Test
    void cleansUpCaseAndSpaces() {
        assertThat(InstapayName.normalize("AHMED R**** J****")).isEqualTo("AHMED R**** J****");
        assertThat(InstapayName.normalize("  ahmed   r****  j**** ")).isEqualTo("AHMED R**** J****");
        assertThat(InstapayName.normalize("Mona K***")).isEqualTo("MONA K***");
        assertThat(InstapayName.normalize("   ")).isNull();
        assertThat(InstapayName.normalize(null)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "AHMED",                  // the other names are missing
            "AHMED REDA KAMAL",       // not masked
            "AHMED RE*** J****",      // only the first letter is shown
            "A R****",                // first name too short
            "AHMED R J",              // no stars
            "01012345678",
            "أحمد R****",
            "AHMED R**** J**** K**** L**** M****" })
    void rejectsOtherFormats(String raw) {
        assertThatThrownBy(() -> InstapayName.normalize(raw))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo("INVALID_INSTAPAY_NAME"));
    }
}
