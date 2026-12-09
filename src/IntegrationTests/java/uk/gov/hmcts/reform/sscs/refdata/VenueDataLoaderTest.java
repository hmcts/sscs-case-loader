package uk.gov.hmcts.reform.sscs.refdata;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.sscs.model.VenueDetails;
import uk.gov.hmcts.reform.sscs.service.VenueDataLoader;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;

@SpringBootTest
class VenueDataLoaderTest {

    @MockitoBean
    SftpChannelAdapter channelAdapter;

    private VenueDataLoader venueDataLoader;

    @Autowired
    VenueDataLoaderTest(VenueDataLoader venueDataLoader) {
        this.venueDataLoader = venueDataLoader;
    }

    @Test
    void shouldLoadReferenceData() {
        Map<String, VenueDetails> venueDetailsMap = venueDataLoader.getVenueDetailsMap();

        assertThat(venueDetailsMap).isNotNull();
    }
}
