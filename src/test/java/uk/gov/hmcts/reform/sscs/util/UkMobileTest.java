package uk.gov.hmcts.reform.sscs.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UkMobileTest {

    @Test
    void shouldAcceptValidUkMobileNumber() {

        assertThat(UkMobile.validate("07123456789")).isTrue();
        assertThat(UkMobile.validate("07123 456789")).isTrue();
        assertThat(UkMobile.validate("07123 456 789")).isTrue();
        assertThat(UkMobile.validate("+447123456789")).isTrue();
        assertThat(UkMobile.validate("+44 7123 456 789")).isTrue();
        assertThat(UkMobile.validate("")).isTrue();
    }

    @Test
    void shouldNotAcceptIncompleteNumbers() {

        assertThat(UkMobile.validate("7123456789")).isFalse();
        assertThat(UkMobile.validate("447123456789")).isFalse();
        assertThat(UkMobile.validate("4407123456789")).isFalse();
    }

    @Test
    void shouldNotAcceptNonSpaces() {

        assertThat(UkMobile.validate("07-123-456789")).isFalse();
        assertThat(UkMobile.validate("07.123.456789")).isFalse();
        assertThat(UkMobile.validate("(0)7 123 456789")).isFalse();
    }

    @Test
    void shouldAcceptLandLineNumbers() {

        assertThat(UkMobile.validate("01234567890")).isTrue();
        assertThat(UkMobile.validate("08001234567")).isTrue();
    }
}
