package uk.gov.hmcts.reform.sscs.services.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.Hearing;
import uk.gov.hmcts.reform.sscs.models.deserialize.gaps2.PostponementRequests;

class PostponedEventInferredFromDeltaTest {

    @ParameterizedTest
    @CsvSource({"1, 1, true", "1, 2, false"})
    void givenPostponedRequestAndHearingThenReturnTrueIfThereIsAMatch(String appealHearingId,
                                                                      String hearingId,
                                                                      boolean expected) {
        PostponedEventInferredFromDelta postponedEventInferredFromDelta = new PostponedEventInferredFromDelta();

        List<PostponementRequests> postponementRequests = Collections.singletonList(
            new PostponementRequests("Y", appealHearingId, null,
                null)
        );
        List<Hearing> hearingList = Collections.singletonList(Hearing.builder().hearingId(hearingId).build());

        boolean actual = postponedEventInferredFromDelta.matchToHearingId(postponementRequests, hearingList);

        assertThat(actual).isEqualTo(expected);
    }
}
