package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;
import uk.gov.hmcts.reform.sscs.model.VenueDetails;
import uk.gov.hmcts.reform.sscs.service.VenueService;

@ExtendWith(MockitoExtension.class)
class UpdateCcdProcessingVenueTest {
    private UpdateCcdProcessingVenue classUnderTest;

    @Mock
    private VenueService venueService;


    @BeforeEach
    void init() {
        classUnderTest = new UpdateCcdProcessingVenue(venueService);
    }

    @Test
    void returnFalseWhenNullGapsData() {
        assertThat(classUnderTest.updateVenue(null, null)).isFalse();
    }

    @Test
    void returnFalseWhenNullCcdData() {
        assertThat(classUnderTest.updateVenue(
                SscsCaseData.builder().build(),
                null
            )).isFalse();
    }

    @Test
    void returnFalseWhenNoCcdDataOrGapsData() {
        assertThat(classUnderTest.updateVenue(
                SscsCaseData.builder().build(),
                SscsCaseData.builder().build()
            )).isFalse();
    }

    @Test
    void returnTrueWhenCcdDataHasNullProcessingVenueName() {
        when(venueService.getEpimsIdForVenue(any())).thenReturn("12345");
        when(venueService.getVenueDetailsForActiveVenueByEpimsId("12345")).thenReturn(VenueDetails.builder().build());
        assertThat(classUnderTest.updateVenue(
                SscsCaseData.builder().processingVenue("venue1").build(),
                SscsCaseData.builder().processingVenue(null).build()
            )).isTrue();
    }

    @Test
    void returnFalseWhenCcdDataHasSameProcessingVenue() {
        assertThat(classUnderTest.updateVenue(
                SscsCaseData.builder()
                    .processingVenue("venue1")
                    .build(),
                SscsCaseData.builder()
                    .processingVenue("venue1")
                    .build()
            )).isFalse();
    }

    @Test
    void returnFalseWhenNewProcessingVenueHasLegacyVenueInCaseData() {
        when(venueService.getEpimsIdForVenue(any())).thenReturn("12345");
        when(venueService.getVenueDetailsForActiveVenueByEpimsId("12345"))
            .thenReturn(VenueDetails.builder().legacyVenue("venue2").build());

        assertThat(classUnderTest.updateVenue(
                SscsCaseData.builder()
                    .processingVenue("venue1")
                    .build(),
                SscsCaseData.builder()
                    .processingVenue("venue2")
                    .build()
            )).isFalse();
    }

    @Test
    void returnFalseWhenNewProcessingVenueIsInvalid() {
        when(venueService.getEpimsIdForVenue(any())).thenThrow(new IllegalStateException());

        assertThat(classUnderTest.updateVenue(
                SscsCaseData.builder()
                    .processingVenue("venue1")
                    .build(),
                SscsCaseData.builder()
                    .processingVenue("venue2")
                    .build()
            )).isFalse();
    }

    @Test
    void returnTrueWhenCcdDataHasDifferentProcessingVenue() {
        SscsCaseData gapsCaseData = SscsCaseData.builder()
            .processingVenue("Venue1")
            .build();

        SscsCaseData existingCcdCaseData = SscsCaseData.builder()
            .processingVenue("Venue2")
            .build();

        when(venueService.getEpimsIdForVenue(any())).thenReturn("12345");
        when(venueService.getVenueDetailsForActiveVenueByEpimsId("12345")).thenReturn(VenueDetails.builder().build());
        assertThat(classUnderTest.updateVenue(gapsCaseData, existingCcdCaseData)).isTrue();
        assertThat(existingCcdCaseData.getProcessingVenue()).isEqualTo(gapsCaseData.getProcessingVenue());
    }

}
