package uk.gov.hmcts.reform.sscs.functional.postdeploy;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseDetails;
import uk.gov.hmcts.reform.sscs.functional.postdeploy.data.ProcessCaseFileTestData;

@TestPropertySource(locations = "classpath:config/application_e2e.yaml")
@SpringBootTest
@Slf4j
class ProcessCaseFileTest {

    private ProcessCaseFileTestData processCaseFileTestData;

    @Autowired
    ProcessCaseFileTest(ProcessCaseFileTestData processCaseFileTestData) {
        this.processCaseFileTestData = processCaseFileTestData;
    }

    @SuppressWarnings("unchecked")
    @Disabled
    @Test
    void processCaseFileAndVerifyCcd() throws IOException, ClassNotFoundException {
        SscsCaseDetails updatedCcdCase = processCaseFileTestData.getTestCase();
        assertThat(updatedCcdCase).isNotNull();

        SscsCaseData updatedCcdCaseData = updatedCcdCase.getData();

        log.info("CCD CASE DATA is {}", updatedCcdCaseData.toString());

        assertThat(updatedCcdCaseData.getAppeal().getAppellant().getName().getFirstName()).isEqualTo("XYZ");
        assertThat(updatedCcdCaseData.getEvents()).hasSize(3);
        assertThat(updatedCcdCase.getState()).isEqualTo("hearing");
    }
}
