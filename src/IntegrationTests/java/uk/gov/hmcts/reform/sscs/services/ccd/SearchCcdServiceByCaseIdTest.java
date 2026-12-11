package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.ccd.client.CoreCaseDataApi;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseDetails;
import uk.gov.hmcts.reform.sscs.ccd.service.CcdService;
import uk.gov.hmcts.reform.sscs.ccd.util.CaseDataUtils;
import uk.gov.hmcts.reform.sscs.idam.IdamService;
import uk.gov.hmcts.reform.sscs.idam.IdamTokens;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;

@SpringBootTest
class SearchCcdServiceByCaseIdTest {

    private static final String CASE_ID = "1111222233334444";
    public static final String IDAM_OAUTH_2_TOKEN = "idamOauth2Token";
    public static final String SERVICE_AUTHORIZATION = "serviceAuthorization";
    public static final String USER_ID = "1234";

    @MockitoBean
    private SftpChannelAdapter channelAdapter;

    @MockitoBean
    private IdamService idamService;

    @MockitoBean
    private CoreCaseDataApi coreCaseDataApi;

    private CcdService ccdService;

    @Autowired
    SearchCcdServiceByCaseIdTest(CcdService ccdService) {
        this.ccdService = ccdService;
    }

    @Test
    void givenCaseRef_shouldFindTheCaseInCcd() {
        given(coreCaseDataApi.readForCaseWorker(
            eq(IDAM_OAUTH_2_TOKEN),
            eq(SERVICE_AUTHORIZATION),
            eq(USER_ID),
            anyString(),
            anyString(),
            eq(CASE_ID)
            )
        ).willReturn(CaseDataUtils.buildCaseDetails());

        IdamTokens idamTokens = IdamTokens.builder()
            .idamOauth2Token(IDAM_OAUTH_2_TOKEN)
            .serviceAuthorization(SERVICE_AUTHORIZATION)
            .userId(USER_ID)
            .build();

        SscsCaseDetails cases = ccdService.getByCaseId(Long.parseLong(CASE_ID), idamTokens);

        verify(coreCaseDataApi).readForCaseWorker(
            eq(IDAM_OAUTH_2_TOKEN),
            eq(SERVICE_AUTHORIZATION),
            eq(USER_ID),
            anyString(),
            anyString(),
            eq(CASE_ID)
        );

        assertThat(cases).isNotNull();
    }

    @Test
    void givenCaseRef_shouldReturnEmptyListWhenCaseNotInCcd() {

        given(coreCaseDataApi.readForCaseWorker(
            eq(IDAM_OAUTH_2_TOKEN),
            eq(SERVICE_AUTHORIZATION),
            eq(USER_ID),
            anyString(),
            anyString(),
            eq(CASE_ID)
            )
        ).willReturn(null);

        IdamTokens idamTokens = IdamTokens.builder()
            .idamOauth2Token(IDAM_OAUTH_2_TOKEN)
            .serviceAuthorization(SERVICE_AUTHORIZATION)
            .userId(USER_ID)
            .build();

        SscsCaseDetails cases = ccdService.getByCaseId(Long.parseLong(CASE_ID), idamTokens);

        verify(coreCaseDataApi).readForCaseWorker(
            eq(IDAM_OAUTH_2_TOKEN),
            eq(SERVICE_AUTHORIZATION),
            eq(USER_ID),
            anyString(),
            anyString(),
            eq(CASE_ID)
        );

        assertThat(cases).as("expected no cases").isNull();
    }

}
