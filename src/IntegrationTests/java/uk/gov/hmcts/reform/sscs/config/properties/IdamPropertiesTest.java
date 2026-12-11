package uk.gov.hmcts.reform.sscs.config.properties;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;

@SpringBootTest
@ComponentScan(basePackages = {"uk.gov.hmcts.reform.sscs.services", "uk.gov.hmcts.reform.sscs.config"})
class IdamPropertiesTest {

    @MockitoBean
    SftpChannelAdapter channelAdapter;

    private IdamProperties idamProperties;

    @Autowired
    IdamPropertiesTest(IdamProperties idamProperties) {
        this.idamProperties = idamProperties;
    }

    @Test
    void givenAnInstanceOfIdamProperties_shouldContentOauth2Values() {
        IdamProperties.Oauth2 oauth2 = idamProperties.getOauth2();
        assertThat(oauth2.getClient()).isNotNull();
        assertThat(oauth2.getUser()).isNotNull();
        assertThat(oauth2.getRedirectUrl()).isNotNull();
    }
}
