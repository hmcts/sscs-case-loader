package uk.gov.hmcts.reform.sscs.models;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.reform.sscs.TestObjectMappers.jsonMapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.MajorStatus;

class MajorStatusDeserializerTest {
    @Test
    void givenMajorStatusWithTimeZoneDatesAsStrings_shouldSerializeDatesAsZoneDateTimes() throws Exception {
        // Given
        String majorStatusAsString = """
            {
            "BF_Date":"2017-05-23T00:00:00+01:00",
            "Status_Id":18,
            "Date_Closed":"2017-05-23T15:19:00+01:00",
            "Date_Set":"2017-05-23T15:15:25.15+01:00"
            }
            """;

        // When
        ObjectMapper mapper = jsonMapper();
        MajorStatus majorStatus = mapper.readerFor(MajorStatus.class).readValue(majorStatusAsString);
        // Then
        assertThat(majorStatus.getDateSet()).isNotNull();
    }
}
