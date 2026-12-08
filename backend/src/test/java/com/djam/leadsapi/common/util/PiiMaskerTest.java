package com.djam.leadsapi.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PiiMaskerTest {

    @Test
    void masksAfricanE164PhoneNumbersPreservingDialPrefixStartAndLastFourDigits() {
        assertThat(PiiMasker.maskPhoneE164("+2290166421890")).isEqualTo("+229******1890");
        assertThat(PiiMasker.maskPhoneE164("+2250708112233")).isEqualTo("+225******2233");
        assertThat(PiiMasker.maskPhoneE164("+233244987654")).isEqualTo("+233******7654");
    }

    @Test
    void redactsNullEmptyOrShortStringsCompletely() {
        assertThat(PiiMasker.maskPhoneE164(null)).isEqualTo("***");
        assertThat(PiiMasker.maskPhoneE164("")).isEqualTo("***");
        assertThat(PiiMasker.maskPhoneE164("+229123")).isEqualTo("***");
    }
}
