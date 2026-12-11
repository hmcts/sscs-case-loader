package uk.gov.hmcts.reform.sscs.services.mapper;

import static com.google.common.collect.Lists.newArrayList;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.sscs.ccd.domain.Event;
import uk.gov.hmcts.reform.sscs.ccd.domain.EventDetails;
import uk.gov.hmcts.reform.sscs.models.GapsEvent;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.AppealCase;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.PostponementRequests;
import uk.gov.hmcts.reform.sscs.services.refdata.ReferenceDataService;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;

@SpringBootTest
class CaseDataBuilderTest extends CaseDataBuilderBaseTest {

    @MockitoBean
    private SftpChannelAdapter channelAdapter;
    private CaseDataBuilder caseDataBuilder;
    private ReferenceDataService referenceDataService;
    private List<Event> events;

    @Autowired
    CaseDataBuilderTest(CaseDataBuilder caseDataBuilder, ReferenceDataService referenceDataService) {
        this.caseDataBuilder = caseDataBuilder;
        this.referenceDataService = referenceDataService;
    }


    @Test
    void whenBuildEventMethodIsCalledThenItReturnsAnEventListSortedByDateInDescOrder() {
        AppealCase appealCaseWithMinorStatusId27AndPostponedRequestAndMajorStatuses = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .majorStatus(Collections.singletonList(
                buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE)
            ))
            .hearing(getHearing())
            .minorStatus(Collections.singletonList(
                buildMinorStatusGivenIdAndDate("27", MINOR_STATUS_ID_27_DATE)
            ))
            .postponementRequests(Collections.singletonList(
                new PostponementRequests(
                    "Y", null, null, null)
            ))
            .build();

        events = caseDataBuilder.buildEvent(appealCaseWithMinorStatusId27AndPostponedRequestAndMajorStatuses);

        assertThat(events).as("events size only has 1 element").hasSizeGreaterThan(1);
        EventDetails actualMostRecentEvent = events.getFirst().getValue();
        assertThat(actualMostRecentEvent.getType()).as("expected most recent Event is wrong")
            .isEqualTo(GapsEvent.HEARING_POSTPONED.getType());
    }

    @Test
    void givenThatThereIsAOutComeIdInHearingAndItsInRangeOf110To126ThenAAdjournedEventShouldBeCreated() {
        AppealCase appealCase = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .majorStatus(Collections.singletonList(
                buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE)
            ))
            .hearing(newArrayList(Hearing.builder().outcomeId("110").sessionDate("2017-05-27T00:00:00+01:00").build()))
            .build();

        events = caseDataBuilder.buildEvent(appealCase);

        assertThat(events.get(0).getValue().getType()).isEqualTo(GapsEvent.HEARING_ADJOURNED.getType());
    }

    @Test
    void givenThatThereIsAOutComeIdInHearingAndItsInRangeOf12o16ThenPostponedEventShouldBeCreated() {
        AppealCase appealCase = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE)
            ))
            .hearing(newArrayList(Hearing.builder().outcomeId("12").sessionDate("2017-05-27T00:00:00+01:00").build()))
            .build();

        events = caseDataBuilder.buildEvent(appealCase);

        assertThat(events.get(0).getValue().getType()).isEqualTo(GapsEvent.HEARING_POSTPONED.getType());

    }

    @Test
    void givenThatMultipleHearingsThenIfVenueNotPresentThenItShouldCheckOtherHearingVenueIds() {
        Hearing hearing1 = Hearing.builder().hearingId("1").venueId("123456").outcomeId("12")
            .sessionDate("2017-05-27T00:00:00+01:00").build();
        Hearing hearing2 = Hearing.builder().hearingId("2").venueId("30").outcomeId("12")
            .sessionDate("2018-05-27T00:00:00+01:00").build();
        Hearing hearing3 = Hearing.builder().hearingId("21").venueId("34567").outcomeId("12")
            .sessionDate("2018-08-27T00:00:00+01:00").build();
        Hearing hearing4 = Hearing.builder().hearingId("3").venueId("40").outcomeId("12")
            .sessionDate("2019-05-27T00:00:00+01:00").build();
        AppealCase appealCase = AppealCase.builder()
            .appealCaseCaseCodeId("1")
            .majorStatus(Collections.singletonList(
                super.buildMajorStatusGivenStatusAndDate(GapsEvent.APPEAL_RECEIVED.getStatus(), APPEAL_RECEIVED_DATE)
            ))
            .hearing(newArrayList(hearing1, hearing2, hearing3, hearing4))
            .build();

        List<uk.gov.hmcts.reform.sscs.ccd.domain.Hearing> hearingList = caseDataBuilder.buildHearings(appealCase);

        assertThat(hearingList).hasSize(2);
        assertThat(hearingList.get(0).getValue().getHearingId()).isEqualTo(hearing2.getHearingId());
        assertThat(hearingList.get(0).getValue().getVenueId()).isEqualTo(hearing2.getVenueId());
        assertThat(hearingList.get(1).getValue().getHearingId()).isEqualTo(hearing4.getHearingId());
        assertThat(hearingList.get(1).getValue().getVenueId()).isEqualTo(hearing4.getVenueId());
    }

    private List<Hearing> getHearing() {
        Hearing hearing = new Hearing("1",
            "venue",
            "outcomeDate",
            "notificationDate",
            "2017-05-24T00:00:00+01:00",
            "2017-05-24T10:30:00+01:00",
            "id");
        return newArrayList(hearing);
    }

}
