package uk.gov.hmcts.reform.sscs.services;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.sscs.model.VenueDetails;
import uk.gov.hmcts.reform.sscs.refdata.RefDataRepository;
import uk.gov.hmcts.reform.sscs.service.VenueDataLoader;
import uk.gov.hmcts.reform.sscs.services.refdata.ReferenceDataService;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;

@SpringBootTest
class ReferenceDataServiceTest {

    @MockitoBean
    private SftpChannelAdapter channelAdapter;

    private final VenueDataLoader venueDataLoader;

    private final RefDataRepository refDataRepo;

    private ReferenceDataService referenceDataService;

    @Autowired
    ReferenceDataServiceTest(VenueDataLoader venueDataLoader, RefDataRepository refDataRepo) {
        this.venueDataLoader = venueDataLoader;
        this.refDataRepo = refDataRepo;
    }

    @BeforeEach
    void setUp() {
        referenceDataService = new ReferenceDataService(venueDataLoader);
    }

    @Test
    void givenVenueIdShouldReturnVenueDetails() {
        VenueDetails venueDetails = VenueDetails.builder()
            .venueId("43")
            .threeDigitReference("SC043")
            .regionalProcessingCentre("SSCS Bradford")
            .venName("Milton Keynes Magistrates Court")
            .venAddressLine1("300 Silbury Boulevard")
            .venAddressLine2("")
            .venAddressTown("Central Milton Keynes")
            .venAddressCounty("")
            .venAddressPostcode("MK9 2AJ")
            .venAddressTelNo("")
            .districtId("201")
            .url("https://goo.gl/maps/5nWYgZvnWGY2R3dV8")
            .active("Yes")
            .gapsVenName("Milton Keynes")
            .legacyVenue("")
            .comments("")
            .epimsId("497356")
            .build();

        assertThat(referenceDataService.getVenueDetails("43")).isEqualTo(venueDetails);

    }

    @Test
    void givenDifferentVenueIdsShouldReturnExpectedResponse() {
        assertThat(referenceDataService.getVenueDetails("xxxxx")).isNull();
        assertThat(referenceDataService.getVenueDetails("")).isNull();
        assertThat(referenceDataService.getVenueDetails(null)).isNull();
    }
}
