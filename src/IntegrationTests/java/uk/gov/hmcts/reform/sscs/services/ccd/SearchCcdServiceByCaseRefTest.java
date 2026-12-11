package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import java.util.Collections;
import java.util.List;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.ccd.client.CoreCaseDataApi;
import uk.gov.hmcts.reform.ccd.client.model.CaseDetails;
import uk.gov.hmcts.reform.ccd.client.model.SearchResult;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseDetails;
import uk.gov.hmcts.reform.sscs.ccd.service.CcdService;
import uk.gov.hmcts.reform.sscs.ccd.service.SscsQueryBuilder;
import uk.gov.hmcts.reform.sscs.idam.IdamTokens;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;

@SpringBootTest
class SearchCcdServiceByCaseRefTest {

    private static final String CASE_REF = "SC068/17/00013";

    @MockitoBean
    private SftpChannelAdapter channelAdapter;

    @MockitoBean
    private CoreCaseDataApi coreCaseDataApi;

    private CcdService ccdService;

    @Autowired
    SearchCcdServiceByCaseRefTest(CcdService ccdService) {
        this.ccdService = ccdService;
    }

    @Test
    void givenCaseRef_shouldFindTheCaseInCcd() {
        SearchSourceBuilder query = SscsQueryBuilder.findCaseBySingleField("data.caseReference", CASE_REF);

        given(coreCaseDataApi.searchCases(
            eq("idamOauth2Token"),
            eq("serviceAuthorization"),
            anyString(),
            eq(query.toString())
        )).willReturn(SearchResult.builder().cases(Collections.singletonList(CaseDetails.builder().build())).build());

        IdamTokens idamTokens = IdamTokens.builder()
            .idamOauth2Token("idamOauth2Token")
            .serviceAuthorization("serviceAuthorization")
            .userId("1234")
            .build();

        List<SscsCaseDetails> cases = ccdService
            .findCaseBy("data.caseReference", CASE_REF, idamTokens);

        verify(coreCaseDataApi).searchCases(
            eq("idamOauth2Token"),
            eq("serviceAuthorization"),
            anyString(),
            eq(query.toString())
        );

        assertThat(cases).as("expected one case only").hasSize(1);
    }

}
