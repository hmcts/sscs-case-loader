package uk.gov.hmcts.reform.sscs.functional.postdeploy;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseDetails;
import uk.gov.hmcts.reform.sscs.functional.postdeploy.data.PostcodeCaseFileTestData;


@TestPropertySource(locations = "classpath:config/application_e2e.yaml")
@SpringBootTest
class PostcodeCaseFileTest {
    /**
     * This is an example test case. Please follow the steps to add any new test scenario
     */

    //Add this bean to provide data for the test scenario. See more details in PostcodeCaseFileTestData class
    private PostcodeCaseFileTestData postcodeCaseFileTestData;

    @Autowired
    PostcodeCaseFileTest(PostcodeCaseFileTestData postcodeCaseFileTestData) {
        this.postcodeCaseFileTestData = postcodeCaseFileTestData;
    }

    //Get the SscsCaseDetails from the data provider and verify expected results
    @Test
    void processCaseFileAndVerifyCcd() throws IOException, ClassNotFoundException {
        SscsCaseDetails updatedCcdCase = postcodeCaseFileTestData.getTestCase();
        assertThat(updatedCcdCase).isNotNull();
    }
}
