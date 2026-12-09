package uk.gov.hmcts.reform.sscs.services.sftp;

import static com.google.common.collect.Lists.newArrayList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

import com.jcraft.jsch.SftpException;
import java.io.InputStream;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.sscs.services.gaps2.files.Gaps2File;

@ExtendWith(MockitoExtension.class)
class SftpSshServiceTest {

    @Mock
    private SftpChannelAdapter channelAdapter;

    @Mock
    private Gaps2File file;

    @Mock
    private Gaps2File processed;

    @Mock
    private Gaps2File failed;

    @Mock
    private InputStream is;

    private SftpSshService service;

    @BeforeEach
    void setUp() {
        lenient().when(channelAdapter.listProcessed()).thenReturn(newArrayList(processed));
        lenient().when(channelAdapter.listIncoming()).thenReturn(newArrayList(processed, file, file));
        lenient().when(file.getName()).thenReturn("xxx");
        lenient().when(channelAdapter.getInputStream("xxx")).thenReturn(is);

        service = new SftpSshService(channelAdapter);
    }

    @Test
    void shouldReturnListOfFilesGivenFilesOnSftpServer() throws Exception {
        List<Gaps2File> gaps2Files = service.getFiles();

        assertThat(gaps2Files.get(0)).isEqualTo(file);
        assertThat(gaps2Files.get(1)).isEqualTo(file);
    }

    @Test
    void shouldReturnStreamGivenGaps2File() throws Exception {
        assertThat(service.readExtractFile(file)).isEqualTo(is);
    }

    @Test
    void shouldMoveFileToProcessedDirectoryGivenSuccessfullyLoaded() throws SftpException {
        service.move(file, true);
        verify(channelAdapter).move(true, "xxx");
    }

    @Test
    void shouldMoveFileToFailedDirectoryGivenLoadFailed() throws SftpException {
        service.move(file, false);
        verify(channelAdapter).move(false, "xxx");
    }

    @Test
    void shouldGetInputStreamGivenFileName() throws Exception {

        InputStream result = service.readExtractFile(file);
        assertThat(result).isEqualTo(is);
    }

    @Test
    void shouldCloseChannelAdapter() {
        channelAdapter.close();
    }
}
