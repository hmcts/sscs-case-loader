package uk.gov.hmcts.reform.sscs.services.xml;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

class XmlErrorHandlerTest {

    private final XmlErrorHandler xmlErrorHandler = new XmlErrorHandler();

    @Test
    void givenWarning_shouldNotThrowAException() {
        assertThatCode(() -> xmlErrorHandler.warning(new SAXParseException(null, null)))
            .doesNotThrowAnyException();
    }

    @Test
    void givenFatalError_shouldThrowException() {
        assertThatThrownBy(() -> xmlErrorHandler.fatalError(new SAXParseException("message", null)))
            .isInstanceOf(SAXException.class);
    }

    @Test
    void givenFatalErrorAboutXmlSpace_shouldNotThrowException() {
        assertThatCode(() -> xmlErrorHandler.fatalError(new SAXParseException("xml:space", null)))
            .doesNotThrowAnyException();
    }
}
