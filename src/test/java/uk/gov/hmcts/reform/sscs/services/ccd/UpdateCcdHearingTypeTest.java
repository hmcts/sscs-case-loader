package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.reform.sscs.ccd.domain.HearingType.*;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import uk.gov.hmcts.reform.sscs.ccd.domain.Appeal;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;

class UpdateCcdHearingTypeTest {
    @ParameterizedTest
    @MethodSource("generateHearingTypeUpdateScenarios")
    void givenGapsHearingTypeUpdate_shouldUpdateExistingCcdCase(SscsCaseData gapsCaseData,
                                                                SscsCaseData existingCcdCase,
                                                                boolean expectedUpdateData,
                                                                String expectedExistingHearingType) {

        UpdateCcdHearingType updateCcdHearingType = new UpdateCcdHearingType();
        boolean updateData = updateCcdHearingType.updateHearingType(gapsCaseData, existingCcdCase);

        assertThat(updateData).isEqualTo(expectedUpdateData);
        assertThat(existingCcdCase.getAppeal().getHearingType()).isEqualTo(expectedExistingHearingType);
    }

    private static Stream<Arguments> generateHearingTypeUpdateScenarios() {
        SscsCaseData gapsCaseDataOralHearingType = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingType(ORAL.getValue())
                .build())
            .build();

        SscsCaseData gapsCaseDataDomiciliaryHearingType = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingType(DOMICILIARY.getValue())
                .build())
            .build();

        SscsCaseData gapsCaseDataWithNullHearingType = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .build())
            .build();

        SscsCaseData gapsCaseDataWithMoreEmptyHearingType = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingType("")
                .build())
            .build();

        SscsCaseData gapsCaseDataWithCorHearingType = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingType(PAPER.getValue())
                .build())
            .build();

        SscsCaseData existingCcdCase = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingType(PAPER.getValue())
                .build())
            .build();

        SscsCaseData existingCcdCaseWithNullHearingType = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .build())
            .build();

        SscsCaseData existingCcdCaseWithEmptyHearingType = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingType("")
                .build())
            .build();

        SscsCaseData existingCcdCaseCorHearingType = SscsCaseData.builder()
            .appeal(Appeal.builder()
                .hearingType(COR.getValue())
                .build())
            .build();

        return Stream.of(
            Arguments.of(gapsCaseDataWithNullHearingType, existingCcdCase, false, "paper"),
            Arguments.of(gapsCaseDataWithMoreEmptyHearingType, existingCcdCase, false, "paper"),
            // SSCS-7604 - Do not update hearing type to Domiciliary
            Arguments.of(gapsCaseDataDomiciliaryHearingType, existingCcdCase, false, "paper"),
            Arguments.of(gapsCaseDataOralHearingType, existingCcdCase, true, "oral"),
            Arguments.of(gapsCaseDataOralHearingType, existingCcdCaseWithNullHearingType, true, "oral"),
            Arguments.of(gapsCaseDataOralHearingType, existingCcdCaseWithEmptyHearingType, true, "oral"),
            Arguments.of(gapsCaseDataWithCorHearingType, existingCcdCaseCorHearingType, false, "cor")
        );
    }

}
