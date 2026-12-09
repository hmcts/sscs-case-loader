package uk.gov.hmcts.reform.sscs.services.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.sscs.CaseDetailsUtils;
import uk.gov.hmcts.reform.sscs.ccd.domain.Event;
import uk.gov.hmcts.reform.sscs.ccd.domain.EventDetails;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseDetails;
import uk.gov.hmcts.reform.sscs.ccd.service.CcdService;
import uk.gov.hmcts.reform.sscs.idam.IdamService;
import uk.gov.hmcts.reform.sscs.idam.IdamTokens;
import uk.gov.hmcts.reform.sscs.models.GapsEvent;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.AppealCase;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.MinorStatus;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.PostponementRequests;

@ExtendWith(MockitoExtension.class)
class CaseDataEventBuilderTest extends CaseDataBuilderBase {

    private static final String SESSION_DATE_TIME = "2017-05-23T00:00:00+01:00";
    private static final String LOCAL_SESSION_DATETIME = "2017-05-23T00:00:00";
    private static final String CASE_DETAILS_WITH_HEARINGS_JSON = "CaseDetailsWithHearings.json";
    private static final String APPEAL_CASE_REF_NUM = "SC002/000001/001";

    @Mock
    private IdamService idamService;
    @Mock
    private CcdService ccdService;
    @Mock
    private PostponedEventService<Hearing> postponedEventInferredFromDelta;
    @Mock
    private PostponedEventService<uk.gov.hmcts.reform.sscs.ccd.domain.Hearing> postponedEventInferredFromCcd;

    private CaseDataEventBuilder caseDataEventBuilder;
    private List<Event> events;

    @BeforeEach
    void setUp() {
        IdamTokens idamTokens = IdamTokens.builder()
            .idamOauth2Token("oauth2Token")
            .serviceAuthorization("serviceAuthorizationToken")
            .userId("16")
            .build();
        lenient().when(idamService.getIdamTokens()).thenReturn(idamTokens);

        String ignoreHearingPostponedBeforeDateProperty = "2020-12-07";
        caseDataEventBuilder = new CaseDataEventBuilder(ccdService, idamService, postponedEventInferredFromDelta,
            postponedEventInferredFromCcd, ignoreHearingPostponedBeforeDateProperty, true, true);
    }

    @ParameterizedTest
    @MethodSource("getMinotStatusListParameters")
    void whenMinorStatusIsNullOrEmptyThenPostponedEventIsNotCreated(List<MinorStatus> minorStatus) {
        AppealCase appealWithMinorStatusNull = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .majorStatus(Arrays.asList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.HEARING_POSTPONED.getStatus(),
                    HEARING_POSTPONED_DATE)
            ))
            .minorStatus(minorStatus)
            .build();

        events = caseDataEventBuilder.buildPostponedEvent(appealWithMinorStatusNull);

        assertThat(events).as("No Postponed event should be created here").isEmpty();
    }

    private static Stream<Arguments> getMinotStatusListParameters() {
        return Stream.of(Arguments.of((Object) null), Arguments.of(Collections.emptyList()));
    }

    @Test
    void shouldReturnAdjournedEventIfHearingOutComeIdIs110() {
        ArrayList<Hearing> hearings = new ArrayList<>();
        Hearing hearing = Hearing.builder().sessionDate(SESSION_DATE_TIME).outcomeId("110").build();
        hearings.add(hearing);
        AppealCase appealCase = AppealCase.builder().hearing(hearings).build();

        List<Event> adjournedEvents = caseDataEventBuilder.buildAdjournedEvents(appealCase);

        assertThat(adjournedEvents).hasSize(1);
        EventDetails event = adjournedEvents.getFirst().getValue();

        assertThat(event.getType()).isEqualTo(GapsEvent.HEARING_ADJOURNED.getType());
        assertThat(event.getDescription()).isEqualTo(GapsEvent.HEARING_ADJOURNED.getDescription());
        assertThat(event.getDate()).isEqualTo(LOCAL_SESSION_DATETIME);
    }

    @Test
    void shouldReturnAdjournedEventIfHearingOutComeIdIs126() {
        ArrayList<Hearing> hearings = new ArrayList<>();
        Hearing hearing = Hearing.builder().sessionDate(SESSION_DATE_TIME).outcomeId("126").build();
        hearings.add(hearing);
        AppealCase appealCase = AppealCase.builder().hearing(hearings).build();

        List<Event> adjournedEvents = caseDataEventBuilder.buildAdjournedEvents(appealCase);

        assertThat(adjournedEvents).hasSize(1);
        EventDetails event = adjournedEvents.getFirst().getValue();

        assertThat(event.getType()).isEqualTo(GapsEvent.HEARING_ADJOURNED.getType());
        assertThat(event.getDescription()).isEqualTo(GapsEvent.HEARING_ADJOURNED.getDescription());
        assertThat(event.getDate()).isEqualTo(LOCAL_SESSION_DATETIME);
    }

    @ParameterizedTest
    @ValueSource(strings = {"110", "111", "112", "113", "114", "115", "116", "117", "118", "119", "120", "121",
        "122", "123", "124", "125", "126"})
    void shouldReturnAdjournedEventIfHearingOutComeIdIsInTheRange110To126(String outcomeId) {
        ArrayList<Hearing> hearings = new ArrayList<>();
        Hearing hearing = Hearing.builder().sessionDate(SESSION_DATE_TIME).outcomeId(outcomeId).build();
        hearings.add(hearing);
        AppealCase appealCase = AppealCase.builder().hearing(hearings).build();

        List<Event> adjournedEvents = caseDataEventBuilder.buildAdjournedEvents(appealCase);

        assertThat(adjournedEvents).hasSize(1);
        EventDetails event = adjournedEvents.getFirst().getValue();

        assertThat(event.getType()).isEqualTo(GapsEvent.HEARING_ADJOURNED.getType());
        assertThat(event.getDescription()).isEqualTo(GapsEvent.HEARING_ADJOURNED.getDescription());
        assertThat(event.getDate()).isEqualTo(LOCAL_SESSION_DATETIME);
    }

    @ParameterizedTest
    @ValueSource(strings = {"109", "127"})
    void shouldNotReturnAdjournedEventIfHearingOutComeIdIsLessThan110OrGreaterThan126(String outcomeId) {
        ArrayList<Hearing> hearings = new ArrayList<>();
        Hearing hearing = Hearing.builder().sessionDate(SESSION_DATE_TIME).outcomeId(outcomeId).build();
        hearings.add(hearing);
        AppealCase appealCase = AppealCase.builder().hearing(hearings).build();

        List<Event> adjournedEvents = caseDataEventBuilder.buildAdjournedEvents(appealCase);

        assertThat(adjournedEvents).isEmpty();
    }

    @Test
    void shouldReturnEmptyListIfThereAreNoHearing() {
        AppealCase appealCase = AppealCase.builder().build();

        List<Event> adjournedEvents = caseDataEventBuilder.buildAdjournedEvents(appealCase);

        assertThat(adjournedEvents).isEqualTo(Collections.EMPTY_LIST);
    }

    @Test
    void shouldIgnoreHearingsWithNoOutComeIdWhenCreatingAdjournedEvents() {
        ArrayList<Hearing> hearings = new ArrayList<>();
        Hearing hearing1 = Hearing.builder().sessionDate(SESSION_DATE_TIME).outcomeId("110").build();
        Hearing hearing2 = Hearing.builder().sessionDate(SESSION_DATE_TIME).build();
        hearings.add(hearing1);
        hearings.add(hearing2);
        AppealCase appealCase = AppealCase.builder().hearing(hearings).build();

        List<Event> adjournedEvents = caseDataEventBuilder.buildAdjournedEvents(appealCase);

        assertThat(adjournedEvents).hasSize(1);
    }

    @Test
    void givenMinorStatusId27AndOneSinglePostponedWithGrantedYesThenNewPostponedIsCreated() {
        AppealCase appealWithMinorStatusId27AndPostponedGrantedY = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE)
            ))
            .minorStatus(Collections.singletonList(
                super.buildMinorStatusGivenIdAndDate("27", MINOR_STATUS_ID_27_DATE)))
            .postponementRequests(Collections.singletonList(
                new PostponementRequests(
                    "Y", null, null, null)
            ))
            .build();

        events = caseDataEventBuilder.buildPostponedEvent(appealWithMinorStatusId27AndPostponedGrantedY);

        assertThat(events).as("Events size expected is 1 here").hasSize(1);
        assertThat(GapsEvent.HEARING_POSTPONED.getType())
            .as("Postponed event is expected here").isEqualTo(events.getFirst().getValue().getType());
    }

    @Test
    void givenMinorStatusId27AndOneSinglePostponedRequestWithGrantedNoThenNoPostponedIsCreated() {
        AppealCase appealWithMinorStatusId27AndPostponedGrantedY = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE)
            ))
            .minorStatus(Collections.singletonList(
                super.buildMinorStatusGivenIdAndDate("27", MINOR_STATUS_ID_27_DATE)))
            .postponementRequests(Collections.singletonList(
                new PostponementRequests(
                    "N", null, null, null)
            ))
            .build();

        events = caseDataEventBuilder.buildPostponedEvent(appealWithMinorStatusId27AndPostponedGrantedY);

        assertThat(events).as("Events size expected is empty here").isEmpty();
    }

    /*
        scenario1:
        Given minor status with id 27
        And multiple hearing objects
        And two postponed request elements with the granted field to 'Y'
        And none of them matching the hearing id field neither in Delta or in CCD
        And major status date is greater than ignoreHearingPostponedBeforeDateProperty
        Then NO postponed element is created
     */
    @Test
    void givenScenario1ThenNoPostponedEventIsNotCreated() throws Exception {
        AppealCase appeal = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .appealCaseRefNum(APPEAL_CASE_REF_NUM)
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    APPEAL_RECEIVED_DATE_GREATER_THAN_IGNORE_DATE)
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

        when(postponedEventInferredFromDelta.matchToHearingId(appeal.getPostponementRequests(),
            appeal.getHearing())).thenReturn(false);

        SscsCaseDetails caseDetails = CaseDetailsUtils.getSscsCaseDetails(CASE_DETAILS_WITH_HEARINGS_JSON);
        when(ccdService.findCaseBy(anyString(), anyString(), any(IdamTokens.class)))
            .thenReturn(Collections.singletonList(caseDetails));

        when(postponedEventInferredFromCcd.matchToHearingId(eq(appeal.getPostponementRequests()),
            anyList())).thenReturn(false);

        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        verify(postponedEventInferredFromDelta, times(1))
            .matchToHearingId(anyList(), anyList());

        verify(ccdService, times(2)).findCaseBy(anyString(), anyString(),
            any(IdamTokens.class));

        verify(postponedEventInferredFromCcd, times(2))
            .matchToHearingId(anyList(),
                anyList());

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
        AppealCase appeal = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    APPEAL_RECEIVED_DATE_GREATER_THAN_IGNORE_DATE)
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

        when(postponedEventInferredFromDelta.matchToHearingId(appeal.getPostponementRequests(),
            appeal.getHearing())).thenReturn(true);

        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        verify(postponedEventInferredFromDelta, times(1))
            .matchToHearingId(anyList(), anyList());

        verify(ccdService, times(0)).findCaseBy(anyString(), anyString(),
            any(IdamTokens.class));

        verify(postponedEventInferredFromCcd, times(1))
            .matchToHearingId(anyList(),
                anyList());

        assertThat(events).as("One postponed event expected here").hasSize(1);
        assertThat(events.getFirst().getValue().getType())
            .as("type expected is postponed").isEqualTo(GapsEvent.HEARING_POSTPONED.getType());
        LocalDateTime actualPostponedDate = LocalDateTime.parse(events.getFirst().getValue().getDate());
        LocalDateTime expectedDate = ZonedDateTime.parse(MINOR_STATUS_ID_27_DATE).toLocalDateTime();
        assertThat(actualPostponedDate).isEqualTo(expectedDate);
    }

    /*
        scenario3:
        Given minor status with id 27
        And multiple hearing objects
        And two postponed request elements with the granted field to 'Y'
        And one of them matching the hearing id field to the hearing in the Delta
        And major status date is less than ignoreHearingPostponedBeforeDateProperty
        Then no postponed element is created
     */
    @Test
    void givenScenario3ThenPostponedIsNotCreated() {
        AppealCase appeal = AppealCase.builder()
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

        when(postponedEventInferredFromDelta.matchToHearingId(appeal.getPostponementRequests(),
            appeal.getHearing())).thenReturn(true);

        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        verify(postponedEventInferredFromDelta, times(1))
            .matchToHearingId(anyList(), anyList());

        verify(ccdService, times(0)).findCaseBy(anyString(), anyString(),
            any(IdamTokens.class));

        verify(postponedEventInferredFromCcd, times(0))
            .matchToHearingId(anyList(),
                anyList());

        assertThat(events).as("One postponed event expected here").hasSize(1);
        assertThat(events.getFirst().getValue().getType())
            .as("type expected is postponed").isEqualTo(GapsEvent.HEARING_POSTPONED.getType());
        LocalDateTime actualPostponedDate = LocalDateTime.parse(events.getFirst().getValue().getDate());
        LocalDateTime expectedDate = ZonedDateTime.parse(MINOR_STATUS_ID_27_DATE).toLocalDateTime();
        assertThat(actualPostponedDate).isEqualTo(expectedDate);
    }

    /*
        scenario3:
        Given minor status with id 27
        And multiple hearing objects
        And two postponed request elements with the granted field to 'Y'
        And one of them matching the hearing id field to the hearing in the existing Case in CDD
        And major status date is greater than ignoreHearingPostponedBeforeDateProperty
        Then one postponed element is created
     */
    @Test
    void givenScenario3ThenPostponedIsCreated()
        throws Exception {
        AppealCase appeal = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .appealCaseRefNum(APPEAL_CASE_REF_NUM)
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
                    "Y", "6", null, null),
                new PostponementRequests(
                    "Y", "", null, null)
            ))
            .build();

        when(postponedEventInferredFromDelta.matchToHearingId(appeal.getPostponementRequests(),
            appeal.getHearing())).thenReturn(false);

        SscsCaseDetails caseDetails = CaseDetailsUtils.getSscsCaseDetails(CASE_DETAILS_WITH_HEARINGS_JSON);
        when(ccdService.findCaseBy(anyString(), anyString(), any(IdamTokens.class)))
            .thenReturn(Collections.singletonList(caseDetails));

        when(postponedEventInferredFromCcd.matchToHearingId(eq(appeal.getPostponementRequests()),
            anyList())).thenReturn(true);

        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        verify(postponedEventInferredFromDelta, times(1))
            .matchToHearingId(anyList(), anyList());

        verify(ccdService, times(1)).findCaseBy(anyString(), anyString(),
            any(IdamTokens.class));

        verify(postponedEventInferredFromCcd, times(1))
            .matchToHearingId(anyList(),
                anyList());

        assertThat(events).as("One postponed event expected here").hasSize(1);
        assertThat(events.getFirst().getValue().getType())
            .as("type expected is postponed").isEqualTo(GapsEvent.HEARING_POSTPONED.getType());
        LocalDateTime actualPostponedDate = LocalDateTime.parse(events.getFirst().getValue().getDate());
        LocalDateTime expectedDate = ZonedDateTime.parse(MINOR_STATUS_ID_27_DATE).toLocalDateTime();
        assertThat(actualPostponedDate).isEqualTo(expectedDate);
    }

    @Test
    void shouldReturnPostponedEventIfHearingOutComeIdIs12() {
        ArrayList<Hearing> hearings = new ArrayList<>();
        Hearing hearing = Hearing.builder().sessionDate(SESSION_DATE_TIME).outcomeId("12").build();
        hearings.add(hearing);
        AppealCase appealCase = AppealCase.builder()
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    APPEAL_RECEIVED_DATE)
            ))
            .hearing(hearings)
            .build();

        List<Event> postponedEvents = caseDataEventBuilder.buildPostponedEvent(appealCase);

        assertThat(postponedEvents).hasSize(1);
        EventDetails event = postponedEvents.getFirst().getValue();

        assertThat(event.getType()).isEqualTo(GapsEvent.HEARING_POSTPONED.getType());
        assertThat(event.getDescription()).isEqualTo(GapsEvent.HEARING_POSTPONED.getDescription());
        assertThat(event.getDate()).isEqualTo(LOCAL_SESSION_DATETIME);

    }

    @Test
    void shouldReturnPostponedEventIfHearingOutComeIdIs16() {
        ArrayList<Hearing> hearings = new ArrayList<>();
        Hearing hearing = Hearing.builder().sessionDate(SESSION_DATE_TIME).outcomeId("16").build();
        hearings.add(hearing);
        AppealCase appealCase = AppealCase.builder()
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    APPEAL_RECEIVED_DATE)
            ))
            .hearing(hearings)
            .build();

        List<Event> postponedEvents = caseDataEventBuilder.buildPostponedEvent(appealCase);

        assertThat(postponedEvents).hasSize(1);
        EventDetails event = postponedEvents.getFirst().getValue();

        assertThat(event.getType()).isEqualTo(GapsEvent.HEARING_POSTPONED.getType());
        assertThat(event.getDescription()).isEqualTo(GapsEvent.HEARING_POSTPONED.getDescription());
        assertThat(event.getDate()).isEqualTo(LOCAL_SESSION_DATETIME);

    }

    @ParameterizedTest
    @ValueSource(strings = {"12", "13", "14", "15", "16"})
    void shouldReturnPostponedEventIfHearingOutComeIdIsInTheRange12To16(String outcomeId) {
        ArrayList<Hearing> hearings = new ArrayList<>();
        Hearing hearing = Hearing.builder().sessionDate(SESSION_DATE_TIME).outcomeId(outcomeId).build();
        hearings.add(hearing);
        AppealCase appealCase = AppealCase.builder()
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    APPEAL_RECEIVED_DATE)
            ))
            .hearing(hearings)
            .build();

        List<Event> postponedEvents = caseDataEventBuilder.buildPostponedEvent(appealCase);

        assertThat(postponedEvents).hasSize(1);
        EventDetails event = postponedEvents.getFirst().getValue();

        assertThat(event.getType()).isEqualTo(GapsEvent.HEARING_POSTPONED.getType());
        assertThat(event.getDescription()).isEqualTo(GapsEvent.HEARING_POSTPONED.getDescription());
        assertThat(event.getDate()).isEqualTo(LOCAL_SESSION_DATETIME);
    }


    @ParameterizedTest
    @ValueSource(strings = {"11", "17"})
    void shouldNotReturnPostponedEventIfHearingOutComeIdIsLessThan12OrGreaterThan16(String outcomeId) {
        ArrayList<Hearing> hearings = new ArrayList<>();
        Hearing hearing = Hearing.builder().sessionDate(SESSION_DATE_TIME).outcomeId(outcomeId).build();
        hearings.add(hearing);
        AppealCase appealCase = AppealCase.builder()
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    APPEAL_RECEIVED_DATE)
            ))
            .hearing(hearings)
            .build();

        List<Event> postponedEvents = caseDataEventBuilder.buildPostponedEvent(appealCase);

        assertThat(postponedEvents).isEmpty();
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
        AppealCase appeal = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .appealCaseRefNum(APPEAL_CASE_REF_NUM)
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

        SscsCaseDetails caseDetails = CaseDetailsUtils.getSscsCaseDetails(CASE_DETAILS_WITH_HEARINGS_JSON);
        when(ccdService.findCaseBy(anyString(), anyString(), any(IdamTokens.class)))
            .thenReturn(Collections.singletonList(caseDetails));

        when(postponedEventInferredFromCcd.matchToHearingId(eq(appeal.getPostponementRequests()),
            anyList())).thenReturn(true);


        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        verify(ccdService, times(1)).findCaseBy(anyString(), anyString(),
            any(IdamTokens.class));

        verify(postponedEventInferredFromCcd, times(1))
            .matchToHearingId(eq(appeal.getPostponementRequests()),
                anyList());

        assertThat(events).as("expected one postponed event here").hasSize(1);
        LocalDateTime expectedDate = ZonedDateTime.parse(RESPONSE_RECEIVED_DATE).toLocalDateTime();
        LocalDateTime actualDate = LocalDateTime.parse(events.getFirst().getValue().getDate());
        assertThat(actualDate).as("event date must be equal to major status 18 date").isEqualTo(expectedDate);
    }

    /*
    Scenario 5:
    Given scenario4 and scenario3 in the same Delta
    Then two postponed events should be created
     */
    @Test
    void givenScenario5Then2PostponedEventsAreCreated() throws IOException {
        AppealCase appeal = AppealCase.builder()
            .appealCaseRefNum(APPEAL_CASE_REF_NUM)
            .appealCaseCaseCodeId("1")
            .majorStatus(Arrays.asList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    APPEAL_RECEIVED_DATE),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                    RESPONSE_RECEIVED_DATE)
            ))
            .hearing(null)
            .minorStatus(Collections.singletonList(
                super.buildMinorStatusGivenIdAndDate("27", MINOR_STATUS_ID_27_DATE)))
            .postponementRequests(Arrays.asList(
                new PostponementRequests(
                    "Y", "6", null, null),
                new PostponementRequests(
                    "Y", "", null, null)
            ))
            .build();

        SscsCaseDetails firstCaseDetails = CaseDetailsUtils.getSscsCaseDetails(CASE_DETAILS_WITH_HEARINGS_JSON);
        SscsCaseDetails secondCaseDetails = CaseDetailsUtils.getSscsCaseDetails(CASE_DETAILS_WITH_HEARINGS_JSON);
        when(ccdService.findCaseBy(anyString(), anyString(), any(IdamTokens.class)))
            .thenReturn(Collections.singletonList(firstCaseDetails))
            .thenReturn(Collections.singletonList(secondCaseDetails));

        when(postponedEventInferredFromCcd.matchToHearingId(eq(appeal.getPostponementRequests()),
            anyList()))
            .thenReturn(true)
            .thenReturn(true);

        events = caseDataEventBuilder.buildPostponedEvent(appeal);

        verify(ccdService, times(2)).findCaseBy(anyString(), anyString(),
            any(IdamTokens.class));

        verify(postponedEventInferredFromCcd, times(2))
            .matchToHearingId(anyList(),
                anyList());

        assertThat(events).as("2 postponed events expected here").hasSize(2);

        LocalDateTime expectedDateOfPostponedComingFromMajorStatus = ZonedDateTime.parse(RESPONSE_RECEIVED_DATE)
            .toLocalDateTime();
        LocalDateTime actualDateOfPostponedComingFromMajorStatus = LocalDateTime.parse(
            events.getFirst().getValue().getDate());
        assertThat(actualDateOfPostponedComingFromMajorStatus)
            .as("event date must be equal to major status 18 date")
            .isEqualTo(expectedDateOfPostponedComingFromMajorStatus);

        LocalDateTime expectedDateOfPostponedComingFromMinorStatus = ZonedDateTime.parse(MINOR_STATUS_ID_27_DATE)
            .toLocalDateTime();
        LocalDateTime actualDateOfPostponedComingFromMinorStatus = LocalDateTime.parse(
            events.get(1).getValue().getDate());
        assertThat(actualDateOfPostponedComingFromMinorStatus)
            .as("event date must be equal to major status 18 date")
            .isEqualTo(expectedDateOfPostponedComingFromMinorStatus);
    }

    @Test
    void shouldNotAddResponseReceivedForMajorStatus18IfItAlreadyExists() {
        ZonedDateTime appealReceivedEventDateTime = getEventDateTime(5);
        ZonedDateTime responseReceivedEventDateTime = getEventDateTime(4);
        ZonedDateTime hearingBookedEventDateTime = getEventDateTime(3);
        ZonedDateTime responseReceivedEventDateTime2 = getEventDateTime(2);
        AppealCase appealCase = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .majorStatus(Arrays.asList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    appealReceivedEventDateTime.toString()),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                    responseReceivedEventDateTime.toString()),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                    responseReceivedEventDateTime2.toString()),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.HEARING_BOOKED.getStatus(),
                    hearingBookedEventDateTime.toString())
            ))
            .build();

        List<Event> majorStatusEvents = caseDataEventBuilder.buildMajorStatusEvents(appealCase);

        assertThat(majorStatusEvents).hasSize(3);
        assertThat(majorStatusEvents.getFirst().getValue().getDate())
            .isEqualTo(appealReceivedEventDateTime.toLocalDateTime().toString());
        assertThat(majorStatusEvents.get(1).getValue().getDate())
            .isEqualTo(responseReceivedEventDateTime.toLocalDateTime().toString());
        assertThat(majorStatusEvents.get(2).getValue().getDate())
            .isEqualTo(hearingBookedEventDateTime.toLocalDateTime().toString());

    }

    @Test
    void shouldNotAddResponseReceivedAndAppealReceivedForMajorStatusIfItAlreadyExists() {
        ZonedDateTime appealReceivedEventDateTime = getEventDateTime(6);
        ZonedDateTime appealReceivedEventDateTime2 = getEventDateTime(5);
        ZonedDateTime responseReceivedEventDateTime = getEventDateTime(4);
        ZonedDateTime hearingBookedEventDateTime = getEventDateTime(3);
        ZonedDateTime responseReceivedEventDateTime2 = getEventDateTime(2);
        AppealCase appealCase = AppealCase.builder()
                .appealCaseCaseCodeId("1")
                .majorStatus(Arrays.asList(
                        super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                                appealReceivedEventDateTime.toString()),
                        super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                                responseReceivedEventDateTime.toString()),
                        super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                                responseReceivedEventDateTime2.toString()),
                        super.buildMajorStatusGivenStatusAndDate(GapsEvent.HEARING_BOOKED.getStatus(),
                                hearingBookedEventDateTime.toString()),
                        super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                                appealReceivedEventDateTime2.toString())
                ))
                .build();

        List<Event> majorStatusEvents = caseDataEventBuilder.buildMajorStatusEvents(appealCase);

        assertThat(majorStatusEvents).hasSize(3);
        assertThat(majorStatusEvents.getFirst().getValue().getDate())
            .isEqualTo(appealReceivedEventDateTime.toLocalDateTime().toString());
        assertThat(majorStatusEvents.get(1).getValue().getDate())
            .isEqualTo(responseReceivedEventDateTime.toLocalDateTime().toString());
        assertThat(majorStatusEvents.get(2).getValue().getDate())
            .isEqualTo(hearingBookedEventDateTime.toLocalDateTime().toString());

    }

    /*
    New way of returning multiple postponements, we get them from 18 status events which is ready to list
    But ignore any ready to list before the earliest hearing event as they couldn't have been postponements
     */
    @Test
    void shouldBuildMultiplePostponedEventButIgnoreFirst18() throws IOException {
        caseDataEventBuilder.useExistingDate = false;
        ZonedDateTime appealReceivedEventDateTime = getEventDateTime(10);
        ZonedDateTime responseReceivedEventDateTime = getEventDateTime(8);
        ZonedDateTime hearingBookedEventDateTime = getEventDateTime(7);
        ZonedDateTime hearingPostponedEventDateTime = getEventDateTime(6);
        ZonedDateTime hearingBookedEventDateTime2 = getEventDateTime(5);
        ZonedDateTime hearingPostponedEventDateTime2 = getEventDateTime(4);
        ZonedDateTime hearingBookedEventDateTime3 = getEventDateTime(3);
        ZonedDateTime hearingPostponedEventDateTime3 = getEventDateTime(2);
        AppealCase appealCase = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .appealCaseRefNum(APPEAL_CASE_REF_NUM)
            .majorStatus(Arrays.asList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(),
                    appealReceivedEventDateTime.toString()),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                    responseReceivedEventDateTime.toString()),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.HEARING_BOOKED.getStatus(),
                    hearingBookedEventDateTime.toString()),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                    hearingPostponedEventDateTime.toString()),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.HEARING_BOOKED.getStatus(),
                    hearingBookedEventDateTime2.toString()),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                    hearingPostponedEventDateTime2.toString()),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.HEARING_BOOKED.getStatus(),
                    hearingBookedEventDateTime3.toString()),
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.RESPONSE_RECEIVED.getStatus(),
                    hearingPostponedEventDateTime3.toString())
            ))
            .postponementRequests(Collections.singletonList(
                new PostponementRequests(
                    "Y", null, null, null)
            ))
            .build();

        SscsCaseDetails caseDetails = CaseDetailsUtils.getSscsCaseDetails(CASE_DETAILS_WITH_HEARINGS_JSON);
        when(ccdService.findCaseBy(anyString(), anyString(), any(IdamTokens.class)))
            .thenReturn(Collections.singletonList(caseDetails));
        when(postponedEventInferredFromCcd.matchToHearingId(eq(appealCase.getPostponementRequests()),
            anyList())).thenReturn(true);

        List<Event> postponedEvents = caseDataEventBuilder.buildPostponedEvent(appealCase);
        assertThat(postponedEvents).hasSize(3);
        assertThat(postponedEvents.getFirst().getValue().getDate())
            .isEqualTo(hearingPostponedEventDateTime.toLocalDateTime().toString());
        assertThat(postponedEvents.get(1).getValue().getDate())
            .isEqualTo(hearingPostponedEventDateTime2.toLocalDateTime().toString());
    }

    private ZonedDateTime getEventDateTime(int diffDays) {
        return ZonedDateTime.now().minusDays(diffDays);
    }

}
