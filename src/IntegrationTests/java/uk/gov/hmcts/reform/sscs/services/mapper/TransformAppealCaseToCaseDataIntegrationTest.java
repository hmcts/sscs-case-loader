package uk.gov.hmcts.reform.sscs.services.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.sscs.services.mapper.TransformAppealCaseToCaseDataTest.getAppealCase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;
import uk.gov.hmcts.reform.sscs.model.VenueDetails;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.AppealCase;
import uk.gov.hmcts.reform.sscs.services.refdata.ReferenceDataService;

@SpringBootTest
class TransformAppealCaseToCaseDataIntegrationTest {

    @MockitoBean
    private ReferenceDataService referenceDataService;

    private TransformAppealCaseToCaseData transformAppealCaseToCaseData;
    private AppealCase appealCase;

    @Autowired
    TransformAppealCaseToCaseDataIntegrationTest(TransformAppealCaseToCaseData transformAppealCaseToCaseData) {
        this.transformAppealCaseToCaseData = transformAppealCaseToCaseData;
    }

    @BeforeEach
    void setUp() throws Exception {
        when(referenceDataService.getBenefitType(anyString())).thenReturn("pip");
        when(referenceDataService.getVenueDetails(anyString())).thenReturn(VenueDetails.builder().build());
        appealCase = getAppealCase("AppealCaseWithAdjournedEventCreatedByOutcomeId.json");
    }

    @ParameterizedTest
    @CsvSource(value = {
        "100, 91, 90, No, No, No",
        "110, 91, 90, Yes, No, No",
        "100, 115, 90, No, Yes, No",
        "100, 90, 126, No, No, Yes",
        "200, 90, 126, No, No, Yes",
        "0, 90, 126, No, No, Yes",
        "120, 90, 126, Yes, No, Yes",
        "120, 117, 126, Yes, Yes, Yes",
        "null, 117, 126, No, Yes, Yes",
    }, nullValues = "null")
    void givenHearingAdjournedEvent_shouldSetAdjournedFlagToYes(String outcomeId0,
                                                                String outcomeId1,
                                                                String outcomeId2,
                                                                String expectedHearingAdjourned0,
                                                                String expectedHearingAdjourned1,
                                                                String expectedHearingAdjourned2) {
        setOutcomeIdValue(outcomeId0, outcomeId1, outcomeId2);

        final SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);

        assertThat(caseData.getHearings()).hasSize(3);
        assertThat(caseData.getHearings().get(0).getValue().getAdjourned()).isEqualTo(expectedHearingAdjourned0);
        assertThat(caseData.getHearings().get(1).getValue().getAdjourned()).isEqualTo(expectedHearingAdjourned1);
        assertThat(caseData.getHearings().get(2).getValue().getAdjourned()).isEqualTo(expectedHearingAdjourned2);
        assertThat(caseData.getProcessingVenue()).isEqualTo("Liverpool");
    }

    private void setOutcomeIdValue(String outcomeId0, String outcomeId1, String outcomeId2) {
        setOutcomeIdValueForIndex(outcomeId0, 0);
        setOutcomeIdValueForIndex(outcomeId1, 1);
        setOutcomeIdValueForIndex(outcomeId2, 2);
    }

    private void setOutcomeIdValueForIndex(String outcomeId, int index) {
        appealCase.getHearing().set(index, appealCase.getHearing().get(index).toBuilder().outcomeId(outcomeId).build());
    }

    @ParameterizedTest
    @CsvSource({
        "wrongFormat,125,117",
        "'',125,117",
    })
    void givenHearingAdjournedEventWithWrongOutcomeIdFormat_shouldThrowException(String outcomeId0,
                                                                                 String outcomeId1,
                                                                                 String outcomeId2) {
        setOutcomeIdValue(outcomeId0, outcomeId1, outcomeId2);
        assertThatThrownBy(() -> transformAppealCaseToCaseData.transform(appealCase))
            .isInstanceOf(NumberFormatException.class);
    }

}
