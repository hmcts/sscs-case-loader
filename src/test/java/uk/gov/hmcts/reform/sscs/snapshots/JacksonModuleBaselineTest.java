package uk.gov.hmcts.reform.sscs.snapshots;

import static org.springframework.test.util.ReflectionTestUtils.getField;
import static uk.gov.hmcts.reform.sscs.snapshots.SnapshotFiles.assertMatchesSnapshot;
import static uk.gov.hmcts.reform.sscs.snapshots.SnapshotFiles.canonical;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import uk.gov.hmcts.reform.sscs.services.TransformationService;

@SpringBootTest
class JacksonModuleBaselineTest {

    private final ObjectMapper springObjectMapper;
    private final TransformationService transformationService;

    @Autowired
    JacksonModuleBaselineTest(final ObjectMapper springObjectMapper,
                              final TransformationService transformationService) {
        this.springObjectMapper = springObjectMapper;
        this.transformationService = transformationService;
    }

    @Test
    void discoverableModulesMatchBaseline() {
        assertMatchesSnapshot("jackson/discoverable-modules.json",
                            canonical(MapperFingerprint.discoverableModules()));
    }

    @Test
    void springContextMapperMatchesBaseline() {
        assertMatchesSnapshot("jackson/spring-context-mapper.json",
                            canonical(MapperFingerprint.of(springObjectMapper)));
    }

    @Test
    void transformationServiceMapperMatchesBaseline() {
        final ObjectMapper mapper = (ObjectMapper) getField(transformationService, "mapper");

        assertMatchesSnapshot("jackson/transformation-service-mapper.json",
                            canonical(MapperFingerprint.of(mapper)));
    }
}
