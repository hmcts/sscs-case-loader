package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import uk.gov.hmcts.reform.sscs.ccd.domain.DwpTimeExtension;
import uk.gov.hmcts.reform.sscs.ccd.domain.DwpTimeExtensionDetails;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;

class UpdateDwpTimeExtensionTest {
    private final UpdateDwpTimeExtension updateDwpTimeExtension = new UpdateDwpTimeExtension();

    @ParameterizedTest
    @MethodSource("generateDwpTimeExtensionUpdateScenarios")
    void givenDwpTimeExtensionChanged_shouldUpdateData(SscsCaseData gapsCaseData,
                                                       SscsCaseData existingCaseData,
                                                       boolean expectedUpdateDwp) {
        boolean updateDwp = updateDwpTimeExtension.updateDwpTimeExtension(gapsCaseData, existingCaseData);

        assertThat(updateDwp).isEqualTo(expectedUpdateDwp);
        if (expectedUpdateDwp) {
            assertThat(existingCaseData.getDwpTimeExtension()).isEqualTo(gapsCaseData.getDwpTimeExtension());
        }
    }


    private static Stream<Arguments> generateDwpTimeExtensionUpdateScenarios() {
        SscsCaseData gapsCaseDataWithDwpTimeExtension = SscsCaseData.builder()
            .dwpTimeExtension(Collections.singletonList(DwpTimeExtension.builder()
                .value(DwpTimeExtensionDetails.builder()
                    .granted("yes")
                    .build())
                .build()))
            .build();

        SscsCaseData gapsCaseDataWithNoDwpTimeExtension = SscsCaseData.builder()
            .dwpTimeExtension(null)
            .build();

        SscsCaseData gapsCaseDataWithEmptyDwpTimeExtension = SscsCaseData.builder()
            .dwpTimeExtension(Collections.emptyList())
            .build();

        SscsCaseData existingCaseDetails = SscsCaseData.builder().build();

        return Stream.of(
            Arguments.of(gapsCaseDataWithNoDwpTimeExtension, existingCaseDetails, false),
            Arguments.of(gapsCaseDataWithEmptyDwpTimeExtension, existingCaseDetails, false),
            Arguments.of(gapsCaseDataWithDwpTimeExtension, existingCaseDetails, true)
        );
    }

}
