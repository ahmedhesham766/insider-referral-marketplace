package com.insider.referral.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.insider.referral.common.ApiException;

class NormalizersTest {

    @Test
    void linkedinVariantsCollapseToOneKey() {
        String expected = "linkedin.com/in/john-doe";
        assertThat(Normalizers.linkedin("https://www.linkedin.com/in/John-Doe/")).isEqualTo(expected);
        assertThat(Normalizers.linkedin("http://linkedin.com/in/john-doe?trk=abc")).isEqualTo(expected);
        assertThat(Normalizers.linkedin("eg.linkedin.com/in/john-doe#x")).isEqualTo(expected);
        assertThat(Normalizers.linkedin("  LINKEDIN.COM/in/john-doe  ")).isEqualTo(expected);
    }

    @Test
    void linkedinRejectsOtherUrls() {
        assertThatThrownBy(() -> Normalizers.linkedin("https://example.com/in/john")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Normalizers.linkedin("https://linkedin.com/feed")).isInstanceOf(ApiException.class);
    }

}
