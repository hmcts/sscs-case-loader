package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import uk.gov.hmcts.reform.sscs.ccd.domain.Event;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;

class UpdateEventsTest {
    private final UpdateEvents updateEvents = new UpdateEvents();

    @ParameterizedTest
    @MethodSource("generateEventUpdateScenarios")
    void givenAnEventChange_shouldUpdateEventsInExistingCcdCase(SscsCaseData gapsCaseData,
                                                                SscsCaseData existingCaseData,
                                                                boolean expectedUpdate) {
        boolean update = updateEvents.update(gapsCaseData, existingCaseData);

        if (gapsCaseData != null && gapsCaseData.getEvents() != null
            && existingCaseData.getEvents() != null) {
            assertThat(gapsCaseData.getEvents().toArray()).isEqualTo(existingCaseData.getEvents().toArray());
        }
        assertThat(update).isEqualTo(expectedUpdate);
    }

    private static Stream<Arguments> generateEventUpdateScenarios() {
        SscsCaseData gapsCaseDataWithOneEvent = SscsCaseData.builder()
            .events(Collections.singletonList(Event.builder().build()))
            .build();

        SscsCaseData existingCaseDataWithTwoEvents = SscsCaseData.builder()
            .events(Arrays.asList(Event.builder().build(), Event.builder().build()))
            .build();

        SscsCaseData existingCaseDataWithOneEvents = SscsCaseData.builder()
            .events(Collections.singletonList(Event.builder().build()))
            .build();

        SscsCaseData sscsCaseDataWithNullEvent = SscsCaseData.builder()
            .events(null)
            .build();

        return Stream.of(
            Arguments.of(sscsCaseDataWithNullEvent, existingCaseDataWithTwoEvents, false),
            Arguments.of(gapsCaseDataWithOneEvent, sscsCaseDataWithNullEvent, true),
            Arguments.of(gapsCaseDataWithOneEvent, existingCaseDataWithTwoEvents, true),
            Arguments.of(gapsCaseDataWithOneEvent, existingCaseDataWithOneEvents, false),
            Arguments.of(null, existingCaseDataWithOneEvents, false)
        );
    }

}
