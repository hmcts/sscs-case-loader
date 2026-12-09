package uk.gov.hmcts.reform.sscs.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpSshService;

@ExtendWith(MockitoExtension.class)
class CaseLoaderTimerTaskTest {

    @Mock
    private SftpSshService sftpSshService;
    private CaseLoaderTimerTask caseLoaderTimerTask;

    @BeforeEach
    void setUp() {
        caseLoaderTimerTask = new CaseLoaderTimerTask(sftpSshService);
    }

    @Test
    void shouldRun() {
        caseLoaderTimerTask.run();
        Mockito.verify(sftpSshService).closeChannelAdapter();
    }

}
