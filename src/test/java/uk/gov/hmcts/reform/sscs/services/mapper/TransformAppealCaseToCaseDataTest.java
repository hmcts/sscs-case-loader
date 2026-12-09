package uk.gov.hmcts.reform.sscs.services.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import uk.gov.hmcts.reform.sscs.ccd.domain.Contact;
import uk.gov.hmcts.reform.sscs.ccd.domain.RegionalProcessingCenter;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseData;
import uk.gov.hmcts.reform.sscs.ccd.domain.Subscription;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.AppealCase;
import uk.gov.hmcts.reform.sscs.service.AirLookupService;
import uk.gov.hmcts.reform.sscs.service.RegionalProcessingCenterService;
import uk.gov.hmcts.reform.sscs.services.date.DateHelper;
import uk.gov.hmcts.reform.sscs.services.refdata.ReferenceDataService;

@ExtendWith(MockitoExtension.class)
public class TransformAppealCaseToCaseDataTest {

    private static final String expectedRegionName = "region-name";

    @Mock
    private ReferenceDataService referenceDataService;

    @Mock
    private AirLookupService airLookupService;

    @Mock
    private CaseDataEventBuilder caseDataEventBuilder;

    @Mock
    private RegionalProcessingCenterService regionalProcessingCenterService;

    private TransformAppealCaseToCaseData transformAppealCaseToCaseData;


    private final RegionalProcessingCenter expectedRegionalProcessingCentre = RegionalProcessingCenter.builder()
        .name(expectedRegionName).build();

    @BeforeEach
    void setUp() {
        final CaseDataBuilder caseDataBuilder =
            new CaseDataBuilder(referenceDataService, caseDataEventBuilder, regionalProcessingCenterService,
                airLookupService);

        transformAppealCaseToCaseData = new TransformAppealCaseToCaseData(caseDataBuilder);

        lenient().when(regionalProcessingCenterService.getByVenueId("68")).thenReturn(expectedRegionalProcessingCentre);
        lenient().when(referenceDataService.getTbtCode("2")).thenReturn("O");
        lenient().when(airLookupService.lookupAirVenueNameByPostCode(any(), any())).thenReturn("Venue1");
    }

    @Test
    void givenGapsCaseWithOneSinglePartyAndRoleIdEqualTo4_shouldStoreItAsAppellant() throws Exception {
        AppealCase appealCase = getAppealCase("AppealCase.json");

        SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);

        assertThat(caseData.getAppeal().getAppellant()).isNotNull();
        assertThat(caseData.getAppeal().getAppellant().getName().getLastName()).isEqualTo("Elderberry");
        assertThat(caseData.getAppeal().getAppellant().getAppointee()).isNull();
        assertThat(caseData.getAppeal().getAppellant().getIsAppointee()).isEqualTo("No");
    }

    @Test
    void givenGapsCaseWithPartyWithRoleIdEqualTo24_shouldStoreItAsAppellant() throws Exception {
        AppealCase appealCaseWithAppointee = getAppealCase("AppealCaseWithAppointee.json");

        SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCaseWithAppointee);

        assertThat(caseData.getAppeal().getAppellant()).isNotNull();
        assertThat(caseData.getAppeal().getAppellant().getAppointee()).isNotNull();
        assertThat(caseData.getAppeal().getAppellant().getName().getLastName()).isEqualTo("Appellant");
        assertThat(caseData.getAppeal().getAppellant().getAppointee().getName().getLastName()).isEqualTo("Appointee");
        assertThat(caseData.getAppeal().getAppellant().getIsAppointee()).isEqualTo("Yes");
    }

    @Test
    void givenACaseData_shouldBeTransformToCaseDataWithSubscriptionsAndAppealNumber() throws Exception {
        AppealCase appealCase = getAppealCase("AppealCase.json");

        SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);

        String appealNumber = caseData.getSubscriptions().getAppellantSubscription().getTya();
        assertThat(appealNumber).as("appealNumber length is not 10 digits").hasSize(10);
        assertThat(caseData.getCaseReference()).as("Appeal references are mapped (SC Reference)")
            .isEqualTo("SC068/17/00013");
        assertThat(caseData.getCcdCaseId()).as("Appeal references are mapped (CCD ID)").isEqualTo("1111222233334444");
        assertThat(caseData.getRegionalProcessingCenter()).isEqualTo(expectedRegionalProcessingCentre);
        assertThat(caseData.getRegion()).isEqualTo(expectedRegionName);
        assertThat(caseData.getAppeal().getHearingType()).isEqualTo("oral");
        assertThat(caseData.getSubscriptions().getAppellantSubscription().getEmail())
            .isEqualTo(caseData.getAppeal().getAppellant().getContact().getEmail());
        assertThat(caseData.getSubscriptions().getAppellantSubscription().getMobile())
            .isEqualTo(caseData.getAppeal().getAppellant().getContact().getMobile());
        String dob = DateHelper.getValidDateOrTime(appealCase.getParties().get(0).getDob(), true);

        assertThat(caseData.getAppeal().getAppellant().getIdentity().getDob()).isEqualTo(dob);
    }

    @Test
    void givenACaseDataWithAppointee_shouldBeTransformToCaseDataWithSubscriptionsAndAppealNumber()
        throws Exception {
        AppealCase appealCase = getAppealCase("AppealCaseWithAppointee.json");

        SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);

        String appealNumber = caseData.getSubscriptions().getAppellantSubscription().getTya();
        assertThat(appealNumber).as("appealNumber length is not 10 digits").hasSize(10);
        assertThat(caseData.getCaseReference()).as("Appeal references are mapped (SC Reference)")
            .isEqualTo("SC068/17/00013");
        assertThat(caseData.getCcdCaseId()).as("Appeal references are mapped (CCD ID)").isEqualTo("1111222233334444");
        assertThat(caseData.getRegionalProcessingCenter()).isEqualTo(expectedRegionalProcessingCentre);
        assertThat(caseData.getRegion()).isEqualTo(expectedRegionName);
        assertThat(caseData.getAppeal().getHearingType()).isEqualTo("oral");
        assertThat(caseData.getSubscriptions().getAppellantSubscription().getEmail()).isEqualTo("");
        assertThat(caseData.getSubscriptions().getAppellantSubscription().getMobile()).isEqualTo("");
        assertThat(caseData.getSubscriptions().getAppointeeSubscription()).isNotNull();
        assertThat(caseData.getSubscriptions().getAppointeeSubscription().getMobile())
            .isEqualTo(caseData.getAppeal().getAppellant().getAppointee().getContact().getMobile());
        assertThat(caseData.getSubscriptions().getAppointeeSubscription().getEmail())
            .isEqualTo(caseData.getAppeal().getAppellant().getAppointee().getContact().getEmail());

        assertThat(caseData.getAppeal().getAppellant().getIdentity().getDob()).isEqualTo("1998-01-01");
    }

    @Test
    void givenACaseDataWithAppointeeNoEmail_shouldBeTransformToCaseDataWithSubscriptionsAndAppealNumber()
        throws Exception {
        AppealCase appealCase = getAppealCase("AppealCaseWithAppointeeNoEmail.json");

        SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);

        String appealNumber = caseData.getSubscriptions().getAppellantSubscription().getTya();
        assertThat(appealNumber).as("appealNumber length is not 10 digits").hasSize(10);
        assertThat(caseData.getCaseReference()).as("Appeal references are mapped (SC Reference)")
            .isEqualTo("SC068/17/00013");
        assertThat(caseData.getCcdCaseId()).as("Appeal references are mapped (CCD ID)").isEqualTo("1111222233334444");
        assertThat(caseData.getRegionalProcessingCenter()).isEqualTo(expectedRegionalProcessingCentre);
        assertThat(caseData.getRegion()).isEqualTo(expectedRegionName);
        assertThat(caseData.getAppeal().getHearingType()).isEqualTo("oral");
        assertThat(caseData.getSubscriptions().getAppointeeSubscription()).isNotNull();
        assertThat(caseData.getSubscriptions().getAppointeeSubscription().getMobile())
            .isEqualTo(caseData.getAppeal().getAppellant().getAppointee().getContact().getMobile());
        assertThat(caseData.getSubscriptions().getAppointeeSubscription().getEmail()).isEqualTo("");

        assertThat(caseData.getAppeal().getAppellant().getIdentity().getDob()).isEqualTo("1998-01-01");
    }

    @Test
    void givenACaseDataWithAppointeeNoMobile_shouldBeTransformToCaseDataWithSubscriptionsAndAppealNumber()
        throws Exception {
        AppealCase appealCase = getAppealCase("AppealCaseWithAppointeeNoMobile.json");

        SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);

        String appealNumber = caseData.getSubscriptions().getAppellantSubscription().getTya();
        assertThat(appealNumber).as("appealNumber length is not 10 digits").hasSize(10);
        assertThat(caseData.getCaseReference()).as("Appeal references are mapped (SC Reference)")
            .isEqualTo("SC068/17/00013");
        assertThat(caseData.getCcdCaseId()).as("Appeal references are mapped (CCD ID)").isEqualTo("1111222233334444");
        assertThat(caseData.getRegionalProcessingCenter()).isEqualTo(expectedRegionalProcessingCentre);
        assertThat(caseData.getRegion()).isEqualTo(expectedRegionName);
        assertThat(caseData.getAppeal().getHearingType()).isEqualTo("oral");
        assertThat(caseData.getSubscriptions().getAppointeeSubscription()).isNotNull();
        assertThat(caseData.getSubscriptions().getAppointeeSubscription().getMobile()).isEqualTo("");
        assertThat(caseData.getSubscriptions().getAppointeeSubscription().getEmail())
            .isEqualTo(caseData.getAppeal().getAppellant().getAppointee().getContact().getEmail());

        assertThat(caseData.getAppeal().getAppellant().getIdentity().getDob()).isEqualTo("1998-01-01");
    }

    @Test
    void givenACaseDataWithRepresentative_shouldTransformToCaseDataWithRepresentativeSubscription()
        throws Exception {
        final AppealCase appealCase = getAppealCase("AppealCaseWithRepresentative.json");
        final SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);
        assertThat(caseData.getSubscriptions().getRepresentativeSubscription().getTya())
            .as("tya field should have a length of 10")
            .hasSize(10);
        final Subscription expectedRepresentativeSubscription = Subscription.builder()
            .email("john@example.com")
            .subscribeEmail("No")
            .mobile("07123456789")
            .reason("")
            .subscribeSms("No")
            .tya(caseData.getSubscriptions().getRepresentativeSubscription().getTya())
            .build();
        final Contact expectedContact = Contact.builder().email("john@example.com").mobile("07123456789").build();
        assertThat(caseData.getSubscriptions().getRepresentativeSubscription())
            .as("Representative Subscriptions is not as expected")
            .isEqualTo(expectedRepresentativeSubscription);
        assertThat(caseData.getAppeal().getRep()).as("Representative must not be null").isNotNull();
        assertThat(caseData.getAppeal().getRep().getContact()).as("Contact should be equal").isEqualTo(expectedContact);

        assertThat(caseData.getSubscriptions().getRepresentativeSubscription().getMobile())
            .isEqualTo(caseData.getAppeal().getRep().getContact().getMobile());
        assertThat(caseData.getSubscriptions().getRepresentativeSubscription().getEmail())
            .isEqualTo(caseData.getAppeal().getRep().getContact().getEmail());
    }

    @Test
    void givenACaseDataWithRepresentativeNoEmail_shouldTransformToCaseDataWithRepresentativeSubscription()
        throws Exception {
        final AppealCase appealCase = getAppealCase("AppealCaseWithRepresentativeNoEmail.json");
        final SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);
        assertThat(caseData.getSubscriptions().getRepresentativeSubscription().getTya())
            .as("tya field should have a length of 10")
            .hasSize(10);
        final Subscription expectedRepresentativeSubscription = Subscription.builder()
            .email("")
            .subscribeEmail("No")
            .mobile("07123456789")
            .reason("")
            .subscribeSms("No")
            .tya(caseData.getSubscriptions().getRepresentativeSubscription().getTya())
            .build();
        final Contact expectedContact = Contact.builder().mobile("07123456789").build();
        assertThat(caseData.getSubscriptions().getRepresentativeSubscription())
            .as("Representative Subscriptions is not as expected")
            .isEqualTo(expectedRepresentativeSubscription);
        assertThat(caseData.getAppeal().getRep()).as("Representative must not be null").isNotNull();
        assertThat(caseData.getAppeal().getRep().getContact()).as("Contact should be equal").isEqualTo(expectedContact);
    }

    @Test
    void givenACaseDataWithRepresentativeNoMobile_shouldTransformToCaseDataWithRepresentativeSubscription()
        throws Exception {
        final AppealCase appealCase = getAppealCase("AppealCaseWithRepresentativeNoMobile.json");
        final SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);
        assertThat(caseData.getSubscriptions().getRepresentativeSubscription().getTya())
            .as("tya field should have a length of 10")
            .hasSize(10);
        final Subscription expectedRepresentativeSubscription = Subscription.builder()
            .email("john@example.com")
            .subscribeEmail("No")
            .mobile("")
            .reason("")
            .subscribeSms("No")
            .tya(caseData.getSubscriptions().getRepresentativeSubscription().getTya())
            .build();
        final Contact expectedContact = Contact.builder().email("john@example.com").build();
        assertThat(caseData.getSubscriptions().getRepresentativeSubscription())
            .as("Representative Subscriptions is not as expected")
            .isEqualTo(expectedRepresentativeSubscription);
        assertThat(caseData.getAppeal().getRep()).as("Representative must not be null").isNotNull();
        assertThat(caseData.getAppeal().getRep().getContact()).as("Contact should be equal").isEqualTo(expectedContact);
    }

    @Test
    void givenACaseWithAppellantPostcode_shouldTransformToCaseDataWithProcessingVenue()
        throws Exception {
        final AppealCase appealCase = getAppealCase("AppealCase.json");

        final SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);

        assertThat(caseData.getProcessingVenue()).isEqualTo("Venue1");
    }

    @Test
    void givenACaseWithNoPostcodes_shouldTransformToCaseDataWithoutProcessingVenue()
        throws Exception {
        final AppealCase appealCase = getAppealCase("AppealCaseWithNoParties.json");

        final SscsCaseData caseData = transformAppealCaseToCaseData.transform(appealCase);

        assertThat(caseData.getProcessingVenue()).isNull();
    }

    public static AppealCase getAppealCase(String filename) throws Exception {
        ObjectMapper mapper = Jackson2ObjectMapperBuilder
            .json()
            .indentOutput(true)
            .build();

        String appealCaseJson = IOUtils.toString(Objects.requireNonNull(TransformAppealCaseToCaseDataTest.class
            .getClassLoader().getResourceAsStream(filename)), StandardCharsets.UTF_8.name()
        );

        return mapper.readerFor(AppealCase.class).readValue(appealCaseJson);
    }
}
