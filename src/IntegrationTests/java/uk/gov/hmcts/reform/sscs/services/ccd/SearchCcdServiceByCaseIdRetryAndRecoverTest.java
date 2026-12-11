package uk.gov.hmcts.reform.sscs.services.ccd;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.ccd.client.CoreCaseDataApi;
import uk.gov.hmcts.reform.ccd.client.model.CaseDetails;
import uk.gov.hmcts.reform.sscs.ccd.domain.SscsCaseDetails;
import uk.gov.hmcts.reform.sscs.ccd.service.CcdService;
import uk.gov.hmcts.reform.sscs.idam.IdamService;
import uk.gov.hmcts.reform.sscs.idam.IdamTokens;
import uk.gov.hmcts.reform.sscs.services.sftp.SftpChannelAdapter;

@SpringBootTest
@ActiveProfiles("test")
class SearchCcdServiceByCaseIdRetryAndRecoverTest {

    private static final String CASE_ID = "1111222233334444";
    private static final String AUTHORIZATION = "authorization";
    private static final String SERVICE_AUTHORIZATION = "serviceAuthorization";
    private static final String USER_ID = "16";
    private static final String AUTHORIZATION_2 = "authorization2";
    private static final String SERVICE_AUTHORIZATION_2 = "serviceAuthorization2";

    @MockitoBean
    private CoreCaseDataApi coreCaseDataApi;

    @MockitoBean
    private SftpChannelAdapter channelAdapter;

    @MockitoBean
    private IdamService idamService;

    private CcdService ccdService;

    @Autowired
    SearchCcdServiceByCaseIdRetryAndRecoverTest(CcdService ccdService) {
        this.ccdService = ccdService;
    }

    @Test
    void givenFindCaseByRefFails_shouldRetryAndRecover() {
        when(coreCaseDataApi.readForCaseWorker(
            eq(AUTHORIZATION),
            eq(SERVICE_AUTHORIZATION),
            eq(USER_ID),
            anyString(),
            anyString(),
            any()))
            .thenThrow(new RuntimeException())
            .thenThrow(new RuntimeException())
            .thenThrow(new RuntimeException());

        when(coreCaseDataApi.readForCaseWorker(
            eq(AUTHORIZATION_2),
            eq(SERVICE_AUTHORIZATION_2),
            eq(USER_ID),
            anyString(),
            anyString(),
            any()))
            .thenReturn(CaseDetails.builder().id(10L).build());

        when(idamService.getIdamTokens())
            .thenReturn(IdamTokens.builder()
                .idamOauth2Token(AUTHORIZATION_2)
                .serviceAuthorization(SERVICE_AUTHORIZATION_2)
                .userId(USER_ID)
                .build());

        IdamTokens idamTokens = IdamTokens.builder()
            .idamOauth2Token(AUTHORIZATION)
            .serviceAuthorization(SERVICE_AUTHORIZATION)
            .userId(USER_ID)
            .build();

        SscsCaseDetails result = ccdService.getByCaseId(Long.parseLong(CASE_ID), idamTokens);

        verify(coreCaseDataApi, times(3))
            .readForCaseWorker(
                eq(AUTHORIZATION),
                eq(SERVICE_AUTHORIZATION),
                eq(USER_ID),
                anyString(),
                anyString(),
                any());

        verify(coreCaseDataApi, times(1))
            .readForCaseWorker(
                eq(AUTHORIZATION_2),
                eq(SERVICE_AUTHORIZATION_2),
                eq(USER_ID),
                anyString(),
                anyString(),
                any());

        assertThat(result.getId()).isEqualTo(10L);
    }
}
