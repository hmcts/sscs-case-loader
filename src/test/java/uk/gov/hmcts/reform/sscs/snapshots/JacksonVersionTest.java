package uk.gov.hmcts.reform.sscs.snapshots;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.Version;
import com.fasterxml.jackson.databind.cfg.PackageVersion;
import org.junit.jupiter.api.Test;

class JacksonVersionTest {

    @Test
    void jacksonDatabindIsThePinnedJackson2Line() {
        final Version databind = PackageVersion.VERSION;

        assertThat(databind.getMajorVersion()).isEqualTo(2);
        assertThat(databind.getMinorVersion()).isEqualTo(23);
    }
}
