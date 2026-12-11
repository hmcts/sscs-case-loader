package uk.gov.hmcts.reform.sscs.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.io.InputStream;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;
import uk.gov.hmcts.reform.sscs.services.mapper.TransformAppealCaseToCaseData;

@ExtendWith(MockitoExtension.class)
class TransformationServiceTest {

    @Mock
    private TransformAppealCaseToCaseData transformAppealCaseToCaseData;
    private SscsCaseData caseDataWithScReference;
    private SscsCaseData caseDataWithCcdId;
    private TransformationService transformationService;
    private InputStream is;
    private List<SscsCaseData> caseDataList;

    @BeforeEach
    void setUp() {
        transformationService = new TransformationService(transformAppealCaseToCaseData,
            "2017-01-01");

        caseDataWithScReference = SscsCaseData.builder().build();
        caseDataWithScReference.setCaseReference("SC012/34/56789");
        caseDataWithScReference.setCcdCaseId(null);

        caseDataWithCcdId = SscsCaseData.builder().build();
        caseDataWithCcdId.setCaseReference(null);
        caseDataWithCcdId.setCcdCaseId("1234567890");

        lenient().when(transformAppealCaseToCaseData.transform(any()))
            .thenReturn(caseDataWithScReference)
            .thenReturn(caseDataWithCcdId);
    }

    @Test
    void shouldReturnListOfCasesGivenDeltaAsInputStream() {
        is = getClass().getClassLoader().getResourceAsStream("process_case_test_delta.xml");
        caseDataList = transformationService.transform(is);
        assertThat(caseDataList).hasSize(2);
        assertThat(caseDataList.get(0)).isEqualTo(caseDataWithScReference);
        assertThat(caseDataList.get(1)).isEqualTo(caseDataWithCcdId);
    }

    @Test
    void givenDeltaWithNoCases_shouldReturnZeroCases() {
        is = getClass().getClassLoader().getResourceAsStream("delta_with_no_cases.xml");
        caseDataList = transformationService.transform(is);
        assertThat(caseDataList).isEmpty();
    }

    @Test
    void givenAGapsCaseWithACreationDateBeforeThanTheIgnoreDate_shouldNotBeProcessed() {
        is = getClass().getClassLoader().getResourceAsStream("process_ignore_case_test_delta.xml");
        caseDataList = transformationService.transform(is);

        assertThat(caseDataList).isEmpty();
        verifyNoMoreInteractions(transformAppealCaseToCaseData);
    }

    @Test
    void givenAGapsCaseWithACaseWithRoboticNino_shouldNotBeProcessed() {
        is = getClass().getClassLoader().getResourceAsStream("process_case_with_robotic_nino_test_delta.xml");
        caseDataList = transformationService.transform(is);

        assertThat(caseDataList).isEmpty();
        verifyNoMoreInteractions(transformAppealCaseToCaseData);
    }
}
