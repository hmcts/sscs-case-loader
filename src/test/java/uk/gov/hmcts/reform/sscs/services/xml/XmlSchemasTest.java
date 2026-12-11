package uk.gov.hmcts.reform.sscs.services.xml;

import org.junit.jupiter.api.Test;

class XmlSchemasTest {

    @Test
    void canLoadDeltaSchema() {
        XmlSchemas.class
            .getClassLoader()
            .getResourceAsStream(XmlSchemas.DELTA.getPath().replaceFirst("/", "")).toString();
    }

    @Test
    void canLoadReferenceSchema() {
        XmlSchemas.class
            .getClassLoader()
            .getResourceAsStream(XmlSchemas.REF.getPath().replaceFirst("/", "")).toString();
    }
}
