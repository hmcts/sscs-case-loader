package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import uk.gov.hmcts.reform.sscs.ccd.domain.Appeal;
import uk.gov.hmcts.reform.sscs.ccd.domain.HearingOptions;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;

class UpdateCcdHearingOptionsTest {
    @ParameterizedTest
    @MethodSource("generateHearingOptionUpdateScenarios")
    void givenGapsWantsToAttendChange_shouldUpdateExistingCcdHearingOptions(SscsCaseData gapsCaseData,
                                                                            SscsCaseData existingCcdCaseData,
                                                                            boolean expectedUpdateData,
                                                                            String expectedWantsToAttend) {
        UpdateCcdHearingOptions updateCcdHearingOptions = new UpdateCcdHearingOptions();

        boolean updateData = updateCcdHearingOptions.updateHearingOptions(gapsCaseData, existingCcdCaseData);

        assertThat(updateData).isEqualTo(expectedUpdateData);
        assertThat(existingCcdCaseData.getAppeal().getHearingOptions().getWantsToAttend())
            .isEqualTo(expectedWantsToAttend);
    }


    private static Stream<Arguments> generateHearingOptionUpdateScenarios() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingOptions(HearingOptions.builder()
                    .wantsToAttend("yes")
                    .build())
                .build())
            .build();

        SscsCaseData existingCcdCaseData = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingOptions(HearingOptions.builder()
                    .wantsToAttend("no")
                    .build())
                .build())
            .build();

        SscsCaseData sscsCaseDataWithNullHearingOptions = SscsCaseData.builder()
            .appeal(Appeal.builder().build())
            .build();

        SscsCaseData sscsCaseDataWithAnotherNullHearingOptions = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingOptions(null)
                .build())
            .build();

        SscsCaseData sscsCaseDataWithEmptyHearingOptions = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingOptions(HearingOptions.builder().build())
                .build())
            .build();

        SscsCaseData sscsCaseDataWithNullWantsToAttend = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingOptions(HearingOptions.builder()
                    .wantsToAttend(null)
                    .build())
                .build())
            .build();

        SscsCaseData sscsCaseDataWithEmptyWantsToAttend = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingOptions(HearingOptions.builder()
                    .wantsToAttend("")
                    .build())
                .build())
            .build();

        SscsCaseData existingCcdCaseDataWithNullHearingOptions = SscsCaseData.builder()
            .appeal(Appeal.builder().build())
            .build();

        SscsCaseData existingCcdCaseDataWithAnotherNullHearingOptions = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingOptions(null)
                .build())
            .build();

        SscsCaseData existingCcdCaseDataWithEmptyHearingOptions = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingOptions(HearingOptions.builder().build())
                .build())
            .build();

        SscsCaseData existingCcdCaseDataWithEmptyWantsToAttend = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingOptions(HearingOptions.builder()
                    .wantsToAttend("")
                    .build())
                .build())
            .build();

        SscsCaseData existingCcdCaseDataWithNullWantsToAttend = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingOptions(HearingOptions.builder()
                    .wantsToAttend(null)
                    .build())
                .build())
            .build();

        return Stream.of(
            Arguments.of(sscsCaseDataWithNullHearingOptions, existingCcdCaseData, false, "no"),
            Arguments.of(sscsCaseDataWithAnotherNullHearingOptions, existingCcdCaseData, false, "no"),
            Arguments.of(sscsCaseDataWithNullWantsToAttend, existingCcdCaseData, false, "no"),
            Arguments.of(sscsCaseDataWithEmptyWantsToAttend, existingCcdCaseData, false, "no"),
            Arguments.of(sscsCaseDataWithEmptyHearingOptions, existingCcdCaseData, false, "no"),
            Arguments.of(gapsCaseData, existingCcdCaseData, true, "yes"),
            Arguments.of(gapsCaseData, existingCcdCaseDataWithNullHearingOptions, true, "yes"),
            Arguments.of(gapsCaseData, existingCcdCaseDataWithAnotherNullHearingOptions, true, "yes"),
            Arguments.of(gapsCaseData, existingCcdCaseDataWithEmptyHearingOptions, true, "yes"),
            Arguments.of(gapsCaseData, existingCcdCaseDataWithEmptyWantsToAttend, true, "yes"),
            Arguments.of(gapsCaseData, existingCcdCaseDataWithNullWantsToAttend, true, "yes")
        );
    }
}
