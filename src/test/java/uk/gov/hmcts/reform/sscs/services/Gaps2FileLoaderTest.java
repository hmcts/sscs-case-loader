package uk.gov.hmcts.reform.sscs.services;

import static com.google.common.collect.Lists.newArrayList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.sscs.services.gaps2.Gaps2FileLoader;
import uk.gov.hmcts.reform.sscs.services.gaps2.files.Gaps2File;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpSshService;

@ExtendWith(MockitoExtension.class)
class Gaps2FileLoaderTest {

    private final Gaps2File delta1 = new Gaps2File("SSCS_Extract_Delta_2018-01-01-01-01-01.xml", 10L);
    private final Gaps2File delta2 = new Gaps2File("SSCS_Extract_Delta_2018-01-02-01-01-01.xml", 10L);
    private final Gaps2File delta3 = new Gaps2File("SSCS_Extract_Delta_2018-01-03-01-01-01.xml", 10L);

    private final Gaps2File ref1 = new Gaps2File("SSCS_Extract_Reference_2018-01-01-01-01-01.xml", 10L);
    private final Gaps2File ref2 = new Gaps2File("SSCS_Extract_Reference_2018-01-02-01-01-01.xml", 10L);
    private final Gaps2File ref3 = new Gaps2File("SSCS_Extract_Reference_2018-01-03-01-01-01.xml", 10L);

    @Mock
    private SftpSshService sftp;

    private static final String ignoreCasesBeforeDateProperty = "2018-01-02";

    private Gaps2FileLoader loader;

    @BeforeEach
    void setUp() {

        loader = new Gaps2FileLoader(ignoreCasesBeforeDateProperty, sftp);
    }

    @Test
    void shouldLoadTheEarliestFileGivenAListOfFilesFromSftp() {
        List<Gaps2File> fileList1 = newArrayList(delta3, ref3, delta2, delta1, ref2, ref1);
        List<Gaps2File> fileList2 = newArrayList(delta3, ref3, delta2, delta1, ref1);
        List<Gaps2File> fileList3 = newArrayList(delta3, ref3, delta1, ref1);
        List<Gaps2File> fileList4 = newArrayList(delta3, delta1, ref1);
        List<Gaps2File> fileList5 = newArrayList(delta1, ref1);

        when(sftp.getFiles())
            .thenReturn(fileList1)
            .thenReturn(fileList2)
            .thenReturn(fileList3)
            .thenReturn(fileList4)
            .thenReturn(fileList5)
            .thenReturn(newArrayList());

        assertThat(loader.getNextFile()).isEqualTo(ref2);
        assertThat(loader.getNextFile()).isEqualTo(delta2);
        assertThat(loader.getNextFile()).isEqualTo(ref3);
        assertThat(loader.getNextFile()).isEqualTo(delta3);
    }

    @Test
    void shouldMoveToProcessedGivenFileLoadedSuccessfully() {
        loader.processed(ref2);
        loader.processed(delta2);

        verify(sftp).move(ref2, true);
        verify(sftp).move(delta2, true);
    }

    @Test
    void shouldMoveToFailedGivenFileLoadFailed() {
        loader.failed(ref2);
        loader.failed(delta2);

        verify(sftp).move(ref2, false);
        verify(sftp).move(delta2, false);
    }
}
