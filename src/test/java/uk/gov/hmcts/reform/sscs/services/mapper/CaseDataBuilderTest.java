package uk.gov.hmcts.reform.sscs.services.mapper;

import static com.google.common.collect.Lists.newArrayList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.sscs.services.mapper.CaseDataBuilder.NO;
import static uk.gov.hmcts.reform.sscs.services.mapper.CaseDataBuilder.buildSubscriptionWithDefaults;
import static uk.gov.hmcts.reform.sscs.services.mapper.TransformAppealCaseToCaseData.APPELLANT_ROLE_ID;
import static uk.gov.hmcts.reform.sscs.services.mapper.TransformAppealCaseToCaseData.APPOINTEE_ROLE_ID;
import static uk.gov.hmcts.reform.sscs.services.mapper.TransformAppealCaseToCaseData.REP_ROLE_ID;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.sscs.ccd.domain.*;
import uk.gov.hmcts.reform.sscs.model.VenueDetails;
import uk.gov.hmcts.reform.sscs.models.GapsEvent;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.AppealCase;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Parties;
import uk.gov.hmcts.reform.sscs.service.AirLookupService;
import uk.gov.hmcts.reform.sscs.service.RegionalProcessingCenterService;
import uk.gov.hmcts.reform.sscs.services.refdata.ReferenceDataService;

@ExtendWith(MockitoExtension.class)
class CaseDataBuilderTest extends CaseDataBuilderBase {

    public static final String YES = "Yes";
    @Mock
    private ReferenceDataService refDataService;
    @Mock
    private CaseDataEventBuilder caseDataEventBuilder;
    @Mock
    private RegionalProcessingCenterService regionalProcessingCentreService;
    @Mock
    private AirLookupService airLookupService;
    private CaseDataBuilder caseDataBuilder;
    private AppealCase appeal;
    private Parties applicantParty;

    @BeforeEach
    void setUp() {
        createAppealCase(getHearing());
    }

    private void createAppealCase(List<uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing> hearings) {
        applicantParty = Parties.builder().postCode("AB1 1AB").build();
        appeal = AppealCase.builder()
            .parties(Collections.singletonList(applicantParty))
            .appealCaseCaseCodeId("1")
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE)
            ))
            .hearing(hearings)
            .minorStatus(Collections.singletonList(
                super.buildMinorStatusGivenIdAndDate("26", HEARING_POSTPONED_DATE)))
            .build();
        caseDataBuilder = new CaseDataBuilder(refDataService, caseDataEventBuilder, regionalProcessingCentreService,
            airLookupService);
    }

    public List<uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing> getHearing() {
        uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing hearing =
            new uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing("100",
                "venue",
                "outcomeDate",
                "notificationDate",
                "2017-05-24T00:00:00+01:00",
                "2017-05-24T10:30:00+01:00",
                "id");
        return newArrayList(hearing);
    }

    @Test
    void shouldBuildBenefitTypeGivenAppealCase() {
        when(refDataService.getBenefitType("1")).thenReturn("A");

        BenefitType benefitType = caseDataBuilder.buildBenefitType(appeal);
        assertThat(benefitType.getCode()).isEqualTo("A");
    }

    @Test
    void shouldBuildSubscriptionsWithAppealCaseNumber() {
        Subscriptions subscriptions = caseDataBuilder.buildSubscriptions(
            Optional.empty(), Optional.empty(), Optional.empty(), null
        );
        assertThat(subscriptions.getAppellantSubscription()).as("AppellantSubscription is null").isNotNull();
        assertThat(subscriptions.getRepresentativeSubscription()).as("Representative Subscription is null").isNotNull();
        String appealNumber = subscriptions.getAppellantSubscription().getTya();
        assertThat(appealNumber).as("appealNumber is empty").isNotEmpty();
        assertThat(appealNumber).as("appealNumber length is not 10 digits").hasSize(10);
        assertThat(subscriptions.getRepresentativeSubscription().getEmail())
            .as("representative email is not empty").isEmpty();
    }

    @Test
    void shouldBuildRepresentativeSubscriptionsWithAppealCaseNumber() {
        Parties party = Parties.builder()
            .email("my@email.com")
            .phone1("07123456789")
            .roleId(REP_ROLE_ID)
            .build();
        Subscriptions subscriptions = caseDataBuilder.buildSubscriptions(
            Optional.empty(), Optional.of(party), Optional.empty(), null
        );

        assertThat(subscriptions.getAppellantSubscription()).as("AppellantSubscription is null").isNotNull();
        assertThat(subscriptions.getRepresentativeSubscription()).as("Representative Subscription is null").isNotNull();
        assertThat(subscriptions.getAppointeeSubscription()).as("AppointeeSubscription is null").isNotNull();

        String appealNumber = subscriptions.getRepresentativeSubscription().getTya();
        assertThat(appealNumber).as("appealNumber is empty").isNotEmpty();
        assertThat(appealNumber).as("appealNumber length is not 10 digits").hasSize(10);
        assertThat(subscriptions.getRepresentativeSubscription().getEmail())
            .as("email is not " + party.getEmail()).isEqualTo(party.getEmail());
        assertThat(subscriptions.getRepresentativeSubscription().getMobile())
            .as("mobile number is not " + party.getMobile()).isEqualTo(party.getMobile());
        assertThat(subscriptions.getRepresentativeSubscription().getSubscribeEmail())
            .as("email should be un-subscribed").isEqualTo("No");
        assertThat(subscriptions.getRepresentativeSubscription().getSubscribeSms())
            .as("sms should be un-subscribed").isEqualTo("No");
    }

    @ParameterizedTest
    @CsvSource({"'',''", "invalid,''", "07123456789,07123456789"})
    void givenInvalidAppellantMobile_shouldFallbackToEmptyString(
        String mobileNumber,
        String expectedMobileNumber
    ) {
        Parties party = Parties.builder()
            .email("my@email.com")
            .phone1(mobileNumber)
            .roleId(APPELLANT_ROLE_ID)
            .build();

        Subscriptions subscriptions = caseDataBuilder.buildSubscriptions(
            Optional.of(party), Optional.empty(), Optional.empty(), null
        );

        assertThat(subscriptions.getAppellantSubscription().getMobile()).isEqualTo(expectedMobileNumber);
    }

    @ParameterizedTest
    @CsvSource({"'',''", "invalid,''", "07123456789,07123456789"})
    void givenInvalidRepMobile_shouldFallbackToEmptyString(String mobileNumber,
                                                           String expectedMobileNumber) {
        Parties party = Parties.builder()
            .email("my@email.com")
            .phone1(mobileNumber)
            .roleId(REP_ROLE_ID)
            .build();

        Subscriptions subscriptions = caseDataBuilder.buildSubscriptions(
            Optional.empty(), Optional.of(party), Optional.empty(), null
        );

        assertThat(subscriptions.getRepresentativeSubscription().getMobile()).isEqualTo(expectedMobileNumber);
    }

    @ParameterizedTest
    @CsvSource({"'',''", "invalid,''", "07123456789,07123456789"})
    void givenInvalidAppointeeMobile_shouldFallbackToEmptyString(
        String mobileNumber,
        String expectedMobileNumber
    ) {
        Parties party = Parties.builder()
            .email("my@email.com")
            .phone1(mobileNumber)
            .roleId(APPOINTEE_ROLE_ID)
            .build();

        Subscriptions subscriptions = caseDataBuilder.buildSubscriptions(
            Optional.empty(), Optional.empty(), Optional.of(party), null
        );

        assertThat(subscriptions.getAppointeeSubscription().getMobile()).isEqualTo(expectedMobileNumber);
    }

    @Test
    void givenAnEmptyParty_shouldBuildEmptySubscription() {
        String appealNumber = "";
        Subscription subscription = buildSubscriptionWithDefaults(Optional.empty(), null, appealNumber);

        assertThat(subscription.getEmail()).isEmpty();
        assertThat(subscription.getMobile()).isEmpty();
        assertThat(subscription.getReason()).isEmpty();
        assertThat(subscription.getSubscribeEmail()).isEqualTo(NO);
        assertThat(subscription.getSubscribeSms()).isEqualTo(NO);
        assertThat(subscription.getTya()).isEqualTo(appealNumber);
    }

    @Test
    void givenAParty_shouldBuildSubscriptionWithDefaults() {
        String email = "my@email.com";
        String mobile = "07123456789";

        Parties party = Parties.builder()
            .email(email)
            .phone1(mobile)
            .roleId(APPOINTEE_ROLE_ID)
            .build();

        String appealNumber = "123";
        Subscription subscription = buildSubscriptionWithDefaults(Optional.of(party), null, appealNumber);

        assertThat(subscription.getEmail()).isEqualTo(email);
        assertThat(subscription.getMobile()).isEqualTo(mobile);
        assertThat(subscription.getReason()).isEmpty();
        assertThat(subscription.getSubscribeEmail()).isEqualTo(NO);
        assertThat(subscription.getSubscribeSms()).isEqualTo(NO);
        assertThat(subscription.getTya()).isEqualTo(appealNumber);
    }

    @Test
    void shouldBuildHearingsGivenAppealWithHearingBookedStatus() {
        VenueDetails venue = VenueDetails.builder()
            .venName("name")
            .build();

        when(refDataService.getVenueDetails("venue")).thenReturn(venue);

        List<Hearing> hearings = caseDataBuilder.buildHearings(appeal);

        Hearing hearing = hearings.getFirst();

        assertThat(hearing.getValue().getAdjourned()).isEqualTo(NO);
        assertThat(hearing.getValue().getHearingDate()).isEqualTo("2017-05-24");
        assertThat(hearing.getValue().getTime()).isEqualTo("10:30:00");
        assertThat(hearing.getValue().getVenue().getName()).isEqualTo("name");
    }

    @Test
    void shouldCallAdjournedEventsBuilder() {
        AppealCase appealCase = AppealCase.builder().build();

        caseDataBuilder.buildEvent(appealCase);

        verify(caseDataEventBuilder, times(1)).buildAdjournedEvents(appealCase);
    }

    @Test
    void shouldCallPostponedEventsBuilder() {
        AppealCase appealCase = AppealCase.builder().build();

        caseDataBuilder.buildEvent(appealCase);

        verify(caseDataEventBuilder, times(1)).buildPostponedEvent(appealCase);
    }

    @Test
    void givenHearingInDeltaWhenBuildingHearingThenHearingIdAndVenueIdIsBuilt() {
        when(refDataService.getVenueDetails("venue")).thenReturn(VenueDetails.builder()
            .venName("name")
            .build());

        List<Hearing> hearingList = caseDataBuilder.buildHearings(appeal);

        assertThat(hearingList.getFirst().getValue().getHearingId()).isEqualTo("id");
        assertThat(hearingList.getFirst().getValue().getVenueId()).isEqualTo("venue");
    }

    @Test
    void shouldBuildRegionalProcessingCentreFromPostcodeWhenThereAreNoHearings() {
        createAppealCase(Collections.emptyList());
        RegionalProcessingCenter expectedRegionalProcessingCentre = RegionalProcessingCenter.builder()
            .name("RPC form postcode")
            .build();
        when(regionalProcessingCentreService.getByPostcode(applicantParty.getPostCode(), false))
            .thenReturn(expectedRegionalProcessingCentre);
        RegionalProcessingCenter regionalProcessingCentre =
            caseDataBuilder.buildRegionalProcessingCentre(appeal, applicantParty);

        assertThat(regionalProcessingCentre).isEqualTo(expectedRegionalProcessingCentre);
    }

    @Test
    void shouldBuildRegionalProcessingCentreFromPostcodeWhenHearingsIsNull() {
        createAppealCase(null);
        RegionalProcessingCenter expectedRegionalProcessingCentre = RegionalProcessingCenter.builder()
            .name("RPC form postcode")
            .build();
        when(regionalProcessingCentreService.getByPostcode(applicantParty.getPostCode(), false))
            .thenReturn(expectedRegionalProcessingCentre);
        RegionalProcessingCenter regionalProcessingCentre =
            caseDataBuilder.buildRegionalProcessingCentre(appeal, applicantParty);

        assertThat(regionalProcessingCentre).isEqualTo(expectedRegionalProcessingCentre);
    }

    @Test
    void shouldBuildRegionalProcessingCentreFromHearing() {
        RegionalProcessingCenter expectedRegionalProcessingCentre = RegionalProcessingCenter.builder()
            .name("RPC form Hearing")
            .build();
        when(regionalProcessingCentreService.getByVenueId("venue")).thenReturn(expectedRegionalProcessingCentre);
        RegionalProcessingCenter regionalProcessingCentre =
            caseDataBuilder.buildRegionalProcessingCentre(appeal, applicantParty);

        assertThat(regionalProcessingCentre).isEqualTo(expectedRegionalProcessingCentre);
    }

    @Test
    void shouldBuildRegionalProcessingCentreFromLastHearing() {
        uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing hearing1 =
            uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing.builder()
                .venueId("venue1")
                .sessionDate("2017-05-24T00:00:00+01:00")
                .appealTime("2017-05-24T10:30:00+01:00")
                .build();
        uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing hearing2 =
            uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing.builder()
                .venueId("venue2")
                .sessionDate("2017-05-26T00:00:00+01:00")
                .appealTime("2017-05-26T11:30:00+01:00")
                .build();
        uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing hearing3 =
            uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing.builder()
                .venueId("venue3")
                .sessionDate("2017-05-26T00:00:00+01:00")
                .appealTime("2017-05-26T10:30:00+01:00")
                .build();

        createAppealCase(Arrays.asList(hearing1, hearing2, hearing3));

        RegionalProcessingCenter expectedRegionalProcessingCentre = RegionalProcessingCenter.builder()
            .name("RPC form 2nd Hearing")
            .build();
        when(regionalProcessingCentreService.getByVenueId("venue3")).thenReturn(expectedRegionalProcessingCentre);
        RegionalProcessingCenter regionalProcessingCentre =
            caseDataBuilder.buildRegionalProcessingCentre(appeal, applicantParty);

        assertThat(regionalProcessingCentre).isEqualTo(expectedRegionalProcessingCentre);
    }

    @Test
    void shouldSetHearingOptionsWantsToAttendToNoForPaperCase() {
        String tribunalsTypeId = "1";

        Parties parties = Parties.builder().build();

        when(refDataService.getTbtCode(tribunalsTypeId)).thenReturn("P");

        HearingOptions hearingOptions = caseDataBuilder.buildHearingOptions(parties, tribunalsTypeId);

        assertThat(hearingOptions.getWantsToAttend()).isEqualTo(NO);


    }


    @Test
    void shouldSetHearingOptionsWantsToAttendToYesForOralCase() {
        String tribunalsTypeId = "2";

        Parties parties = Parties.builder().build();

        when(refDataService.getTbtCode(tribunalsTypeId)).thenReturn("O");

        HearingOptions hearingOptions = caseDataBuilder.buildHearingOptions(parties, tribunalsTypeId);

        assertThat(hearingOptions.getWantsToAttend()).isEqualTo(YES);

    }


    @Test
    void shouldSetHearingOptionsWantsToAttendToYesForDomiciliaryCase() {
        String tribunalsTypeId = "3";

        Parties parties = Parties.builder().build();

        when(refDataService.getTbtCode(tribunalsTypeId)).thenReturn("D");

        HearingOptions hearingOptions = caseDataBuilder.buildHearingOptions(parties, tribunalsTypeId);

        assertThat(hearingOptions.getWantsToAttend()).isEqualTo(NO);

    }

    @Test
    void shouldFindProcessingVenueFromAppellantPostcode() {
        createAppealCase(Collections.emptyList());

        when(airLookupService.lookupAirVenueNameByPostCode("AB1 1AB",
            BenefitType.builder().code("PIP").build())).thenReturn("venue1");

        String result = caseDataBuilder.findProcessingVenue(appeal.getAppealCaseId(),
            BenefitType.builder().code("PIP").build(), Optional.of(applicantParty), Optional.empty());

        assertThat(result).isEqualTo("venue1");
    }

    @Test
    void shouldFindProcessingVenueFromAppointeePostcode() {
        Parties appointeeParty = Parties.builder().postCode("ZZ1 1BC").build();

        createAppealCase(Collections.emptyList());

        when(airLookupService.lookupAirVenueNameByPostCode("ZZ1 1BC",
            BenefitType.builder().code("PIP").build())).thenReturn("venue1");

        String result = caseDataBuilder.findProcessingVenue(appeal.getAppealCaseId(),
            BenefitType.builder().code("PIP").build(), Optional.of(applicantParty), Optional.of(appointeeParty));

        assertThat(result).isEqualTo("venue1");
    }

    @Test
    void shouldFindProcessingVenueFromAppellentPostcodeWhenAppointeePostcodeIsNull() {
        createAppealCase(Collections.emptyList());

        when(airLookupService.lookupAirVenueNameByPostCode("AB1 1AB",
            BenefitType.builder().code("PIP").build())).thenReturn("venue1");

        String result = caseDataBuilder.findProcessingVenue(appeal.getAppealCaseId(),
            BenefitType.builder().code("PIP").build(), Optional.of(applicantParty), Optional.empty());

        assertThat(result).isEqualTo("venue1");
    }

}
