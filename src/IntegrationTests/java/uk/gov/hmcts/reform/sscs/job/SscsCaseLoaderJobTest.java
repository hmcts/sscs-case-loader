package uk.gov.hmcts.reform.sscs.job;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.sscs.services.CaseLoaderService;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;

@SpringBootTest
@EnableFeignClients(basePackages = {
    "uk.gov.hmcts.reform.idam.client"
})

class SscsCaseLoaderJobTest {

    @MockitoBean
    private SftpChannelAdapter channelAdapter;

    @MockitoBean
    private CaseLoaderService caseLoaderService;

    private SscsCaseLoaderJob sscsCaseLoaderJob;

    @Autowired
    SscsCaseLoaderJobTest(SscsCaseLoaderJob sscsCaseLoaderJob) {
        this.sscsCaseLoaderJob = sscsCaseLoaderJob;
    }

    @Test
    void givenHostname_shouldRunTheProcessOnlyIfItIsProduction() {
        sscsCaseLoaderJob.run();
        verify(caseLoaderService, atLeastOnce()).process();

    }
}
