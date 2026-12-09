package uk.gov.hmcts.reform.sscs.services.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import uk.gov.hmcts.reform.sscs.ccd.domain.Hearing;
import uk.gov.hmcts.reform.sscs.ccd.domain.HearingDetails;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.PostponementRequests;

class PostponedEventInferredFromCcdTest {

    @ParameterizedTest
    @CsvSource(value = {"1, 1, true", "1, 2, false", "null, 1, false", "1, null, false"}, nullValues = "null")
    void givenPostponedRequestAndHearingThenReturnTrueIfThereIsAMatch(String appealHearingId,
                                                                      String hearingId,
                                                                      boolean expected) {
        PostponedEventInferredFromCcd postponedEventInferredFromCcd = new PostponedEventInferredFromCcd();

        List<PostponementRequests> postponementRequests = Collections.singletonList(
            new PostponementRequests("Y", appealHearingId, null,
                null)
        );

        List<Hearing> hearingList = Collections.singletonList(Hearing.builder()
            .value(HearingDetails.builder()
                .hearingId(hearingId)
                .build())
            .build());

        boolean actual = postponedEventInferredFromCcd.matchToHearingId(postponementRequests, hearingList);

        assertThat(actual).isEqualTo(expected);
    }

    @ParameterizedTest
    @MethodSource("getHearingListAndAppealHearingIdParameters")
    void givenHearingListAndAppealHearingIdAreEmptyOrNullThenReturnFalse(List<Hearing> hearingList,
                                                                        String appealHearingId) {

        PostponedEventInferredFromCcd postponedEventInferredFromCcd = new PostponedEventInferredFromCcd();

        List<PostponementRequests> postponementRequests = Collections.singletonList(
            new PostponementRequests("Y", appealHearingId, null,
                null)
        );

        boolean actual = postponedEventInferredFromCcd.matchToHearingId(postponementRequests, hearingList);

        assertThat(actual).isFalse();
    }

    private static Stream<Arguments> getHearingListAndAppealHearingIdParameters() {
        return Stream.of(
            Arguments.of(null, null),
            Arguments.of(null, "1"),
            Arguments.of(Collections.emptyList(), ""),
            Arguments.of(Collections.singletonList(Hearing.builder()
                .value(HearingDetails.builder()
                    .hearingId(null)
                    .build())
                .build()), null),
            Arguments.of(Collections.singletonList(Hearing.builder()
                .value(HearingDetails.builder()
                    .build())
                .build()), "")
        );
    }
}
