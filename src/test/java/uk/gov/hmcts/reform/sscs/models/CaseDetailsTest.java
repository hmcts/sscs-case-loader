package uk.gov.hmcts.reform.sscs.models;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import org.apache.commons.io.FileUtils;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import uk.gov.hmcts.reform.ccd.client.model.CaseDetails;
import uk.gov.hmcts.reform.sscs.ccd.domain.Event;
import uk.gov.hmcts.reform.sscs.ccd.domain.EventDetails;

class CaseDetailsTest {
    @Test
    void givenCaseDetailsObject_shouldGetEventsList() {
        CaseDetails caseDetails = givenCaseDetails();

        //When
        @SuppressWarnings("unchecked")
        List<Event> events = (List<Event>) caseDetails.getData().get("events");

        //Should
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getValue().getType()).isEqualTo("AppealReceived");
    }

    private CaseDetails givenCaseDetails() {
        Map<String, Object> data = new HashMap<>();
        data.put("events", buildEvents());
        return CaseDetails.builder().data(data).build();
    }

    private List<Event> buildEvents() {
        EventDetails value = EventDetails.builder()
            .date(LocalDate.now().toString())
            .description("test")
            .type("AppealReceived")
            .build();
        return Collections.singletonList(Event.builder()
            .value(value)
            .build());
    }

    @Test
    void givenCaseDetailsJson_shouldSerialiseEvents() throws Exception {
        String caseDetailsJson = FileUtils
            .readFileToString(new File("src/test/resources/CaseDetailsWithOneEventAndNoEvidence.json"),
                StandardCharsets.UTF_8.name());
        ObjectMapper mapper = Jackson2ObjectMapperBuilder.json().build();
        CaseDetails caseDetails = mapper.readerFor(CaseDetails.class).readValue(caseDetailsJson);
        List eventObjects = (ArrayList) caseDetails.getData().get("events");
        for (Object event : eventObjects) {
            LinkedHashMap value = (LinkedHashMap) ((LinkedHashMap) event).get("value");
            event = EventDetails.builder()
                .date((String) value.get("date"))
                .type((String) value.get("type"))
                .description((String) value.get("description"))
                .build();
            assertThat(event).isNotNull();
        }
    }

    @Test
    void givenCaseDetailsJson_shouldSerialiseEvidence() throws Exception {
        String caseDetailsJson = FileUtils
            .readFileToString(new File("src/test/resources/CaseDetailsWithOneEventAndNoEvidence.json"),
                StandardCharsets.UTF_8.name());
        ObjectMapper mapper = Jackson2ObjectMapperBuilder.json().build();
        CaseDetails caseDetails = mapper.readerFor(CaseDetails.class).readValue(caseDetailsJson);
        LinkedHashMap evidence = (LinkedHashMap) caseDetails.getData().get("evidence");
        assertThat(evidence).isNotNull();
    }

}
