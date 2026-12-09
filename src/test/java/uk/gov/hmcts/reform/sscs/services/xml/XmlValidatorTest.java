package uk.gov.hmcts.reform.sscs.services.xml;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.io.InputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.sscs.exceptions.GapsValidationException;
import uk.gov.hmcts.reform.sscs.services.gaps2.files.Gaps2File;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpSshService;

@ExtendWith(MockitoExtension.class)
class XmlValidatorTest {

    @Mock
    private SftpSshService sftpSshService;

    private XmlValidator validator;

    private Gaps2File deltaFile;
    private Gaps2File refFile;
    private Gaps2File invalidDelta;

    @BeforeEach
    void setUp() {
        deltaFile = new Gaps2File("SSCS_Extract_Delta_2017-05-24-16-14-19.xml", 10L);
        refFile = new Gaps2File("SSCS_Extract_Reference_2017-05-24-16-14-19.xml", 10L);
        invalidDelta = new Gaps2File("SSCS_ExtractInvalid_Delta_2017-06-30-09-25-56.xml", 10L);

        validator = new XmlValidator(sftpSshService);
    }

    @AfterEach
    void tearDown() {
        verifyNoMoreInteractions(sftpSshService);
    }

    @Test
    void shouldValidateContentGivenValidDeltaInputStream() {
        when(sftpSshService.readExtractFile(deltaFile)).thenReturn(getStream(deltaFile));

        validator.validateXml(deltaFile);

        verify(sftpSshService).readExtractFile(deltaFile);
    }

    @Test
    void shouldPassValidatorGivenValidRefXmlInputStream() {
        when(sftpSshService.readExtractFile(refFile)).thenReturn(getStream(refFile));

        validator.validateXml(refFile);

        verify(sftpSshService).readExtractFile(refFile);
    }

    @Test
    void shouldFailValidatorGivenInvalidRefXmlFile() {
        when(sftpSshService.readExtractFile(invalidDelta)).thenReturn(getStream(invalidDelta));

        assertThatThrownBy(() -> validator.validateXml(invalidDelta))
            .isInstanceOf(GapsValidationException.class);

        verify(sftpSshService).readExtractFile(invalidDelta);
        verify(sftpSshService).move(invalidDelta, false);
    }

    private InputStream getStream(Gaps2File file) {
        return getClass().getClassLoader().getResourceAsStream(file.getName());
    }

}
