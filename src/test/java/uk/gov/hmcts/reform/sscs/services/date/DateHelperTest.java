package uk.gov.hmcts.reform.sscs.services.date;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class DateHelperTest {

    private static final String INSTANT = "2017-05-23T15:15:25.15+01:00";

    @Test
    void givenDateTimeZoneAsString_shouldReturnALocalDateOrLocalTimeString() {
        assertThat(LocalDate.parse(DateHelper.getValidDateOrTime(INSTANT, true))).isNotNull();
    }

    @Test
    void givenInstantAsString_shouldReturnALocalTimeString() {
        assertThat(LocalTime.parse(DateHelper.getValidDateOrTime(INSTANT, false))).isNotNull();
    }

}
