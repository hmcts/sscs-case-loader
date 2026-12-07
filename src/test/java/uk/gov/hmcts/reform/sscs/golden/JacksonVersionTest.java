package uk.gov.hmcts.reform.sscs.golden;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.Version;
import com.fasterxml.jackson.databind.cfg.PackageVersion;
import org.junit.jupiter.api.Test;

/**
 * sscs-common 7.x runs on Spring Boot 4 but stays on Jackson 2: all its models use Jackson 2 annotations and
 * mappers. Fails if the build resolves a different Jackson 2 line than the pinned one (see build.gradle).
 */
class JacksonVersionTest {

    @Test
    void jacksonDatabindIsThePinnedJackson2Line() {
        Version databind = PackageVersion.VERSION;

        assertThat(databind.getMajorVersion()).isEqualTo(2);
        assertThat(databind.getMinorVersion()).isGreaterThanOrEqualTo(21);
    }
}
