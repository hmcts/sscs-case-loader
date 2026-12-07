package uk.gov.hmcts.reform.sscs.golden;

import static uk.gov.hmcts.reform.sscs.golden.GoldenFiles.assertMatchesGolden;
import static uk.gov.hmcts.reform.sscs.golden.GoldenFiles.canonical;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class JacksonModuleBaselineTest {

    @Test
    void discoverableModulesMatchBaseline() {
        assertMatchesGolden("jackson/discoverable-modules.json",
                            canonical(MapperFingerprint.discoverableModules()));
    }

    @Test
    void findAndRegisterModulesMapperMatchesBaseline() {
        assertMatchesGolden("jackson/find-and-register-modules-mapper.json",
                            canonical(MapperFingerprint.of(new ObjectMapper().findAndRegisterModules())));
    }
}
