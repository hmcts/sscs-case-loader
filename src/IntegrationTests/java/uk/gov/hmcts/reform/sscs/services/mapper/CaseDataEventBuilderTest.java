package uk.gov.hmcts.reform.sscs.services.mapper;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.given;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.apache.commons.io.FileUtils;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.ccd.client.CoreCaseDataApi;
import uk.gov.hmcts.reform.ccd.client.model.CaseDetails;
import uk.gov.hmcts.reform.ccd.client.model.SearchResult;
import uk.gov.hmcts.reform.sscs.ccd.config.CcdRequestDetails;
import uk.gov.hmcts.reform.sscs.ccd.domain.Event;
import uk.gov.hmcts.reform.sscs.ccd.service.SscsQueryBuilder;
import uk.gov.hmcts.reform.sscs.idam.IdamService;
import uk.gov.hmcts.reform.sscs.idam.IdamTokens;
import uk.gov.hmcts.reform.sscs.models.GapsEvent;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.AppealCase;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.PostponementRequests;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;

@SpringBootTest
class CaseDataEventBuilderTest extends CaseDataBuilderBaseTest {


    //fixme: we need to inject this object even though it's not used in this context
    @MockitoBean
    private SftpChannelAdapter channelAdapter;

    @MockitoBean
    private CoreCaseDataApi coreCaseDataApi;
    @MockitoBean
    private IdamService idamService;
    private CaseDataEventBuilder caseDataEventBuilder;
    private CcdRequestDetails ccdRequestDetails;

    private static final String CASE_DETAILS_WITH_HEARINGS_JSON = "src/test/resources/CaseDetailsWithHearings.json";
    private List<Event> events;
    private AppealCase appeal;

    @Autowired
    CaseDataEventBuilderTest(CaseDataEventBuilder caseDataEventBuilder, CcdRequestDetails ccdRequestDetails) {
        this.caseDataEventBuilder = caseDataEventBuilder;
        this.ccdRequestDetails = ccdRequestDetails;
    }

    @BeforeEach
    void setUp() throws Exception {
        IdamTokens idamTokens = IdamTokens.builder()
            .idamOauth2Token("oauth2Token")
            .serviceAuthorization("serviceToken")
            .userId("16")
            .build();
        given(idamService.getIdamTokens()).willReturn(idamTokens);

        SearchSourceBuilder query = SscsQueryBuilder.findCaseBySingleField("data.caseReference", "SC068/17/00011");

        given(coreCaseDataApi.searchCases(
            "oauth2Token",
            "serviceToken",
            ccdRequestDetails.getCaseTypeId(),
            query.toString()
        )).willReturn(SearchResult.builder().cases(Collections.singletonList(getCaseDetails())).build());
    }

    /*
           scenario1:
           Given minor status with id 27
           And multiple hearing objects
           And two postponed request elements with the granted field to 'Y'
           And none of them matching the hearing id field neither in Delta or in CCD
           Then NO postponed element is created
        */
    @Test
    void givenScenario1ThenNoPostponedEventIsNotCreated() throws Exception {
        appeal = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .appealCaseRefNum("SC068/17/00011")
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE)
            ))
            .minorStatus(Collections.singletonList(
                super.buildMinorStatusGivenIdAndDate("27", MINOR_STATUS_ID_27_DATE)))
            .hearing(Arrays.asList(
                Hearing.builder().hearingId("1").build(),
                Hearing.builder().hearingId("2").build()
            ))
            .postponementRequests(Arrays.asList(
                new PostponementRequests(
                    "Y", "3", null, null),
                new PostponementRequests(
                    "Y", "4", null, null)
            ))
            .build();

        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        assertThat(events).as("No postponed event expected here").isEmpty();
    }

    /*
       scenario2:
       Given minor status with id 27
       And multiple hearing objects
       And two postponed request elements with the granted field to 'Y'
       And one of them matching the hearing id field to the hearing in the Delta
       Then one postponed element is created
    */
    @Test
    void givenScenario2ThenPostponedIsCreated() {
        appeal = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE)
            ))
            .minorStatus(Collections.singletonList(
                super.buildMinorStatusGivenIdAndDate("27", MINOR_STATUS_ID_27_DATE)))
            .hearing(Arrays.asList(
                Hearing.builder().hearingId("1").build(),
                Hearing.builder().hearingId("2").build()
            ))
            .postponementRequests(Arrays.asList(
                new PostponementRequests(
                    "Y", "1", null, null),
                new PostponementRequests(
                    "Y", "", null, null)
            ))
            .build();


        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        assertThat(events).as("One postponed event expected here").hasSize(1);
        assertThat(events.get(0).getValue().getType()).as("type expected is postponed")
            .isEqualTo(GapsEvent.HEARING_POSTPONED.getType());
        LocalDateTime actualPostponedDate = LocalDateTime.parse(events.get(0).getValue().getDate());
        LocalDateTime expectedDate = ZonedDateTime.parse(MINOR_STATUS_ID_27_DATE).toLocalDateTime();
        assertThat(actualPostponedDate).isEqualTo(expectedDate);
    }

    /*
      scenario3:
      Given minor status with id 27
      And multiple hearing objects
      And two postponed request elements with the granted field to 'Y'
      And one of them matching the hearing id field to the hearing in the existing Case in CDD
      Then one postponed element is created
   */
    @Test
    void givenScenario3ThenPostponedIsCreated() throws Exception {
        appeal = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .appealCaseRefNum("SC068/17/00011")
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE)
            ))
            .minorStatus(Collections.singletonList(
                super.buildMinorStatusGivenIdAndDate("27", MINOR_STATUS_ID_27_DATE)))
            .postponementRequests(Arrays.asList(
                new PostponementRequests(
                    "Y", "6", null, null),
                new PostponementRequests(
                    "Y", "", null, null)
            ))
            .build();

        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        assertThat(events).as("One postponed event expected here").hasSize(1);
        assertThat(events.get(0).getValue().getType()).as("type expected is postponed")
            .isEqualTo(GapsEvent.HEARING_POSTPONED.getType());
        LocalDateTime actualPostponedDate = LocalDateTime.parse(events.get(0).getValue().getDate());
        LocalDateTime expectedDate = ZonedDateTime.parse(MINOR_STATUS_ID_27_DATE).toLocalDateTime();
        assertThat(actualPostponedDate).isEqualTo(expectedDate);
    }

    private static CaseDetails getCaseDetails() throws IOException {
        String caseDetailsWithHearings = FileUtils.readFileToString(
            new File(CaseDataEventBuilderTest.CASE_DETAILS_WITH_HEARINGS_JSON),
            StandardCharsets.UTF_8.name());
        ObjectMapper mapper = Jackson2ObjectMapperBuilder.json().build();
        return mapper.readerFor(CaseDetails.class).readValue(caseDetailsWithHearings);
    }

    /*
       scenario4:
       Given major status with id 18 is the current appeal status
       And postponed_granted Yes
       And no hearing element present in Delta
       And there is a hearingId matching to the postponementHearingId in the existing case in CCD
       Then create a Postponed event with major status date_set
    */
    @Test
    void givenScenario4ThenPostponedIsCreated() throws IOException {
        appeal = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .appealCaseRefNum("SC068/17/00011")
            .majorStatus(Arrays.asList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    APPEAL_RECEIVED_DATE),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                    RESPONSE_RECEIVED_DATE)
            ))
            .postponementRequests(Collections.singletonList(
                new PostponementRequests(
                    "Y", "6", null, null)
            ))
            .build();

        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        assertThat(events).as("expected one postponed event here").hasSize(1);
        LocalDateTime expectedDate = ZonedDateTime.parse(RESPONSE_RECEIVED_DATE).toLocalDateTime();
        LocalDateTime actualDate = LocalDateTime.parse(events.get(0).getValue().getDate());
        assertThat(actualDate).as("event date must be equal to major status 18 date").isEqualTo(expectedDate);
    }

    /*
   Scenario 5:
   Given scenario4 and scenario3 in the same Delta
   Then two postponed events should be created
    */
    @Test
    void givenScenario5Then2PostponedEventsAreCreated() throws IOException {
        appeal = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .appealCaseRefNum("SC068/17/00011")
            .majorStatus(Arrays.asList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    APPEAL_RECEIVED_DATE),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                    RESPONSE_RECEIVED_DATE)
            ))
            .minorStatus(Collections.singletonList(
                super.buildMinorStatusGivenIdAndDate("27", MINOR_STATUS_ID_27_DATE)))
            .postponementRequests(Arrays.asList(
                new PostponementRequests(
                    "Y", "6", null, null),
                new PostponementRequests(
                    "Y", "", null, null)
            ))
            .build();

        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        assertThat(events).as("2 postponed events expected here").hasSize(2);

        LocalDateTime expectedDateOfPostponedComingFromMajorStatus = ZonedDateTime.parse(RESPONSE_RECEIVED_DATE)
            .toLocalDateTime();
        LocalDateTime actualDateOfPostponedComingFromMajorStatus = LocalDateTime.parse(
            events.get(0).getValue().getDate());
        assertThat(actualDateOfPostponedComingFromMajorStatus).as("event date must be equal to major status 18 date")
            .isEqualTo(expectedDateOfPostponedComingFromMajorStatus);

        LocalDateTime expectedDateOfPostponedComingFromMinorStatus = ZonedDateTime.parse(MINOR_STATUS_ID_27_DATE)
            .toLocalDateTime();
        LocalDateTime actualDateOfPostponedComingFromMinorStatus = LocalDateTime.parse(
            events.get(1).getValue().getDate());
        assertThat(actualDateOfPostponedComingFromMinorStatus).as("event date must be equal to major status 18 date")
            .isEqualTo(expectedDateOfPostponedComingFromMinorStatus);
    }

}
