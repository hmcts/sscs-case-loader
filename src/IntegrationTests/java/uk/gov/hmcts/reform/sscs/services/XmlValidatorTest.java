package uk.gov.hmcts.reform.sscs.services;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.InputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.sscs.exceptions.GapsValidationException;
import uk.gov.hmcts.reform.sscs.services.gaps2.files.Gaps2File;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpSshService;
import uk.gov.hmcts.reform.sscs.services.xml.XmlValidator;

@SpringBootTest
class XmlValidatorTest {

    @MockitoBean
    private SftpSshService sftpSshService;

    @MockitoBean
    private SftpChannelAdapter channelAdapter;

    private XmlValidator validator;
    private Gaps2File deltaFile;
    private Gaps2File refFile;
    private Gaps2File invalidDelta;

    @Autowired
    XmlValidatorTest(XmlValidator validator) {
        this.validator = validator;
    }

    @BeforeEach
    void setUp() {
        deltaFile = new Gaps2File("SSCS_Extract_Delta_2017-05-24-16-14-19.xml", 10L);
        refFile = new Gaps2File("SSCS_Extract_Reference_2017-05-24-16-14-19.xml", 10L);
        invalidDelta = new Gaps2File("SSCS_ExtractInvalid_Delta_2017-06-30-09-25-56.xml", 10L);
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
